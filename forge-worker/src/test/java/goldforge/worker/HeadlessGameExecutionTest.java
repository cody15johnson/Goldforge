package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testng.annotations.Test;

import forge.util.MyRandom;

/**
 * End-to-end headless Commander execution tests, including deterministic reruns.
 */
public class HeadlessGameExecutionTest {
    private static final String FIRST_JOB = "goldforge-e2e-run-1";
    private static final String SECOND_JOB = "goldforge-e2e-run-2";
    private static WorkerResult firstRun;
    private static WorkerResult secondRun;

    private static synchronized WorkerResult firstRun() {
        if (firstRun == null) {
            firstRun = runRealGame(FIRST_JOB);
        }
        return firstRun;
    }

    private static synchronized WorkerResult secondRun() {
        if (secondRun == null) {
            secondRun = runRealGame(SECOND_JOB);
        }
        return secondRun;
    }

    private static WorkerResult runRealGame(final String jobId) {
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext(new ForgeGameRunner());
        return worker.execute(TestFixtures.validRequest(jobId));
    }

    @Test
    public void runsCompleteTwoPlayerCommanderGameWithStructuredResult() throws IOException {
        final WorkerResult result = firstRun();

        assertTrue(result.completed(), "expected completed game: " + result.toJson());
        assertEquals(result.status(), WorkerStatus.COMPLETED);
        assertEquals(result.exitCode(), 0);
        assertEquals(result.jobId(), FIRST_JOB);
        assertEquals(result.seed(), TestFixtures.SEED);
        assertEquals(result.gameType(), "Commander");
        assertEquals(result.playerCount(), 2);
        assertEquals(result.mulligan(), "London");
        assertEquals(result.timeoutMs().longValue(), 300_000L);
        assertEquals(result.profile1(), TestFixtures.PROFILE1);
        assertEquals(result.profile2(), TestFixtures.PROFILE2);
        assertNotNull(result.engineRevision());
        assertFalse(result.engineRevision().isBlank());
        assertNotNull(result.engineVersion());
        assertNull(result.error());
        assertEquals(result.terminationReason(), "AllOpponentsLost");
        assertTrue(result.durationMs() >= 0L);

        assertEquals(result.deck1().name(), "Adaptive Enchantment [C18] [2018]");
        assertEquals(result.deck2().name(), "Vampiric Bloodlust [C17] [2017]");
        assertEquals(result.deck1().sha256(), sha256(TestFixtures.DECK1));
        assertEquals(result.deck2().sha256(), sha256(TestFixtures.DECK2));
        assertEquals(result.deck1().mainCardCount().intValue(), 99);
        assertEquals(result.deck2().mainCardCount().intValue(), 99);
        assertEquals(result.deck1().commanders(), List.of("Estrid, the Masked"));
        assertEquals(result.deck2().commanders(), List.of("Edgar Markov"));

        assertNotNull(result.resources());
        assertTrue(result.resources().ok());
        assertEquals(result.resources().missingRequired(), List.of());
        assertEquals(result.resources().missingOptional(), List.of());
        assertNotNull(result.bootstrap());
        assertTrue(result.bootstrap().durationMs() >= 0L);
        assertTrue(result.bootstrap().availableProfiles().containsAll(
                List.of("Cautious", "Default", "Experimental", "Hard", "Hardest", "Reckless")));
        assertEquals(result.bootstrap().warnings(), List.of());

        final GameRunReport game = result.game();
        assertNotNull(game);
        assertEquals(game.classification(), "WIN");
        assertFalse(game.draw());
        assertEquals(game.winCondition(), "AllOpponentsLost");
        assertNotNull(game.winnerIndex());
        assertTrue(game.winnerIndex() == 1 || game.winnerIndex() == 2);
        assertNotNull(game.winnerName());
        assertFalse(game.winnerName().isBlank());
        assertTrue(game.turnCount() > 0, "expected a positive terminal turn count: " + game.turnCount());
        assertEquals(game.startingLife(), 40);
        assertNotNull(game.playerOutcomes());
        assertEquals(game.playerOutcomes().size(), 2);
        assertTrue(game.playDurationMs() >= 0L);

        final String json = result.toJson();
        assertTrue(json.startsWith("{"), json);
        assertTrue(json.contains("\"schema\":\"goldforge.worker.result.v1\""), json);
        assertTrue(json.contains("\"status\":\"COMPLETED\""), json);
        assertTrue(json.contains("\"completed\":true"), json);
        assertTrue(json.contains("\"exit_code\":0"), json);
        assertTrue(json.contains("\"job_id\":\"" + FIRST_JOB + "\""), json);
        assertTrue(json.contains("\"seed\":" + TestFixtures.SEED), json);
        assertTrue(json.contains("\"game_type\":\"Commander\""), json);
        assertTrue(json.contains("\"player_count\":2"), json);
        assertTrue(json.contains("\"mulligan\":\"London\""), json);
        assertTrue(json.contains("\"completion_status\":\"COMPLETED\""), json);
        assertTrue(json.contains("\"classification\":\"WIN\""), json);
        assertTrue(json.contains("\"starting_life\":40"), json);
        assertTrue(json.contains("\"sha256\":\"" + result.deck1().sha256() + "\""), json);
        assertTrue(json.contains("\"error\":null"), json);
    }

