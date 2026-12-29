package goldforge.worker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import forge.MulliganDefs;

final class TestFixtures {
    static final long SEED = 1001L;
    static final long FOUR_PLAYER_SEED = 2001L;
    static final String PROFILE1 = "Default";
    static final String PROFILE2 = "Hard";
    static final String DECK1_NAME = "Adaptive Enchantment [C18] [2018].dck";
    static final String DECK2_NAME = "Vampiric Bloodlust [C17] [2017].dck";
    static final String FOUR_DECK1_NAME = "Abzan Armor [TDC] [2025].dck";
    static final String FOUR_DECK2_NAME = "Adaptive Enchantment [C18] [2018].dck";
    static final String FOUR_DECK3_NAME = "Ahoy Mateys [LCC] [2023].dck";
    static final String FOUR_DECK4_NAME = "Animated Army [BLC] [2024].dck";

    static final Path RESOURCES_ROOT = findResourcesRoot();
    static final Path DECK1 = RESOURCES_ROOT.resolve("quest/commanderprecons").resolve(DECK1_NAME);
    static final Path DECK2 = RESOURCES_ROOT.resolve("quest/commanderprecons").resolve(DECK2_NAME);
    static final Path FOUR_DECK1 = RESOURCES_ROOT.resolve("quest/commanderprecons").resolve(FOUR_DECK1_NAME);
    static final Path FOUR_DECK2 = RESOURCES_ROOT.resolve("quest/commanderprecons").resolve(FOUR_DECK2_NAME);
    static final Path FOUR_DECK3 = RESOURCES_ROOT.resolve("quest/commanderprecons").resolve(FOUR_DECK3_NAME);
    static final Path FOUR_DECK4 = RESOURCES_ROOT.resolve("quest/commanderprecons").resolve(FOUR_DECK4_NAME);

    private static BootstrapContext sharedContext;

    private TestFixtures() {
    }

    static synchronized BootstrapContext bootstrap() {
        if (sharedContext == null) {
            sharedContext = HeadlessBootstrap.bootstrap(RESOURCES_ROOT, MulliganDefs.MulliganRule.London);
        }
        return sharedContext;
    }

    static HeadlessWorker workerWithSharedContext(final GameRunner runner) {
        final BootstrapContext context = bootstrap();
        return new HeadlessWorker((resources, mulligan) -> context, runner);
    }

    static HeadlessWorker workerWithoutBootstrap() {
        return new HeadlessWorker(
                (resources, mulligan) -> {
                    throw new AssertionError("bootstrap must not be called for invalid input");
                },
                (context, input) -> {
                    throw new AssertionError("game must not be run for invalid input");
                });
    }

    static WorkerRequest validRequest(final String jobId) {
        return request(jobId, DECK1, DECK2, PROFILE1, PROFILE2, SEED, 300_000L, "London");
    }

    static WorkerRequest request(final String jobId, final Path deck1, final Path deck2,
                                 final String profile1, final String profile2, final long seed,
                                 final long timeoutMs, final String mulligan) {
        return new WorkerRequest(jobId, RESOURCES_ROOT, deck1, deck2, profile1, profile2,
                seed, timeoutMs, mulligan);
    }

    static WorkerRequest validFourPlayerRequest(final String jobId) {
        return request4(jobId, FOUR_DECK1, FOUR_DECK2, FOUR_DECK3, FOUR_DECK4,
                "Default", "Default", "Default", "Default", FOUR_PLAYER_SEED, 300_000L, "London");
    }

    static WorkerRequest request4(final String jobId, final Path deck1, final Path deck2,
                                  final Path deck3, final Path deck4, final String profile1,
                                  final String profile2, final String profile3, final String profile4,
                                  final long seed, final long timeoutMs, final String mulligan) {
        return new WorkerRequest(jobId, RESOURCES_ROOT, deck1, deck2, deck3, deck4,
                profile1, profile2, profile3, profile4, seed, timeoutMs, mulligan);
    }

    static String deckLine(final Path deck, final String wantedSection) {
        try {
            boolean inSection = false;
            for (final String raw : Files.readAllLines(deck, StandardCharsets.UTF_8)) {
                final String line = raw.trim();
                if (line.startsWith("[") && line.endsWith("]")) {
                    inSection = line.substring(1, line.length() - 1).equalsIgnoreCase(wantedSection);
                    continue;
                }
                if (inSection && !line.isEmpty() && !line.startsWith("#") && !line.startsWith(";")) {
                    return line;
                }
            }
        } catch (final IOException e) {
            throw new IllegalStateException("Could not read fixture deck " + deck, e);
        }
        throw new IllegalStateException("Fixture deck " + deck + " has no line in [" + wantedSection + "]");
    }

    static Path writeDeck(final String fileName, final List<String> lines) throws IOException {
        final Path dir = Files.createTempDirectory("goldforge-worker-test-deck-");
        final Path file = dir.resolve(fileName);
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }

    static void deleteRecursively(final Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (var walk = Files.walk(path)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (final IOException ignored) {
                    // Best-effort test temp cleanup.
                }
            });
        } catch (final IOException ignored) {
            // Best-effort test temp cleanup.
        }
    }

    private static Path findResourcesRoot() {
        Path current = Path.of("").toAbsolutePath().normalize();
        while (current != null) {
            final Path candidate = current.resolve("forge-gui").resolve("res");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate forge-gui/res from working directory "
                + Path.of("").toAbsolutePath());
    }

    static Path repositoryRoot() {
        return RESOURCES_ROOT.getParent().getParent();
    }
}
