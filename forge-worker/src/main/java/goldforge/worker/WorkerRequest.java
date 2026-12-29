package goldforge.worker;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import forge.MulliganDefs;

/**
 * One headless Commander job request for exactly two or four players.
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
    private final List<Path> decks;
    private final List<String> profiles;
    private final long seed;
    private final long timeoutMs;
    private final String mulligan;
    private final MulliganDefs.MulliganRule mulliganRule;

    public WorkerRequest(final String jobId, final Path resources, final Path deck1, final Path deck2,
                         final String profile1, final String profile2, final long seed,
                         final long timeoutMs, final String mulligan) {
        this(jobId, resources, deck1, deck2, null, null, profile1, profile2, null, null,
                seed, timeoutMs, mulligan);
    }

    public WorkerRequest(final String jobId, final Path resources,
                         final Path deck1, final Path deck2, final Path deck3, final Path deck4,
                         final String profile1, final String profile2, final String profile3,
                         final String profile4, final long seed, final long timeoutMs,
                         final String mulligan) {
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
        final boolean hasThird = deck3 != null || profile3 != null;
        final boolean hasFourth = deck4 != null || profile4 != null;
        if (hasThird != hasFourth) {
            throw new InvalidInputException("invalid-argument",
                    "player3 and player4 configurations must be provided together; exactly 2 or 4 players are supported");
        }
        if (hasThird) {
            if (deck3 == null || profile3 == null || profile3.isBlank()) {
                throw new InvalidInputException("invalid-argument",
                        "incomplete player3 configuration: deck3 and profile3 are required");
            }
            if (deck4 == null || profile4 == null || profile4.isBlank()) {
                throw new InvalidInputException("invalid-argument",
                        "incomplete player4 configuration: deck4 and profile4 are required");
            }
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
        final List<Path> normalizedDecks = new ArrayList<>(4);
        normalizedDecks.add(deck1.toAbsolutePath().normalize());
        normalizedDecks.add(deck2.toAbsolutePath().normalize());
        if (hasThird) {
            normalizedDecks.add(deck3.toAbsolutePath().normalize());
            normalizedDecks.add(deck4.toAbsolutePath().normalize());
        }
        this.decks = Collections.unmodifiableList(normalizedDecks);
        final List<String> normalizedProfiles = new ArrayList<>(4);
        normalizedProfiles.add(profile1.trim());
        normalizedProfiles.add(profile2.trim());
        if (hasThird) {
            normalizedProfiles.add(profile3.trim());
            normalizedProfiles.add(profile4.trim());
        }
        this.profiles = Collections.unmodifiableList(normalizedProfiles);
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
        return decks.get(0);
    }

    public Path deck2() {
        return decks.get(1);
    }

    public Path deck3() {
        return decks.size() > 2 ? decks.get(2) : null;
    }

    public Path deck4() {
        return decks.size() > 3 ? decks.get(3) : null;
    }

    public List<Path> decks() {
        return decks;
    }

    public String profile1() {
        return profiles.get(0);
    }

    public String profile2() {
        return profiles.get(1);
    }

    public String profile3() {
        return profiles.size() > 2 ? profiles.get(2) : null;
    }

    public String profile4() {
        return profiles.size() > 3 ? profiles.get(3) : null;
    }

    public List<String> profiles() {
        return profiles;
    }

    public int playerCount() {
        return decks.size();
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
                && resources.equals(that.resources) && decks.equals(that.decks)
                && profiles.equals(that.profiles) && mulligan.equals(that.mulligan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(jobId, resources, decks, profiles, seed, timeoutMs, mulligan);
    }
}
