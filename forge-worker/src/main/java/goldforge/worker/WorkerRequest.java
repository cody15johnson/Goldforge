package goldforge.worker;

import java.nio.file.Path;
import java.util.Objects;

import forge.MulliganDefs;

/**
 * One headless Commander job request.
 *
 * <p>All inputs are explicit and recorded in the result. Seeds are always caller-supplied; the
 * worker never invents one.</p>
 */
public final class WorkerRequest {
    public static final String GAME_TYPE = "Commander";
    public static final long DEFAULT_TIMEOUT_MS = 300_000L;
    public static final String DEFAULT_MULLIGAN = "London";

    private final String jobId;
    private final Path resources;
    private final Path deck1;
    private final Path deck2;
    private final String profile1;
    private final String profile2;
    private final long seed;
    private final long timeoutMs;
    private final String mulligan;
    private final MulliganDefs.MulliganRule mulliganRule;

    public WorkerRequest(final String jobId, final Path resources, final Path deck1, final Path deck2,
                         final String profile1, final String profile2, final long seed,
                         final long timeoutMs, final String mulligan) {
        if (jobId == null || jobId.isBlank()) {
            throw new InvalidInputException("invalid-argument", "job id must not be blank");
        }
        if (resources == null) {
            throw new InvalidInputException("invalid-argument", "resources path is required");
        }
        if (deck1 == null || deck2 == null) {
            throw new InvalidInputException("invalid-argument", "both deck paths are required");
        }
        if (profile1 == null || profile1.isBlank() || profile2 == null || profile2.isBlank()) {
            throw new InvalidInputException("invalid-argument", "both AI profiles must be specified");
        }
        if (timeoutMs <= 0) {
            throw new InvalidInputException("invalid-argument",
                    "timeout-ms must be greater than zero (got " + timeoutMs + ")");
        }
        final String mulliganName = mulligan == null || mulligan.isBlank() ? DEFAULT_MULLIGAN : mulligan;
        try {
            this.mulliganRule = MulliganDefs.MulliganRule.valueOf(mulliganName);
        } catch (final IllegalArgumentException e) {
            throw new InvalidInputException("invalid-mulligan",
                    "unknown mulligan rule '" + mulliganName + "'; expected one of "
                            + String.join(", ", MulliganDefs.getMulliganRuleNames()), e);
        }
        this.jobId = jobId.trim();
        this.resources = resources.toAbsolutePath().normalize();
        this.deck1 = deck1.toAbsolutePath().normalize();
        this.deck2 = deck2.toAbsolutePath().normalize();
        this.profile1 = profile1.trim();
        this.profile2 = profile2.trim();
        this.seed = seed;
        this.timeoutMs = timeoutMs;
        this.mulligan = this.mulliganRule.name();
    }

    public String jobId() {
        return jobId;
    }

    public Path resources() {
        return resources;
    }

    public Path deck1() {
        return deck1;
    }

    public Path deck2() {
        return deck2;
    }

    public String profile1() {
        return profile1;
    }

    public String profile2() {
        return profile2;
    }

    public long seed() {
        return seed;
    }

    public long timeoutMs() {
        return timeoutMs;
    }

    public String mulligan() {
        return mulligan;
    }

    public MulliganDefs.MulliganRule mulliganRule() {
        return mulliganRule;
    }

    public String gameType() {
        return GAME_TYPE;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WorkerRequest that)) {
            return false;
        }
        return seed == that.seed && timeoutMs == that.timeoutMs && jobId.equals(that.jobId)
                && resources.equals(that.resources) && deck1.equals(that.deck1) && deck2.equals(that.deck2)
                && profile1.equals(that.profile1) && profile2.equals(that.profile2)
                && mulligan.equals(that.mulligan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(jobId, resources, deck1, deck2, profile1, profile2, seed, timeoutMs, mulligan);
    }
}
