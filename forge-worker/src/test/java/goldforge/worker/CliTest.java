package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.testng.annotations.Test;

/**
 * CLI argument parsing and process-protocol tests.
 */
public class CliTest {
    private static final String USAGE_FRAGMENT = "Usage: goldforge-worker";

    @Test
    public void parsesNamedArgumentsIncludingEqualsSyntax() {
        final String[] args = {
                "--job-id", "job-1",
                "--resources", TestFixtures.RESOURCES_ROOT.toString(),
                "--deck1=" + TestFixtures.DECK1,
                "--profile1", "Default",
                "--deck2", TestFixtures.DECK2.toString(),
                "--profile2=Hard",
                "--seed", "1234567890123",
                "--timeout-ms=9876",
                "--mulligan", "Paris",
                "--output", "result.json",
                "--verbose"
        };
        final RequestParser.Parsed parsed = RequestParser.parse(args);

        assertFalse(parsed.help());
        assertTrue(parsed.verbose());
        assertNotNull(parsed.output());
        assertEquals(parsed.output().toString(), "result.json");
        final WorkerRequest request = parsed.request();
        assertEquals(request.jobId(), "job-1");
        assertEquals(request.seed(), 1234567890123L);
        assertEquals(request.timeoutMs(), 9876L);
        assertEquals(request.mulligan(), "Paris");
        assertEquals(request.profile1(), "Default");
        assertEquals(request.profile2(), "Hard");
        assertEquals(request.deck1(), TestFixtures.DECK1.toAbsolutePath().normalize());
        assertEquals(request.deck2(), TestFixtures.DECK2.toAbsolutePath().normalize());
    }

    @Test
    public void defaultsTimeoutAndMulligan() {
        final RequestParser.Parsed parsed = RequestParser.parse(baseArgs("defaults-job"));
        assertEquals(parsed.request().timeoutMs(), WorkerRequest.DEFAULT_TIMEOUT_MS);
        assertEquals(parsed.request().mulligan(), "London");
        assertNull(parsed.output());
        assertFalse(parsed.verbose());
    }

    @Test
    public void helpOptionIsRecognized() {
        final RequestParser.Parsed parsed = RequestParser.parse(new String[] {"--help"});
        assertTrue(parsed.help());
        assertNull(parsed.request());
        assertTrue(RequestParser.usage().contains(USAGE_FRAGMENT));

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();
        final int exit = GoldforgeWorkerCli.run(new String[] {"--help"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                TestFixtures.workerWithoutBootstrap());
        assertEquals(exit, 0);
        assertTrue(out.toString(StandardCharsets.UTF_8).contains(USAGE_FRAGMENT));
        assertEquals(err.size(), 0);
    }

    @Test
    public void rejectsMissingAndInvalidArgumentsAsStructuredJson() {
        assertCliParseFailure(new String[] {"--job-id", "only"}, "missing-argument");
        assertCliParseFailure(new String[] {"--job-id", "j", "--unknown", "x"}, "unknown-option");
        assertCliParseFailure(withArg(baseArgs("bad-seed"), "--seed", "not-a-number"), "invalid-argument");
        assertCliParseFailure(withArg(baseArgs("bad-timeout"), "--timeout-ms", "0"), "invalid-argument");
        assertCliParseFailure(withArg(baseArgs("bad-mulligan"), "--mulligan", "Bogus"), "invalid-mulligan");
        assertCliParseFailure(new String[] {"positional"}, "invalid-argument");
        assertCliParseFailure(new String[] {"--verbose=true"}, "invalid-argument");
    }

    @Test
    public void successWritesSingleJsonDocumentToStdout() {
        final WorkerRequest request = TestFixtures.validRequest("cli-success");
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext((context, input) ->
                new GameRunReport("WIN", 1, "Ai(1)-Adaptive Enchantment [C18] [2018]", false,
                        "AllOpponentsLost", 12, 7, 40,
                        List.of("player 1 wins"), 5L));
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();

        final int exit = GoldforgeWorkerCli.run(baseArgs("cli-success"),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8), worker);

        assertEquals(exit, 0);
        assertEquals(err.size(), 0, "non-verbose run must not leak engine diagnostics to stderr");
        final String stdout = out.toString(StandardCharsets.UTF_8).trim();
        assertTrue(stdout.startsWith("{") && stdout.endsWith("}"), stdout);
        assertEquals(stdout.lines().count(), 1L, "stdout must contain one single-line JSON document");
        assertTrue(stdout.contains("\"schema\":\"goldforge.worker.result.v1\""), stdout);
        assertTrue(stdout.contains("\"status\":\"COMPLETED\""), stdout);
        assertTrue(stdout.contains("\"job_id\":\"cli-success\""), stdout);
        assertTrue(stdout.contains("\"seed\":" + request.seed()), stdout);
        assertTrue(stdout.contains("\"completion_status\":\"COMPLETED\""), stdout);
        assertTrue(stdout.contains("\"starting_life\":40"), stdout);
        assertFalse(stdout.contains("Read cards"), "engine diagnostics must not pollute stdout");
    }