    @Test
    public void sameFixtureAndSeedAreDeterministicAcrossRuns() {
        final WorkerResult first = firstRun();
        final WorkerResult second = secondRun();
        assertTrue(first.completed(), first.toJson());
        assertTrue(second.completed(), second.toJson());

        final Map<String, Object> firstComparable = comparableOutcome(first.toJsonMap());
        final Map<String, Object> secondComparable = comparableOutcome(second.toJsonMap());
        assertEquals(secondComparable, firstComparable,
                "same fixture and seed must produce identical non-timing results");

        // Record the exact differences between the two raw result documents.
        final List<String> differences = new ArrayList<>();
        collectDifferences("", first.toJsonMap(), second.toJsonMap(), differences);
        assertTrue(differences.stream().allMatch(d -> d.startsWith("job_id:")
                        || d.startsWith("duration_ms:")
                        || d.startsWith("bootstrap.duration_ms:")
                        || d.startsWith("game.play_duration_ms:")),
                "unexpected non-timing difference: " + differences);
        System.out.println("GOLDFORGE_RERUN_DIFFERENCES=" + differences);
        System.out.println("GOLDFORGE_REPRESENTATIVE_RESULT=" + first.toJson());
    }

    @Test
    public void explicitSeedControlsWorkerThreadRandomness() {
        final long seed = 424242L;
        final WorkerResult first = runWithRecordingRunner("seed-a", seed, 242424L);
        final WorkerResult second = runWithRecordingRunner("seed-b", seed, 242424L);
        final WorkerResult different = runWithRecordingRunner("seed-c", seed + 1L, 242424L);

        assertEquals(first.seed(), seed);
        assertEquals(second.seed(), seed);
        assertEquals(different.seed(), seed + 1L);
        final String firstDraw = first.game().playerOutcomes().get(0);
        final String secondDraw = second.game().playerOutcomes().get(0);
        final String differentDraw = different.game().playerOutcomes().get(0);
        assertEquals(secondDraw, firstDraw, "same seed must produce the same worker-thread random draw");
        assertFalse(differentDraw.equals(firstDraw),
                "a different seed should change the worker-thread random stream");
    }

    @Test
    public void drawResultIsCompletedWithDrawClassification() {
        final GameRunReport draw = new GameRunReport("DRAW", null, null, true, "Draw", 12, 0, 40,
                List.of("The game is a draw"), 3L);
        final WorkerResult result = TestFixtures.workerWithSharedContext((context, input) -> draw)
                .execute(TestFixtures.validRequest("draw-classification-job"));

        assertEquals(result.status(), WorkerStatus.COMPLETED);
        assertEquals(result.exitCode(), 0);
        assertTrue(result.completed());
        assertEquals(result.terminationReason(), "Draw");
        assertNotNull(result.game());
        assertEquals(result.game().classification(), "DRAW");
        assertTrue(result.game().draw());
        assertEquals(result.game().winCondition(), "Draw");
        assertEquals(result.game().turnCount(), 12);
        assertEquals(result.game().startingLife(), 40);
        assertNull(result.game().winnerIndex());
        assertNull(result.game().winnerName());
        final String json = result.toJson();
        assertTrue(json.contains("\"classification\":\"DRAW\""), json);
        assertTrue(json.contains("\"draw\":true"), json);
        assertTrue(json.contains("\"winner\":null"), json);
        assertTrue(json.contains("\"completed\":true"), json);
    }

