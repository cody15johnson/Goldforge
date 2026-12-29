package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.testng.annotations.Test;

import forge.deck.io.DeckSerializer;
import forge.util.FileSection;
import forge.util.FileUtil;

/**
 * Deck validation tests for the headless Commander worker.
 */
public class DeckValidationTest {
    @Test
    public void validCommanderDecksResolveAndConform() {
        final BootstrapContext context = TestFixtures.bootstrap();

        final DeckValidator.DeckInput input1 = DeckValidator.readStructure(TestFixtures.DECK1, "player1");
        final DeckValidator.DeckInput input2 = DeckValidator.readStructure(TestFixtures.DECK2, "player2");
        assertEquals(input1.sha256().length(), 64);
        assertEquals(input2.sha256().length(), 64);
        assertEquals(input1.mainCardCount(), 99);
        assertEquals(input2.mainCardCount(), 99);
        assertEquals(input1.sideboardCardCount(), 0);
        assertEquals(input2.sideboardCardCount(), 0);

        final DeckValidator.ValidatedDeck validated1 =
                DeckValidator.resolveAndValidate(context, input1, "player1");
        final DeckValidator.ValidatedDeck validated2 =
                DeckValidator.resolveAndValidate(context, input2, "player2");

        assertEquals(validated1.summary().name(), "Adaptive Enchantment [C18] [2018]");
        assertEquals(validated1.summary().commanders(), List.of("Estrid, the Masked"));
        assertEquals(validated1.summary().mainCardCount().intValue(), 99);
        assertEquals(validated1.summary().sideboardCardCount().intValue(), 0);
        assertEquals(validated2.summary().name(), "Vampiric Bloodlust [C17] [2017]");
        assertEquals(validated2.summary().commanders(), List.of("Edgar Markov"));
        assertEquals(validated2.summary().mainCardCount().intValue(), 99);
        assertEquals(validated2.summary().sideboardCardCount().intValue(), 0);
    }

    @Test
    public void recordedHashMatchesExactlyParsedDeckBytes() throws IOException {
        final byte[] raw = Files.readAllBytes(TestFixtures.DECK1);
        final List<String> expectedLines = FileUtil.readAllLines(
                new InputStreamReader(new ByteArrayInputStream(raw), StandardCharsets.UTF_8));
        final Map<String, List<String>> expectedSections = FileSection.parseSections(expectedLines);

        final DeckValidator.DeckInput input = DeckValidator.readStructure(TestFixtures.DECK1, "player1");

        assertEquals(input.sha256(), sha256(raw), "recorded hash must cover the exact file bytes");
        assertEquals(input.sections(), expectedSections,
                "parsed sections must come from the same bytes that were hashed");
        assertEquals(input.name(), DeckSerializer.fromSections(expectedSections).getName(),
                "recorded deck name must match the parsed bytes");
        assertEquals(input.mainCardCount(), 99);
    }

