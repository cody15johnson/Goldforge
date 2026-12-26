package forge.goldforge.experimental;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import forge.GuiDesktop;
import forge.deck.Deck;
import forge.deck.io.DeckSerializer;
import forge.error.ExceptionHandler;
import forge.game.Game;
import forge.game.GameRules;
import forge.game.GameType;
import forge.game.Match;
import forge.game.player.RegisteredPlayer;
import forge.gui.GuiBase;
import forge.model.FModel;
import forge.player.GamePlayerUtil;
import forge.util.AITimeoutTracker;
import forge.util.Localizer;
import forge.util.MyRandom;
import forge.util.WordUtil;
import forge.view.SimulateMatch;

/**
 * EXPERIMENTAL M0.5.3 worker harness. Not production code and not wired into any
 * application entry point. Compiled and run ad hoc against the normal Forge jar.
 *
 * Protocol: newline-delimited JSON on stdin/stdout. Engine output is captured to
 * per-job log files so stdout remains a structured protocol channel.
 *
 * Modes:
 *   init-once  - call FModel.initialize once, then for each request build a new
 *                Match/RegisteredPlayers and call SimulateMatch.simulateSingleMatch.
 *   sim-call   - call the existing production SimulateMatch.simulate CLI method for
 *                each request (which calls FModel.initialize on every invocation).
 */
public final class PersistentWorker {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Pattern GAME_RESULT_WIN = Pattern.compile(
            "Game Result: Game (\\d+) ended in (\\d+) ms\\. (.*) has won!");
    private static final Pattern GAME_RESULT_DRAW = Pattern.compile(
            "Game Result: Game (\\d+) ended in a Draw! Took (\\d+) ms\\.");
    private static final Pattern GAME_RESULT_TIMEOUT_DRAW = Pattern.compile(
            "Game Result: Game (\\d+) ended in a Timeout Draw! Took (\\d+) ms\\.");
    private static final Pattern TURN = Pattern.compile("Game Outcome: Turn (\\d+)");
    private static final Pattern STACK_LINE = Pattern.compile(
            "^(?:Exception in thread |Caused by: |\\s+at [\\w.$]+\\(|[\\w.$]+(?:Exception|Error)(?::|$))");
    private static final String[] FAILURE_MARKERS = {
            "Could not load deck",
            "No deck found",
            "Unknown value for",
            "Illegal parameter",
            "Error at argument",
            "Directory not found",
            "No decks/Players found",
            "Failed to initialize",
            "Unknown AI profile",
            "Invalid arguments"
    };

    private PersistentWorker() {
    }