    @Test
    public void explicitEngineRevisionPropertyIsRecorded() {
        final String previous = System.getProperty("goldforge.engineRevision");
        try {
            System.setProperty("goldforge.engineRevision", "fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633");
            final WorkerResult result = runWithRecordingRunner("revision-job", TestFixtures.SEED, 242424L);

            assertEquals(result.engineRevision(), "fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633");
            assertTrue(result.toJson().contains(
                    "\"revision\":\"fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633\""), result.toJson());
        } finally {
            if (previous == null) {
                System.clearProperty("goldforge.engineRevision");
            } else {
                System.setProperty("goldforge.engineRevision", previous);
            }
        }
    }

    private static WorkerResult runWithRecordingRunner(final String jobId, final long seed,
                                                       final long timeoutMs) {
        final GameRunner recorder = (context, input) -> {
            final String draw = Long.toString(MyRandom.getRandom().nextLong());
            return new GameRunReport("WIN", 1, "draw-" + draw, false, "AllOpponentsLost", 1, 0, 40,
                    List.of("draw-" + draw), 0L);
        };
        final WorkerRequest request = TestFixtures.request(jobId, TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, seed,
                timeoutMs, "London");
        return TestFixtures.workerWithSharedContext(recorder).execute(request);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> comparableOutcome(final Map<String, Object> source) {
        final Map<String, Object> copy = deepCopy(source);
        copy.remove("job_id");
        copy.remove("duration_ms");
        final Map<String, Object> bootstrap = (Map<String, Object>) copy.get("bootstrap");
        if (bootstrap != null) {
            bootstrap.remove("duration_ms");
        }
        final Map<String, Object> game = (Map<String, Object>) copy.get("game");
        if (game != null) {
            game.remove("play_duration_ms");
        }
        return copy;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> deepCopy(final Map<String, Object> source) {
        final Map<String, Object> copy = new LinkedHashMap<>();
        for (final Map.Entry<String, Object> entry : source.entrySet()) {
            copy.put(entry.getKey(), deepCopyValue(entry.getValue()));
        }
        return copy;
    }

    @SuppressWarnings("unchecked")
    private static Object deepCopyValue(final Object value) {
        if (value instanceof Map<?, ?> map) {
            return deepCopy((Map<String, Object>) map);
        }
        if (value instanceof List<?> list) {
            final List<Object> copy = new ArrayList<>();
            for (final Object item : list) {
                copy.add(deepCopyValue(item));
            }
            return copy;
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private static void collectDifferences(final String prefix, final Object left, final Object right,
                                           final List<String> differences) {
        if (left instanceof Map<?, ?> leftMap && right instanceof Map<?, ?> rightMap) {
            for (final Object key : leftMap.keySet()) {
                final String path = prefix.isEmpty() ? String.valueOf(key) : prefix + "." + key;
                collectDifferences(path, leftMap.get(key), rightMap.get(key), differences);
            }
            return;
        }
        if (left instanceof List<?> leftList && right instanceof List<?> rightList) {
            if (leftList.size() != rightList.size()) {
                differences.add(prefix + ":list-size " + leftList.size() + "!=" + rightList.size());
                return;
            }
            for (int i = 0; i < leftList.size(); i++) {
                collectDifferences(prefix + "[" + i + "]", leftList.get(i), rightList.get(i), differences);
            }
            return;
        }
        if (!java.util.Objects.equals(left, right)) {
            differences.add(prefix + ":" + left + "!=" + right);
        }
    }

    private static String sha256(final Path path) throws IOException {
        final byte[] raw = Files.readAllBytes(path);
        try {
            final byte[] hash = MessageDigest.getInstance("SHA-256").digest(raw);
            final StringBuilder hex = new StringBuilder(hash.length * 2);
            for (final byte b : hash) {
                hex.append(Character.forDigit((b >>> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