    @Test
    public void outputFileAndVerboseCaptureKeepStdoutClean() throws IOException {
        final Path outputDir = Files.createTempDirectory("goldforge-worker-cli-");
        final Path outputFile = outputDir.resolve("nested/result.json");
        try {
            final HeadlessWorker worker = TestFixtures.workerWithSharedContext((context, input) -> {
                System.out.println("FORGE_DIAGNOSTIC_OUT");
                System.err.println("FORGE_DIAGNOSTIC_ERR");
                return new GameRunReport("WIN", 2, "Ai(2)-Vampiric Bloodlust [C17] [2017]", false,
                        "AllOpponentsLost", 8, 3, 40, List.of("player 2 wins"), 2L);
            });
            final String[] args = withArg(baseArgs("cli-output"), "--output", outputFile.toString());
            final String[] verboseArgs = withArg(args, "--verbose", null);
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final ByteArrayOutputStream err = new ByteArrayOutputStream();

            final int exit = GoldforgeWorkerCli.run(verboseArgs,
                    new PrintStream(out, true, StandardCharsets.UTF_8),
                    new PrintStream(err, true, StandardCharsets.UTF_8), worker);

            assertEquals(exit, 0);
            assertEquals(out.size(), 0, "with --output, stdout should stay empty");
            final String stderr = err.toString(StandardCharsets.UTF_8);
            assertTrue(stderr.contains("FORGE_DIAGNOSTIC_OUT"), stderr);
            assertTrue(stderr.contains("FORGE_DIAGNOSTIC_ERR"), stderr);
            assertTrue(Files.isRegularFile(outputFile));
            final String fileJson = Files.readString(outputFile, StandardCharsets.UTF_8).trim();
            assertTrue(fileJson.contains("\"status\":\"COMPLETED\""), fileJson);
            assertTrue(fileJson.contains("\"job_id\":\"cli-output\""), fileJson);
            assertTrue(fileJson.contains("\"winner\":{\"player_index\":2"), fileJson);
            assertFalse(fileJson.contains("FORGE_DIAGNOSTIC"), fileJson);
        } finally {
            TestFixtures.deleteRecursively(outputDir);
        }
    }

    @Test
    public void missingDeckIsReportedThroughCliContract() {
        final Path missing = TestFixtures.repositoryRoot().resolve("no-such-deck.dck");
        final String[] args = {
                "--job-id", "cli-missing-deck",
                "--resources", TestFixtures.RESOURCES_ROOT.toString(),
                "--deck1", TestFixtures.DECK1.toString(),
                "--profile1", "Default",
                "--deck2", missing.toString(),
                "--profile2", "Hard",
                "--seed", "7"
        };
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();

        final int exit = GoldforgeWorkerCli.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                TestFixtures.workerWithoutBootstrap());