    public static void main(String[] args) throws Exception {
        String mode = null;
        String workerId = "worker";
        File logDir = new File(".");
        File engineLogFile = new File("worker-engine.log");
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if ("--mode".equals(a) && i + 1 < args.length) {
                mode = args[++i];
            } else if ("--worker-id".equals(a) && i + 1 < args.length) {
                workerId = args[++i];
            } else if ("--log-dir".equals(a) && i + 1 < args.length) {
                logDir = new File(args[++i]);
            } else if ("--engine-log".equals(a) && i + 1 < args.length) {
                engineLogFile = new File(args[++i]);
            }
        }
        if (!"init-once".equals(mode) && !"sim-call".equals(mode) && !"selftest".equals(mode)) {
            throw new IllegalArgumentException("--mode must be init-once, sim-call or selftest");
        }
        if ("selftest".equals(mode)) {
            runClassifierSelfTest(System.out);
            System.out.flush();
            return;
        }
        logDir.mkdirs();
        File parent = engineLogFile.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }

        // Keep a direct handle to the original stdout for the structured protocol.
        final PrintStream protocolOut = System.out;
        final PrintStream engineLog = new PrintStream(
                new FileOutputStream(engineLogFile, true), true, StandardCharsets.UTF_8.name());
        System.setOut(engineLog);
        System.setErr(engineLog);

        long initStart = System.nanoTime();
        System.setProperty("java.awt.headless", "true");
        GuiBase.setInterface(new GuiDesktop());
        ExceptionHandler.registerErrorHandling();
        if ("init-once".equals(mode)) {
            FModel.initialize(null, null);
        }
        long initMs = (System.nanoTime() - initStart) / 1_000_000L;

        Map<String, Object> ready = new LinkedHashMap<>();
        ready.put("type", "ready");
        ready.put("worker_id", workerId);
        ready.put("mode", mode);
        ready.put("init_ms", initMs);
        ready.put("pid", ProcessHandle.current().pid());
        ready.put("state", stateSnapshot());
        protocolOut.println(GSON.toJson(ready));
        protocolOut.flush();

        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                JsonObject req = null;
                try {
                    JsonElement parsed = JsonParser.parseString(line);
                    if (parsed.isJsonObject()) {
                        req = parsed.getAsJsonObject();
                    }
                } catch (Throwable t) {
                    emit(protocolOut, protocolError(workerId, mode, initMs, null,
                            "malformed JSON request: " + t.getMessage()));
                    continue;
                }
                if (req == null) {
                    emit(protocolOut, protocolError(workerId, mode, initMs, null,
                            "malformed request: expected a JSON object"));
                    continue;
                }
                String action = stringOrNull(req, "action");
                if ("shutdown".equals(action)) {
                    Map<String, Object> bye = new LinkedHashMap<>();
                    bye.put("type", "shutdown");
                    bye.put("worker_id", workerId);
                    bye.put("mode", mode);
                    bye.put("state", stateSnapshot());
                    emit(protocolOut, bye);
                    break;
                }
                if ("diagnostics".equals(action)) {
                    Map<String, Object> diag = new LinkedHashMap<>();
                    diag.put("type", "diagnostics");
                    diag.put("worker_id", workerId);
                    diag.put("mode", mode);
                    diag.put("job_id", stringOrNull(req, "job_id"));
                    diag.put("state", stateSnapshot());
                    diag.put("threads", threadNames());
                    emit(protocolOut, diag);
                    continue;
                }

                String jobId = stringOrNull(req, "job_id");
                if (jobId == null || jobId.isEmpty()) {
                    emit(protocolOut, protocolError(workerId, mode, initMs, null,
                            "invalid request: missing job_id"));
                    continue;
                }
                String validationError = validateRequest(req);
                if (validationError != null) {
                    emit(protocolOut, protocolError(workerId, mode, initMs, jobId, validationError));
                    continue;
                }

                Map<String, Object> response;
                long reqStart = System.nanoTime();
                File jobLog = new File(logDir, sanitize(jobId) + ".log");
                ByteArrayOutputStream captured = new ByteArrayOutputStream();
                PrintStream jobStream = new PrintStream(captured, true, StandardCharsets.UTF_8.name());
                System.setOut(jobStream);
                System.setErr(jobStream);
                String engineText = "";
                String thrown = null;
                String fault = stringOrNull(req, "fault");
                try {
                    if ("sleep_before_game".equals(fault)) {
                        long sleepMs = req.has("fault_ms") ? req.get("fault_ms").getAsLong() : 60000L;
                        try {
                            Thread.sleep(sleepMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    if ("throw_before_game".equals(fault)) {
                        throw new RuntimeException("injected fault before game launch");
                    }
                    if ("exit_during_game_after_ms".equals(fault)) {
                        long exitMs = req.has("fault_ms") ? req.get("fault_ms").getAsLong() : 1000L;
                        Thread killer = new Thread(() -> {
                            try {
                                Thread.sleep(exitMs);
                            } catch (InterruptedException ignored) {
                                // exit anyway: the fault injection always fires
                            }
                            Runtime.getRuntime().halt(23);
                        }, "harness-fault-exit");
                        killer.setDaemon(true);
                        killer.start();
                    }
                    if ("init-once".equals(mode)) {
                        runInitOnce(req);
                    } else {
                        runSimCall(req);
                    }
                } catch (Throwable t) {
                    thrown = t.getClass().getName() + ": " + String.valueOf(t.getMessage());
                } finally {
                    jobStream.flush();
                    System.setOut(engineLog);
                    System.setErr(engineLog);
                    engineText = new String(captured.toByteArray(), StandardCharsets.UTF_8);
                    try (OutputStream out = new FileOutputStream(jobLog)) {
                        out.write(captured.toByteArray());
                    }
                }
                long reqMs = (System.nanoTime() - reqStart) / 1_000_000L;

                if ("exit_after_game_before_response".equals(fault)) {
                    engineLog.flush();
                    protocolOut.flush();
                    Runtime.getRuntime().halt(17);
                }

                Classification cls = classify(engineText);
                if (thrown != null) {
                    cls.status = "error";
                    cls.gameResult = null;
                    cls.winner = null;
                    cls.draw = false;
                    cls.timeout = false;
                    cls.error = thrown;
                }

                response = baseResponse(workerId, mode, initMs, jobId, req);
                response.put("status", cls.status);
                response.put("execution_status", "completed".equals(cls.status) ? "completed_game" : "failed");
                response.put("game_result", cls.gameResult);
                response.put("winner", cls.winner);
                response.put("draw", cls.draw);
                response.put("timeout_draw", cls.timeout);
                response.put("error", cls.error);
                response.put("result_line", cls.resultLine);
                response.put("match_result_line", cls.matchResultLine);
                response.put("turn", cls.turn);
                response.put("game_ms", cls.gameMs);
                response.put("request_handling_ms", reqMs);
                response.put("timeout_interrupt_trace", cls.timeoutTrace);
                response.put("log_file", jobLog.getAbsolutePath());
                response.put("state", stateSnapshot());
                emit(protocolOut, response);
            }
        } finally {
            engineLog.flush();
        }
        // Do not call System.exit: allow abnormal lingering non-daemon threads to be
        // observable in a timeout experiment (the harness terminates the process).
    }

    private static void runClassifierSelfTest(PrintStream out) {
        Map<String, String> cases = new LinkedHashMap<>();
        cases.put("win", "Game Outcome: Turn 8 (Ai(2))\n"
                + "Game Outcome: Ai(1)-Abzan Armor has won because all opponents have lost\n"
                + "Match Result: Ai(1)-Abzan Armor: 1 Ai(2)-Adaptive Enchantment: 0\n"
                + "Game Result: Game 1 ended in 5011 ms. Ai(1)-Abzan Armor has won!\n");
        cases.put("ordinary_draw", "Game Outcome: Turn 12 (Ai(1))\n"
                + "Game Result: Game 1 ended in a Draw! Took 1234 ms.\n");
        cases.put("timeout_draw_stageA_format", "Stopping slow match as draw\n"
                + "Game Result: Game 1 ended in a Timeout Draw! Took 1001 ms.\n");
        cases.put("timeout_draw_stageA_with_interrupt_trace",
                "Stopping slow match as draw\njava.lang.InterruptedException\n"
                        + "\tat java.base/java.util.concurrent.FutureTask.awaitDone(FutureTask.java:418)\n"
                        + "Game Result: Game 2 ended in a Timeout Draw! Took 1001 ms.\n");
        cases.put("timeout_inconsistent_develop_format", "Stopping slow match as draw\n"
                + "Game Outcome: Ai(1)-Abzan Armor has won because all opponents have lost\n"
                + "Game Result: Game 1 ended in 1126 ms. Ai(1)-Abzan Armor has won!\n");
        cases.put("missing_result", "Mulligan: Ai(1) has kept a hand of 7 cards\n"
                + "Could not load deck - missing.dck, match cannot start\n");
        cases.put("win_with_failure_marker", "Could not load deck - missing.dck, match cannot start\n"
                + "Game Result: Game 1 ended in 100 ms. Ai(1) has won!\n");
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("type", "classifier_selftest");
        List<Map<String, Object>> results = new ArrayList<>();
        for (Map.Entry<String, String> e : cases.entrySet()) {
            Classification c = classify(e.getValue());
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("case", e.getKey());
            r.put("status", c.status);
            r.put("game_result", c.gameResult);
            r.put("winner", c.winner);
            r.put("draw", c.draw);
            r.put("timeout_draw", c.timeout);
            r.put("game_ms", c.gameMs);
            r.put("timeout_interrupt_trace", c.timeoutTrace);
            r.put("error", c.error);
            results.add(r);
            out.println(GSON.toJson(r));
        }
    }

    private static String validateRequest(JsonObject req) {
        if (stringOrNull(req, "format") == null || stringOrNull(req, "format").isEmpty()) {
            return "invalid request: missing format";
        }
        if (stringOrNull(req, "deck_dir") == null || stringOrNull(req, "deck_dir").isEmpty()) {
            return "invalid request: missing deck_dir";
        }
        if (!req.has("decks") || !req.get("decks").isJsonArray()
                || req.getAsJsonArray("decks").size() == 0) {
            return "invalid request: decks must be a non-empty array";
        }
        for (JsonElement e : req.getAsJsonArray("decks")) {
            if (!e.isJsonPrimitive() || e.getAsString().isEmpty()) {
                return "invalid request: deck entries must be non-empty strings";
            }
        }
        if (!req.has("seed") || !req.get("seed").isJsonPrimitive()) {
            return "invalid request: missing numeric seed";
        }
        try {
            req.get("seed").getAsLong();
        } catch (Throwable t) {
            return "invalid request: seed must be an integer";
        }
        if (!req.has("game_config") || !req.get("game_config").isJsonObject()) {
            return "invalid request: missing game_config object";
        }
        JsonObject gc = req.getAsJsonObject("game_config");
        if (!gc.has("timeout_seconds") || !gc.get("timeout_seconds").isJsonPrimitive()) {
            return "invalid request: missing game_config.timeout_seconds";
        }
        try {
            int timeout = gc.get("timeout_seconds").getAsInt();
            if (timeout <= 0) {
                return "invalid request: game_config.timeout_seconds must be positive";
            }
        } catch (Throwable t) {
            return "invalid request: game_config.timeout_seconds must be an integer";
        }
        return null;
    }

    private static void runInitOnce(JsonObject req) {
        GameType type = GameType.valueOf(WordUtil.capitalize(stringOrNull(req, "format")));
        JsonObject gc = req.getAsJsonObject("game_config");
        int timeoutSeconds = gc.get("timeout_seconds").getAsInt();
        boolean quiet = !gc.has("quiet") || gc.get("quiet").getAsBoolean();
        List<String> aiProfiles = new ArrayList<>();
        if (gc.has("ai_profiles") && gc.get("ai_profiles").isJsonArray()) {
            for (JsonElement e : gc.getAsJsonArray("ai_profiles")) {
                aiProfiles.add(e.getAsString());
            }
        }
        String deckDir = stringOrNull(req, "deck_dir");
        long seed = req.get("seed").getAsLong();

        GameRules rules = new GameRules(type);
        rules.setAppliedVariants(EnumSet.of(type));
        rules.setSimTimeout(timeoutSeconds);

        // Mirror SimulateMatch.simulate: seed the runner thread's stream before player
        // creation. Each spawn's TimeLimitedCodeBlock executor thread inherits the
        // current seeded InheritableThreadLocal stream.
        MyRandom.setRandom(new Random(seed));

        List<RegisteredPlayer> players = new ArrayList<>();
        JsonArray decks = req.getAsJsonArray("decks");
        for (int i = 0; i < decks.size(); i++) {
            String deckName = decks.get(i).getAsString();
            File deckFile = new File(deckDir, deckName);
            Deck deck;
            try {
                deck = DeckSerializer.fromFile(deckFile);
            } catch (Throwable t) {
                throw new RuntimeException("Could not load deck - " + deckName + ": " + t, t);
            }
            if (deck == null) {
                throw new RuntimeException("Could not load deck - " + deckName + " (file "
                        + deckFile.getAbsolutePath() + ")");
            }
            String profile = aiProfiles.size() > i ? aiProfiles.get(i) : "";
            String name = "Ai(" + (i + 1) + ")-" + deck.getName();
            RegisteredPlayer rp;
            if (type == GameType.Commander) {
                rp = RegisteredPlayer.forCommander(deck);
            } else if (type == GameType.DuelCommander) {
                rp = RegisteredPlayer.forVariants(decks.size(), EnumSet.of(type), deck, null, false, null, null);
            } else {
                rp = new RegisteredPlayer(deck);
            }
            rp.setPlayer(GamePlayerUtil.createAiPlayer(name, i, profile));
            players.add(rp);
        }
        Match match = new Match(rules, players, "Test");
        SimulateMatch.simulateSingleMatch(match, 0, !quiet);
    }

    private static void runSimCall(JsonObject req) {
        JsonObject gc = req.getAsJsonObject("game_config");
        int timeoutSeconds = gc.get("timeout_seconds").getAsInt();
        boolean quiet = !gc.has("quiet") || gc.get("quiet").getAsBoolean();
        List<String> args = new ArrayList<>();
        args.add("sim");
        args.add("-f");
        args.add(stringOrNull(req, "format"));
        args.add("-d");
        for (JsonElement e : req.getAsJsonArray("decks")) {
            args.add(e.getAsString());
        }
        args.add("-D");
        args.add(stringOrNull(req, "deck_dir"));
        args.add("-s");
        args.add(String.valueOf(req.get("seed").getAsLong()));
        args.add("-c");
        args.add(String.valueOf(timeoutSeconds));
        args.add("-n");
        args.add("1");
        if (quiet) {
            args.add("-q");
        }
        if (gc.has("ai_profiles") && gc.get("ai_profiles").isJsonArray()) {
            List<String> profiles = new ArrayList<>();
            boolean anyNonEmpty = false;
            for (JsonElement e : gc.getAsJsonArray("ai_profiles")) {
                String profile = e.getAsString();
                profiles.add(profile);
                if (!profile.isEmpty()) {
                    anyNonEmpty = true;
                }
            }
            // The production CLI parser cannot accept empty option values; omitting -a is
            // equivalent to leaving every player on the default profile.
            if (anyNonEmpty) {
                args.add("-a");
                args.addAll(profiles);
            }
        }
        SimulateMatch.simulate(args.toArray(new String[0]));
    }

    private static Map<String, Object> baseResponse(String workerId, String mode, long initMs,
                                                    String jobId, JsonObject req) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("type", "response");
        r.put("worker_id", workerId);
        r.put("mode", mode);
        r.put("job_id", jobId);
        r.put("worker_init_ms", initMs);
        r.put("config", stringOrNull(req, "config"));
        r.put("format", stringOrNull(req, "format"));
        r.put("seed", req.get("seed").getAsLong());
        List<String> decks = new ArrayList<>();
        for (JsonElement e : req.getAsJsonArray("decks")) {
            decks.add(e.getAsString());
        }
        r.put("decks", decks);
        return r;
    }

    private static Map<String, Object> protocolError(String workerId, String mode, long initMs,
                                                     String jobId, String error) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("type", "response");
        r.put("worker_id", workerId);
        r.put("mode", mode);
        r.put("job_id", jobId);
        r.put("worker_init_ms", initMs);
        r.put("status", "error");
        r.put("execution_status", "rejected");
        r.put("game_result", null);
        r.put("winner", null);
        r.put("draw", false);
        r.put("timeout_draw", false);
        r.put("error", error);
        r.put("result_line", null);
        r.put("match_result_line", null);
        r.put("turn", null);
        r.put("game_ms", null);
        r.put("log_file", null);
        r.put("state", stateSnapshot());
        return r;
    }

    private static Classification classify(String text) {
        Classification c = new Classification();
        String[] lines = text.split("\\R");
        List<String> failures = new ArrayList<>();
        String lastResult = null;
        String lastMatch = null;
        int turn = -1;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.contains("Game Result:")) {
                lastResult = line;
            }
            if (line.contains("Match Result:")) {
                lastMatch = line;
            }
            Matcher tm = TURN.matcher(line);
            if (tm.find()) {
                turn = Integer.parseInt(tm.group(1));
            }
            if (STACK_LINE.matcher(line).find()) {
                failures.add(line);
                continue;
            }
            for (String marker : FAILURE_MARKERS) {
                if (line.contains(marker)) {
                    failures.add(line);
                    break;
                }
            }
        }
        boolean timeoutMarker = text.contains("Stopping slow match as draw")
                || text.contains("Stopping slow match as a draw");
        boolean timeoutTrace = false;
        if (lastResult != null) {
            Matcher w = GAME_RESULT_WIN.matcher(lastResult);
            Matcher d = GAME_RESULT_DRAW.matcher(lastResult);
            Matcher td = GAME_RESULT_TIMEOUT_DRAW.matcher(lastResult);
            if (w.find()) {
                c.gameMs = Integer.parseInt(w.group(2));
                c.winner = w.group(3);
                c.resultLine = lastResult;
            } else if (td.find()) {
                c.gameMs = Integer.parseInt(td.group(2));
                c.draw = true;
                c.timeout = true;
                c.resultLine = lastResult;
            } else if (d.find()) {
                c.gameMs = Integer.parseInt(d.group(2));
                c.draw = true;
                c.timeout = timeoutMarker;
                c.resultLine = lastResult;
            } else {
                failures.add("unrecognized Game Result line: " + lastResult);
                c.resultLine = lastResult;
            }
        }
        c.matchResultLine = lastMatch;
        c.turn = turn < 0 ? null : turn;
        boolean cleanTimeoutDraw = timeoutMarker && c.draw && c.timeout
                && c.winner == null && c.gameMs != null;
        if (cleanTimeoutDraw) {
            // A timeout abort legitimately produces an interruption stack trace. It is not
            // a failure when the final outcome is a clean draw, but non-stack failure
            // markers (missing deck, malformed output, etc.) still invalidate the job.
            List<String> nonStack = new ArrayList<>();
            for (String f : failures) {
                if (!STACK_LINE.matcher(f).find()) {
                    nonStack.add(f);
                }
            }
            if (nonStack.isEmpty()) {
                // Keep the raw trace in the log; only drop stack lines here.
                timeoutTrace = !failures.isEmpty();
                failures.clear();
                c.status = "completed";
                c.gameResult = "timeout_draw";
                c.error = null;
            } else {
                failures = nonStack;
            }
        }
        c.timeoutTrace = timeoutTrace;
        if ("completed".equals(c.status)) {
            return c;
        }
        if (timeoutMarker && !c.draw) {
            c.status = "error";
            c.gameResult = null;
            c.winner = null;
            c.draw = false;
            c.timeout = false;
            c.error = "inconsistent timeout output: timeout marker present but Game Result reports a winner ("
                    + lastResult + ")";
        } else if (!failures.isEmpty()) {
            c.status = "error";
            c.gameResult = null;
            c.winner = null;
            c.draw = false;
            c.timeout = false;
            List<String> trimmed = failures.subList(0, Math.min(4, failures.size()));
            c.error = String.join(" | ", trimmed);
        } else if (lastResult == null) {
            c.status = "error";
            c.error = "no Game Result line (incomplete or rejected game)";
        } else {
            c.status = "completed";
            if (c.winner != null) {
                c.gameResult = "win";
            } else if (c.timeout) {
                c.gameResult = "timeout_draw";
            } else {
                c.gameResult = "draw";
            }
        }
        return c;
    }

    private static Map<String, Object> stateSnapshot() {
        Map<String, Object> s = new LinkedHashMap<>();
        Runtime rt = Runtime.getRuntime();
        s.put("heap_used_bytes", rt.totalMemory() - rt.freeMemory());
        s.put("heap_total_bytes", rt.totalMemory());
        s.put("heap_max_bytes", rt.maxMemory());
        s.put("thread_count", Thread.getAllStackTraces().size());
        s.put("game_max_id", readStaticInt(Game.class, "maxId"));
        s.put("aitimeout_slots", readMapSize(AITimeoutTracker.class, "SLOTS"));
        Object reader = readStaticObject(FModel.class, "reader");
        s.put("fmodel_reader_identity", reader == null ? null : System.identityHashCode(reader));
        try {
            s.put("magic_db_identity", System.identityHashCode(FModel.getMagicDb()));
        } catch (Throwable t) {
            s.put("magic_db_identity", null);
        }
        try {
            s.put("localizer_identity", System.identityHashCode(Localizer.getInstance()));
        } catch (Throwable t) {
            s.put("localizer_identity", null);
        }
        return s;
    }

    private static List<String> threadNames() {
        List<String> names = new ArrayList<>();
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            names.add(t.getName() + "|" + t.getState().name() + "|" + (t.isDaemon() ? "daemon" : "non-daemon"));
        }
        names.sort(String::compareTo);
        return names;
    }

    private static Integer readStaticInt(Class<?> cls, String name) {
        try {
            Field f = cls.getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Integer readMapSize(Class<?> cls, String name) {
        try {
            Field f = cls.getDeclaredField(name);
            f.setAccessible(true);
            Object v = f.get(null);
            return v instanceof Map ? ((Map<?, ?>) v).size() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object readStaticObject(Class<?> cls, String name) {
        try {
            Field f = cls.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String stringOrNull(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull() || !obj.get(key).isJsonPrimitive()) {
            return null;
        }
        return obj.get(key).getAsString();
    }

    private static String sanitize(String id) {
        return id.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static void emit(PrintStream protocolOut, Map<String, Object> message) {
        protocolOut.println(GSON.toJson(message));
        protocolOut.flush();
    }

    private static final class Classification {
        String status = "error";
        String gameResult;
        String winner;
        boolean draw;
        boolean timeout;
        String error;
        String resultLine;
        String matchResultLine;
        Integer turn;
        Integer gameMs;
        boolean timeoutTrace;
    }
}
