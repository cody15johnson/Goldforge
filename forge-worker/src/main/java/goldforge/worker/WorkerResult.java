package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Structured result of one headless worker request.
 *
 * <p>The result always classifies the request with a {@link WorkerStatus}. Only genuine
 * game-over outcomes are reported as {@link WorkerStatus#COMPLETED}; timeout, cancellation,
 * invalid input, initialization failure, and execution failure are distinct statuses.</p>
 */
public final class WorkerResult {
    public static final String SCHEMA = "goldforge.worker.result.v1";

    /**
     * Error details for a non-completed request.
     */
    public record ErrorInfo(String category, String message, String exception) {
        Map<String, Object> toJsonMap() {
            final Map<String, Object> out = new LinkedHashMap<>();
            out.put("category", category);
            out.put("message", message);
            out.put("exception", exception);
            return out;
        }
    }

    private final String jobId;
    private final Long seed;
    private final WorkerStatus status;
    private final String terminationReason;
    private final ErrorInfo error;
    private final String gameType;
    private final Integer playerCount;
    private final String mulligan;
    private final Long timeoutMs;
    private final List<String> profiles;
    private final List<DeckSummary> decks;
    private final ManifestReport resources;
    private final BootstrapInfo bootstrap;
    private final GameRunReport game;
    private final long durationMs;
    private final String engineRevision;
    private final String engineVersion;

    private WorkerResult(final String jobId, final Long seed, final WorkerStatus status,
                         final String terminationReason, final ErrorInfo error, final String gameType,
                         final Integer playerCount, final String mulligan, final Long timeoutMs,
                         final List<String> profiles, final List<DeckSummary> decks,
                         final ManifestReport resources, final BootstrapInfo bootstrap,
                         final GameRunReport game, final long durationMs) {
        this.jobId = jobId;
        this.seed = seed;
        this.status = status;
        this.terminationReason = terminationReason;
        this.error = error;
        this.gameType = gameType;
        this.playerCount = playerCount;
        this.mulligan = mulligan;
        this.timeoutMs = timeoutMs;
        this.profiles = Collections.unmodifiableList(new ArrayList<>(profiles));
        this.decks = Collections.unmodifiableList(new ArrayList<>(decks));
        this.resources = resources;
        this.bootstrap = bootstrap;
        this.game = game;
        this.durationMs = durationMs;
        this.engineRevision = EngineRevision.current();
        this.engineVersion = EngineRevision.version();
    }

    static WorkerResult completed(final WorkerRequest request, final ManifestReport resources,
                                  final List<DeckSummary> decks, final BootstrapInfo bootstrap,
                                  final GameRunReport game, final long durationMs) {
        final String reason = game.winCondition() == null || game.winCondition().isBlank()
                ? game.classification()
                : game.winCondition();
        return new WorkerResult(request.jobId(), request.seed(), WorkerStatus.COMPLETED, reason, null,
                request.gameType(), request.playerCount(), request.mulligan(), request.timeoutMs(),
                request.profiles(), decks, resources, bootstrap, game, durationMs);
    }

    static WorkerResult failure(final WorkerRequest request, final ManifestReport resources,
                                final List<DeckSummary> decks, final WorkerStatus status,
                                final String category, final String message, final String exceptionType,
                                final BootstrapInfo bootstrap, final long durationMs) {
        if (status == WorkerStatus.COMPLETED || status == null) {
            throw new IllegalArgumentException("failure status must not be COMPLETED");
        }
        final ErrorInfo error = new ErrorInfo(category, message, exceptionType);
        return new WorkerResult(request.jobId(), request.seed(), status, reasonFor(status), error,
                request.gameType(), request.playerCount(), request.mulligan(), request.timeoutMs(),
                request.profiles(), decks == null ? pathOnlyDecks(request) : decks,
                resources, bootstrap, null, durationMs);
    }

    static WorkerResult cliInputFailure(final String category, final String message,
                                        final Integer playerCount) {
        final ErrorInfo error = new ErrorInfo(category, message, null);
        final int seatCount = playerCount == null ? 0 : playerCount;
        return new WorkerResult(null, null, WorkerStatus.INVALID_INPUT, reasonFor(WorkerStatus.INVALID_INPUT),
                error, WorkerRequest.GAME_TYPE, playerCount, null, null,
                nullList(seatCount), nullList(seatCount), null, null, null, 0L);
    }

    static List<DeckSummary> pathOnlyDecks(final WorkerRequest request) {
        final List<DeckSummary> summaries = new ArrayList<>(request.playerCount());
        for (final java.nio.file.Path deck : request.decks()) {
            summaries.add(DeckSummary.pathOnly(deck));
        }
        return summaries;
    }

    private static <T> List<T> nullList(final int size) {
        final List<T> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            values.add(null);
        }
        return values;
    }

    private static String reasonFor(final WorkerStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
    }

    public String jobId() {
        return jobId;
    }

    public Long seed() {
        return seed;
    }

    public WorkerStatus status() {
        return status;
    }

    public boolean completed() {
        return status == WorkerStatus.COMPLETED;
    }

    public int exitCode() {
        return status.exitCode();
    }

    public String terminationReason() {
        return terminationReason;
    }

    public ErrorInfo error() {
        return error;
    }

    public String gameType() {
        return gameType;
    }

    public Integer playerCount() {
        return playerCount;
    }

    public String mulligan() {
        return mulligan;
    }

    public Long timeoutMs() {
        return timeoutMs;
    }

    public String profile1() {
        return profileAt(0);
    }

    public String profile2() {
        return profileAt(1);
    }

    public String profile3() {
        return profileAt(2);
    }

    public String profile4() {
        return profileAt(3);
    }

    public List<String> profiles() {
        return profiles;
    }

    private String profileAt(final int index) {
        return index < profiles.size() ? profiles.get(index) : null;
    }

    public DeckSummary deck1() {
        return deckAt(0);
    }

    public DeckSummary deck2() {
        return deckAt(1);
    }

    public DeckSummary deck3() {
        return deckAt(2);
    }

    public DeckSummary deck4() {
        return deckAt(3);
    }

    public List<DeckSummary> decks() {
        return decks;
    }

    private DeckSummary deckAt(final int index) {
        return index < decks.size() ? decks.get(index) : null;
    }

    public ManifestReport resources() {
        return resources;
    }

    public BootstrapInfo bootstrap() {
        return bootstrap;
    }

    public GameRunReport game() {
        return game;
    }

    public long durationMs() {
        return durationMs;
    }

    public String engineRevision() {
        return engineRevision;
    }

    public String engineVersion() {
        return engineVersion;
    }

    public String toJson() {
        return Json.stringify(toJsonMap());
    }

    public Map<String, Object> toJsonMap() {
        final Map<String, Object> out = new LinkedHashMap<>();
        out.put("schema", SCHEMA);
        out.put("status", status.name());
        out.put("completed", completed());
        out.put("exit_code", exitCode());
        out.put("termination_reason", terminationReason);
        out.put("job_id", jobId);
        out.put("seed", seed);
        out.put("game_type", gameType);
        out.put("player_count", playerCount);
        out.put("mulligan", mulligan);
        out.put("timeout_ms", timeoutMs);

        final Map<String, Object> profileMap = new LinkedHashMap<>();
        profileMap.put("player1", profile1());
        profileMap.put("player2", profile2());
        if (Integer.valueOf(4).equals(playerCount)) {
            profileMap.put("player3", profile3());
            profileMap.put("player4", profile4());
        }
        out.put("ai_profiles", profileMap);

        final Map<String, Object> deckMap = new LinkedHashMap<>();
        deckMap.put("deck1", deck1() == null ? null : deck1().toJsonMap());
        deckMap.put("deck2", deck2() == null ? null : deck2().toJsonMap());
        if (Integer.valueOf(4).equals(playerCount)) {
            deckMap.put("deck3", deck3() == null ? null : deck3().toJsonMap());
            deckMap.put("deck4", deck4() == null ? null : deck4().toJsonMap());
        }
        out.put("decks", deckMap);

        out.put("resources", resources == null ? null : resources.toJsonMap());
        out.put("bootstrap", bootstrap == null ? null : bootstrap.toJsonMap());
        out.put("game", game == null ? null : game.toJsonMap());
        out.put("error", error == null ? null : error.toJsonMap());
        out.put("warnings", warnings());

        final Map<String, Object> engine = new LinkedHashMap<>();
        engine.put("revision", engineRevision);
        engine.put("version", engineVersion);
        engine.put("java_version", System.getProperty("java.version"));
        engine.put("os_name", System.getProperty("os.name"));
        engine.put("os_version", System.getProperty("os.version"));
        engine.put("os_arch", System.getProperty("os.arch"));
        out.put("engine", engine);
        out.put("duration_ms", durationMs);
        return out;
    }

    private List<String> warnings() {
        final List<String> warnings = new ArrayList<>();
        if (resources != null) {
            for (final String missing : resources.missingOptional()) {
                warnings.add("Optional resource missing: " + missing);
            }
        }
        return warnings;
    }
}
