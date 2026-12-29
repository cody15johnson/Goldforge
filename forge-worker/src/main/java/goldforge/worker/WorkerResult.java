package goldforge.worker;

import java.util.ArrayList;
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
    private final int playerCount;
    private final String mulligan;
    private final Long timeoutMs;
    private final String profile1;
    private final String profile2;
    private final DeckSummary deck1;
    private final DeckSummary deck2;
    private final ManifestReport resources;
    private final BootstrapInfo bootstrap;
    private final GameRunReport game;
    private final long durationMs;
    private final String engineRevision;
    private final String engineVersion;

    private WorkerResult(final String jobId, final Long seed, final WorkerStatus status,
                         final String terminationReason, final ErrorInfo error, final String gameType,
                         final int playerCount, final String mulligan, final Long timeoutMs,
                         final String profile1, final String profile2, final DeckSummary deck1,
                         final DeckSummary deck2, final ManifestReport resources,
                         final BootstrapInfo bootstrap, final GameRunReport game, final long durationMs) {
        this.jobId = jobId;
        this.seed = seed;
        this.status = status;
        this.terminationReason = terminationReason;
        this.error = error;
        this.gameType = gameType;
        this.playerCount = playerCount;
        this.mulligan = mulligan;
        this.timeoutMs = timeoutMs;
        this.profile1 = profile1;
        this.profile2 = profile2;
        this.deck1 = deck1;
        this.deck2 = deck2;
        this.resources = resources;
        this.bootstrap = bootstrap;
        this.game = game;
        this.durationMs = durationMs;
        this.engineRevision = EngineRevision.current();
        this.engineVersion = EngineRevision.version();
    }

    static WorkerResult completed(final WorkerRequest request, final ManifestReport resources,
                                  final DeckSummary deck1, final DeckSummary deck2,
                                  final BootstrapInfo bootstrap, final GameRunReport game,
                                  final long durationMs) {
        final String reason = game.winCondition() == null || game.winCondition().isBlank()
                ? game.classification()
                : game.winCondition();
        return new WorkerResult(request.jobId(), request.seed(), WorkerStatus.COMPLETED, reason, null,
                request.gameType(), 2, request.mulligan(), request.timeoutMs(),
                request.profile1(), request.profile2(), deck1, deck2, resources, bootstrap, game, durationMs);
    }

    static WorkerResult failure(final WorkerRequest request, final ManifestReport resources,
                                final DeckSummary deck1, final DeckSummary deck2,
                                final WorkerStatus status, final String category, final String message,
                                final String exceptionType, final BootstrapInfo bootstrap,
                                final long durationMs) {
        if (status == WorkerStatus.COMPLETED || status == null) {
            throw new IllegalArgumentException("failure status must not be COMPLETED");
        }
        final ErrorInfo error = new ErrorInfo(category, message, exceptionType);
        return new WorkerResult(request.jobId(), request.seed(), status, reasonFor(status), error,
                request.gameType(), 2, request.mulligan(), request.timeoutMs(),
                request.profile1(), request.profile2(), deck1, deck2, resources, bootstrap, null, durationMs);
    }

    static WorkerResult cliInputFailure(final String category, final String message) {
        final ErrorInfo error = new ErrorInfo(category, message, null);
        return new WorkerResult(null, null, WorkerStatus.INVALID_INPUT, reasonFor(WorkerStatus.INVALID_INPUT),
                error, WorkerRequest.GAME_TYPE, 2, null, null, null, null, null, null, null, null, null, 0L);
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

    public int playerCount() {
        return playerCount;
    }

    public String mulligan() {
        return mulligan;
    }

    public Long timeoutMs() {
        return timeoutMs;
    }

    public String profile1() {
        return profile1;
    }

    public String profile2() {
        return profile2;
    }

    public DeckSummary deck1() {
        return deck1;
    }

    public DeckSummary deck2() {
        return deck2;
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

        final Map<String, Object> profiles = new LinkedHashMap<>();
        profiles.put("player1", profile1);
        profiles.put("player2", profile2);
        out.put("ai_profiles", profiles);

        final Map<String, Object> decks = new LinkedHashMap<>();
        decks.put("deck1", deck1 == null ? null : deck1.toJsonMap());
        decks.put("deck2", deck2 == null ? null : deck2.toJsonMap());
        out.put("decks", decks);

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