    @Test
    public void missingDeckFileIsRejectedWithoutBootstrap() {
        final Path missing = TestFixtures.repositoryRoot().resolve("does-not-exist.dck");
        final WorkerRequest request = TestFixtures.request("missing-deck", TestFixtures.DECK1, missing,
                TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED, 60_000L, "London");

        final WorkerResult result = TestFixtures.workerWithoutBootstrap().execute(request);

        assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
        assertEquals(result.exitCode(), 2);
        assertFalse(result.completed());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "deck-missing");
        assertTrue(result.error().message().startsWith("player2 deck is missing"),
                "unexpected message: " + result.error().message());
        assertNull(result.game());
        assertNull(result.bootstrap());
        assertNotNull(result.deck1().sha256());
        assertNull(result.deck2().sha256());
        assertEquals(result.resources().missingRequired(), List.of());
    }

    @Test
    public void emptyDeckFileIsMalformed() throws IOException {
        final Path empty = TestFixtures.writeDeck("empty.dck", List.of());
        try {
            final WorkerRequest request = TestFixtures.request("empty-deck", empty, TestFixtures.DECK2,
                    TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED, 60_000L, "London");
            final WorkerResult result = TestFixtures.workerWithoutBootstrap().execute(request);

            assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
            assertNotNull(result.error());
            assertEquals(result.error().category(), "deck-malformed");
            assertTrue(result.error().message().contains("empty"), result.error().message());
            assertNull(result.game());
        } finally {
            TestFixtures.deleteRecursively(empty.getParent());
        }
    }

    @Test
    public void structurallyMalformedDecksAreRejected() throws IOException {
        assertStructuralFailure("no-main.dck", List.of(
                "[metadata]",
                "Name=No Main",
                "[Commander]",
                "1 Estrid, the Masked"), "no non-empty [Main]");
        assertStructuralFailure("no-commander.dck", List.of(
                "[metadata]",
                "Name=No Commander",
                "[Main]",
                "1 Sol Ring"), "no non-empty [Commander]");
        assertStructuralFailure("no-metadata.dck", List.of(
                "[Commander]",
                "1 Estrid, the Masked",
                "[Main]",
                "1 Sol Ring"), "missing a [metadata]");
        assertStructuralFailure("no-name.dck", List.of(
                "[metadata]",
                "Set=C18",
                "[Commander]",
                "1 Estrid, the Masked",
                "[Main]",
                "1 Sol Ring"), "could not be parsed");
    }

    @Test
    public void unknownCardIsRejectedBeforeGameExecution() throws IOException {
        final Path deck = replaceFirstMainLine(TestFixtures.DECK1,
                "1 Totally Nonexistent Card|XXX|999");
        try {
            final WorkerResult result = runAgainstContext("unknown-card", deck, reaperRunner());

            assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
            assertEquals(result.exitCode(), 2);
            assertFalse(result.completed());
            assertEquals(result.error().category(), "deck-unknown-card");
            assertTrue(result.error().message().contains("Totally Nonexistent Card"),
                    result.error().message());
            assertNull(result.game());
            assertNotNull(result.bootstrap());
            assertNotNull(result.deck1().sha256());
        } finally {
            TestFixtures.deleteRecursively(deck.getParent());
        }
    }

    @Test
    public void wrongDeckSizeIsRejected() throws IOException {
        final Path deck = removeFirstMainLine(TestFixtures.DECK1);
        try {
            final WorkerResult result = runAgainstContext("wrong-size", deck, reaperRunner());

            assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
            assertEquals(result.exitCode(), 2);
            assertFalse(result.completed());
            assertEquals(result.error().category(), "deck-illegal");
            assertTrue(result.error().message().contains("99") || result.error().message().contains("Commander"),
                    "unexpected conformance message: " + result.error().message());
            assertNull(result.game());
        } finally {
            TestFixtures.deleteRecursively(deck.getParent());
        }
    }

    @Test
    public void bannedCardIsRejected() throws IOException {
        final Path deck = replaceFirstMainLine(TestFixtures.DECK1, "1 Hullbreacher|CMR|75");
        try {
            final WorkerResult result = runAgainstContext("banned-card", deck, reaperRunner());

            assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
            assertFalse(result.completed());
            assertTrue(result.error().category().equals("deck-illegal")
                            || result.error().category().equals("deck-format-violation"),
                    "unexpected category: " + result.error().category());
            assertTrue(result.error().message().contains("Hullbreacher"),
                    "unexpected conformance message: " + result.error().message());
            assertNull(result.game());
        } finally {
            TestFixtures.deleteRecursively(deck.getParent());
        }
    }

    @Test
    public void offColorCardIsRejected() throws IOException {
        final Path deck = replaceFirstMainLine(TestFixtures.DECK1, "1 Lightning Bolt");
        try {
            final WorkerResult result = runAgainstContext("off-color", deck, reaperRunner());

            assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
            assertFalse(result.completed());
            assertEquals(result.error().category(), "deck-illegal");
            assertTrue(result.error().message().contains("color identity"),
                    "unexpected conformance message: " + result.error().message());
            assertNull(result.game());
        } finally {
            TestFixtures.deleteRecursively(deck.getParent());
        }
    }

    @Test
    public void unknownAiProfileIsRejectedAfterBootstrap() {
        final WorkerRequest request = TestFixtures.request("unknown-profile", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, "NoSuchProfile", TestFixtures.SEED,
                60_000L, "London");
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext(reaperRunner());

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
        assertEquals(result.exitCode(), 2);
        assertFalse(result.completed());
        assertEquals(result.error().category(), "unknown-profile");
        assertTrue(result.error().message().contains("NoSuchProfile"), result.error().message());
        assertTrue(result.error().message().contains("Default"), result.error().message());
        assertNotNull(result.bootstrap());
        assertNull(result.game());
    }

    @Test
    public void workerRequestRejectsInvalidMulliganAndTimeout() {
        assertInvalidArgument(() -> new WorkerRequest("", TestFixtures.RESOURCES_ROOT, TestFixtures.DECK1,
                TestFixtures.DECK2, "Default", "Hard", 1L, 1000L, "London"), "invalid-argument");
        assertInvalidArgument(() -> new WorkerRequest("job", TestFixtures.RESOURCES_ROOT, TestFixtures.DECK1,
                TestFixtures.DECK2, "Default", "Hard", 1L, 0L, "London"), "invalid-argument");
        assertInvalidArgument(() -> new WorkerRequest("job", TestFixtures.RESOURCES_ROOT, TestFixtures.DECK1,
                TestFixtures.DECK2, "Default", "Hard", 1L, -5L, "London"), "invalid-argument");
        assertInvalidArgument(() -> new WorkerRequest("job", null, TestFixtures.DECK1,
                TestFixtures.DECK2, "Default", "Hard", 1L, 1000L, "London"), "invalid-argument");
        assertInvalidArgument(() -> new WorkerRequest("job", TestFixtures.RESOURCES_ROOT, TestFixtures.DECK1,
                TestFixtures.DECK2, "Default", "Hard", 1L, 1000L, "Bogus"), "invalid-mulligan");
    }

    private static void assertInvalidArgument(final Runnable action, final String category) {
        try {
            action.run();
            fail("expected InvalidInputException");
        } catch (final InvalidInputException e) {
            assertEquals(e.category(), category);
        }
    }

    private static void assertStructuralFailure(final String fileName, final List<String> lines,
                                                final String expectedMessagePart) throws IOException {
        final Path deck = TestFixtures.writeDeck(fileName, lines);
        try {
            final WorkerRequest request = TestFixtures.request("structural-" + fileName, deck,
                    TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2,
                    TestFixtures.SEED, 60_000L, "London");
            final WorkerResult result = TestFixtures.workerWithoutBootstrap().execute(request);

            assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
            assertNotNull(result.error());
            assertEquals(result.error().category(), "deck-malformed");
            assertTrue(result.error().message().contains(expectedMessagePart),
                    "expected '" + expectedMessagePart + "' in: " + result.error().message());
            assertNull(result.bootstrap());
            assertNull(result.game());
        } finally {
            TestFixtures.deleteRecursively(deck.getParent());
        }
    }

    private static WorkerResult runAgainstContext(final String jobId, final Path deck1,
                                                  final GameRunner runner) {
        final WorkerRequest request = TestFixtures.request(jobId, deck1, TestFixtures.DECK2,
                TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED, 60_000L, "London");
        return TestFixtures.workerWithSharedContext(runner).execute(request);
    }

    private static GameRunner reaperRunner() {
        return (context, input) -> {
            throw new AssertionError("game runner must not be called for rejected input");
        };
    }

    private static Path replaceFirstMainLine(final Path source, final String replacement) throws IOException {
        final List<String> lines = new ArrayList<>(Files.readAllLines(source, StandardCharsets.UTF_8));
        replaceFirstMainLine(lines, replacement);
        return TestFixtures.writeDeck("modified-" + source.getFileName(), lines);
    }

    private static Path removeFirstMainLine(final Path source) throws IOException {
        final List<String> lines = new ArrayList<>(Files.readAllLines(source, StandardCharsets.UTF_8));
        replaceFirstMainLine(lines, null);
        return TestFixtures.writeDeck("removed-" + source.getFileName(), lines);
    }

    private static void replaceFirstMainLine(final List<String> lines, final String replacement) {
        boolean inMain = false;
        for (int i = 0; i < lines.size(); i++) {
            final String trimmed = lines.get(i).trim();
            if (trimmed.equalsIgnoreCase("[Main]")) {
                inMain = true;
                continue;
            }
            if (inMain && trimmed.startsWith("[") && trimmed.endsWith("]")) {
                break;
            }
            if (inMain && !trimmed.isEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith(";")) {
                if (replacement == null) {
                    lines.remove(i);
                } else {
                    lines.set(i, replacement);
                }
                return;
            }
        }
        throw new IllegalStateException("Fixture deck has no Main card line");
    }

    private static String sha256(final byte[] raw) {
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