        assertEquals(exit, 2);
        assertEquals(err.size(), 0);
        final String stdout = out.toString(StandardCharsets.UTF_8).trim();
        assertTrue(stdout.contains("\"status\":\"INVALID_INPUT\""), stdout);
        assertTrue(stdout.contains("\"exit_code\":2"), stdout);
        assertTrue(stdout.contains("\"category\":\"deck-missing\""), stdout);
        assertTrue(stdout.contains("\"job_id\":\"cli-missing-deck\""), stdout);
        assertTrue(stdout.contains("\"seed\":7"), stdout);
        assertTrue(stdout.contains("\"game\":null"), stdout);
    }

    private static void assertCliParseFailure(final String[] args, final String expectedCategory) {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();
        final int exit = GoldforgeWorkerCli.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                TestFixtures.workerWithoutBootstrap());

        assertEquals(exit, WorkerStatus.INVALID_INPUT.exitCode());
        assertEquals(err.size(), 0);
        final String stdout = out.toString(StandardCharsets.UTF_8).trim();
        assertEquals(stdout.lines().count(), 1L, stdout);
        assertTrue(stdout.contains("\"status\":\"INVALID_INPUT\""), stdout);
        assertTrue(stdout.contains("\"completed\":false"), stdout);
        assertTrue(stdout.contains("\"category\":\"" + expectedCategory + "\""), stdout);
    }

    private static String[] baseArgs(final String jobId) {
        return new String[] {
                "--job-id", jobId,
                "--resources", TestFixtures.RESOURCES_ROOT.toString(),
                "--deck1", TestFixtures.DECK1.toString(),
                "--profile1", TestFixtures.PROFILE1,
                "--deck2", TestFixtures.DECK2.toString(),
                "--profile2", TestFixtures.PROFILE2,
                "--seed", Long.toString(TestFixtures.SEED)
        };
    }

    private static String[] withArg(final String[] base, final String option, final String value) {
        final int extra = value == null ? 1 : 2;
        final String[] combined = new String[base.length + extra];
        System.arraycopy(base, 0, combined, 0, base.length);
        combined[base.length] = option;
        if (value != null) {
            combined[base.length + 1] = value;
        }
        return combined;
    }

    @Test
    public void unknownOptionIsReportedAsJson() {
        try {
            RequestParser.parse(new String[] {"--bogus", "x"});
            fail("expected InvalidInputException");
        } catch (final InvalidInputException e) {
            assertEquals(e.category(), "unknown-option");
        }
    }

    @Test
    public void duplicateValueOptionsAreRejectedAtParserAndCliBoundaries() {
        assertDuplicateRejected(withArgs(baseArgs("duplicate-deck1"), "--deck1",
                TestFixtures.DECK1.toString()), "deck1", 2);
        assertDuplicateRejected(withArgs(baseArgs("duplicate-profile2"), "--profile2",
                "Hard"), "profile2", 2);
        assertDuplicateRejected(withArgs(baseArgs("duplicate-seed"), "--seed", "99"),
                "seed", 2);
        assertDuplicateRejected(withArgs(baseArgs("duplicate-mixed-seed"), "--seed=42"),
                "seed", 2);
        assertDuplicateRejected(withArgs(baseArgs("duplicate-timeout"),
                "--timeout-ms", "1000", "--timeout-ms", "2000"), "timeout-ms", 2);
        assertDuplicateRejected(withArgs(baseArgs("duplicate-mulligan"),
                "--mulligan", "London", "--mulligan", "Paris"), "mulligan", 2);
    }

    private static void assertDuplicateRejected(final String[] args, final String option,
                                                 final int expectedPlayerCount) {
        try {
            RequestParser.parse(args);
            fail("expected duplicate option --" + option + " to be rejected");
        } catch (final InvalidInputException e) {
            assertEquals(e.category(), "invalid-argument");
            assertTrue(e.getMessage().contains("duplicate option: --" + option), e.getMessage());
        }
        final String stdout = invalidCliOutput(args, "invalid-argument");
        assertTrue(stdout.contains("\"player_count\":" + expectedPlayerCount), stdout);
        assertTrue(stdout.contains("duplicate option: --" + option), stdout);
    }

    @Test
    public void invalidTwoPlayerInputReportsTwoPlayerMetadata() {
        final String stdout = invalidCliOutput(withArgs(baseArgs("bad-two-player-seed"),
                "--seed", "not-a-number"), "invalid-argument");

        assertTrue(stdout.contains("\"player_count\":2"), stdout);
        assertTrue(stdout.contains(
                "\"ai_profiles\":{\"player1\":null,\"player2\":null}"), stdout);
        assertTrue(stdout.contains("\"decks\":{\"deck1\":null,\"deck2\":null}"), stdout);
        assertFalse(stdout.contains("\"player3\""), stdout);
        assertFalse(stdout.contains("\"player4\""), stdout);
        assertFalse(stdout.contains("\"deck3\""), stdout);
        assertFalse(stdout.contains("\"deck4\""), stdout);
    }

    @Test
    public void ambiguousCliInputReportsUnknownPlayerCount() {
        final String stdout = invalidCliOutput(new String[] {"--job-id", "only"},
                "missing-argument");
        assertTrue(stdout.contains("\"player_count\":null"), stdout);
        assertFalse(stdout.contains("\"player3\""), stdout);
        assertFalse(stdout.contains("\"player4\""), stdout);
        assertFalse(stdout.contains("\"deck3\""), stdout);
        assertFalse(stdout.contains("\"deck4\""), stdout);

        final String incompleteSeats = invalidCliOutput(new String[] {
                "--deck1", TestFixtures.DECK1.toString(),
                "--profile1", "Default"
        }, "missing-argument");
        assertTrue(incompleteSeats.contains("\"player_count\":null"), incompleteSeats);
    }

    private static String invalidCliOutput(final String[] args, final String expectedCategory) {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();
        final int exit = GoldforgeWorkerCli.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                TestFixtures.workerWithoutBootstrap());

        assertEquals(exit, WorkerStatus.INVALID_INPUT.exitCode());
        assertEquals(err.size(), 0);
        final String stdout = out.toString(StandardCharsets.UTF_8).trim();
        assertEquals(stdout.lines().count(), 1L, stdout);
        assertTrue(stdout.contains("\"status\":\"INVALID_INPUT\""), stdout);
        assertTrue(stdout.contains("\"category\":\"" + expectedCategory + "\""), stdout);
        assertTrue(stdout.contains("\"game\":null"), stdout);
        return stdout;
    }

    private static String[] withArgs(final String[] base, final String... extra) {
        final String[] combined = new String[base.length + extra.length];
        System.arraycopy(base, 0, combined, 0, base.length);
        System.arraycopy(extra, 0, combined, base.length, extra.length);
        return combined;
    }
}
