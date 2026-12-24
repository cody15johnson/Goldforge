package forge.view;

import static org.testng.AssertJUnit.assertEquals;
import static org.testng.AssertJUnit.assertFalse;
import static org.testng.AssertJUnit.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.testng.annotations.Test;

/**
 * Process-level regressions for the headless simulation exit statuses.
 *
 * <p>The probes fork a JVM because {@code Main.main} ends in {@code System.exit(exitCode)}; an
 * in-process assertion could not observe the actual process status. Each probe gets throwaway
 * Forge profile directories so developer data is never touched.
 */
public class HeadlessSimulationExitCodeTest {
    /** Startup loads the card database, so this is a hang guard rather than a deadline. */
    private static final long PROBE_TIMEOUT_SECONDS = 150;

    private static final class ProbeResult {
        private final int exitCode;
        private final String output;

        private ProbeResult(final int exitCode, final String output) {
            this.exitCode = exitCode;
            this.output = output;
        }
    }

    @Test(timeOut = 180000)
    public void missingDeckReturnsInvalidInputExitCode() throws Exception {
        final File fakeHome = Files.createTempDirectory("sim-exit-missing").toFile();
        try {
            final ProbeResult result = runMain(fakeHome, "sim", "-f", "Commander", "-d",
                    "Missing Deck.dck", "-D", fakeHome.getAbsolutePath(), "-n", "1", "-q");
            assertEquals("missing deck probe failed, output was:\n" + result.output,
                    SimulateMatch.EXIT_INVALID_INPUT, result.exitCode);
            assertTrue("missing deck diagnostic was lost:\n" + result.output,
                    result.output.contains("No deck found in"));
            assertTrue("missing deck must explain that the match cannot start:\n" + result.output,
                    result.output.contains("Could not load deck - Missing Deck.dck, match cannot start"));
            assertFalse("a missing deck must not produce a game result:\n" + result.output,
                    result.output.contains("Game Result:"));
        } finally {
            deleteRecursively(fakeHome);
        }
    }

    @Test(timeOut = 180000)
    public void invalidDeckReturnsInvalidInputExitCode() throws Exception {
        final File fakeHome = Files.createTempDirectory("sim-exit-invalid").toFile();
        final File decks = new File(fakeHome, "decks");
        try {
            assertTrue("failed to create temporary deck directory", decks.mkdirs());
            Files.write(new File(decks, "Invalid Deck.dck").toPath(),
                    "this is not a valid deck file\n".getBytes(StandardCharsets.UTF_8));
            final ProbeResult result = runMain(fakeHome, "sim", "-f", "Commander", "-d",
                    "Invalid Deck.dck", "-D", decks.getAbsolutePath(), "-n", "1", "-q");
            assertEquals("invalid deck probe failed, output was:\n" + result.output,
                    SimulateMatch.EXIT_INVALID_INPUT, result.exitCode);
            assertTrue("invalid deck diagnostic was lost:\n" + result.output,
                    result.output.contains("Could not parse deck file"));
            assertTrue("invalid deck must explain that the match cannot start:\n" + result.output,
                    result.output.contains("Could not load deck - Invalid Deck.dck, match cannot start"));
            assertFalse("an invalid deck must not produce a game result:\n" + result.output,
                    result.output.contains("Game Result:"));
        } finally {
            deleteRecursively(fakeHome);
        }
    }

    @Test(timeOut = 120000)
    public void malformedOptionValuesReturnInvalidInputExitCode() throws Exception {
        assertInvalidInput("Missing value for -n",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-n");
        assertInvalidInput("Invalid integer for -n: abc",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-n", "abc");
        assertInvalidInput("Missing value for -m",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-m");
        assertInvalidInput("Invalid integer for -m: abc",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-m", "abc");
        assertInvalidInput("Missing value for -c",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-c");
        assertInvalidInput("Invalid integer for -c: abc",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-c", "abc");
        assertInvalidInput("Missing value for -s",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-s");
        assertInvalidInput("Invalid seed for -s: abc",
                "sim", "-f", "Commander", "-d", "Missing.dck", "Missing2.dck", "-s", "abc");
        assertInvalidInput("Missing value for -f",
                "sim", "-d", "Missing.dck", "Missing2.dck", "-f");
        assertInvalidInput("Invalid game type for -f: NotAGameType",
                "sim", "-f", "NotAGameType", "-d", "Missing.dck", "Missing2.dck");
    }

    @Test(timeOut = 240000)
    public void validTwoPlayerCommanderSimulationStillSucceeds() throws Exception {
        final File decks = findCommanderPreconDirectory();
        final File fakeHome = Files.createTempDirectory("sim-exit-valid").toFile();
        try {
            final ProbeResult result = runMain(fakeHome, "sim", "-f", "Commander",
                    "-d", "Abzan Armor [TDC] [2025].dck", "Adaptive Enchantment [C18] [2018].dck",
                    "-D", decks.getAbsolutePath(), "-n", "1", "-s", "1001", "-q", "-c", "120");
            assertEquals("valid simulation probe failed, output was:\n" + result.output,
                    0, result.exitCode);
            assertTrue("valid simulation did not report a game result:\n" + result.output,
                    result.output.contains("Game Result:"));
            assertFalse("valid simulation was reported as a failure:\n" + result.output,
                    result.output.contains("Simulation failed"));
            assertFalse("valid simulation was reported as a timeout draw:\n" + result.output,
                    result.output.contains("Timeout Draw"));
        } finally {
            deleteRecursively(fakeHome);
        }
    }

    private static void assertInvalidInput(final String expectedMessage, final String... args) throws Exception {
        final File fakeHome = Files.createTempDirectory("sim-exit-invalid-args").toFile();
        try {
            final ProbeResult result = runMain(fakeHome, args);
            assertEquals("malformed argument probe failed, output was:\n" + result.output,
                    SimulateMatch.EXIT_INVALID_INPUT, result.exitCode);
            assertTrue("controlled diagnostic was lost:\n" + result.output,
                    result.output.contains("Invalid arguments: " + expectedMessage));
            assertFalse("malformed input must not produce a game result:\n" + result.output,
                    result.output.contains("Game Result:"));
            assertFalse("malformed input must not leak a parser stack trace:\n" + result.output,
                    result.output.contains("NumberFormatException")
                            || result.output.contains("IndexOutOfBoundsException"));
        } finally {
            deleteRecursively(fakeHome);
        }
    }

    private static File findCommanderPreconDirectory() throws IOException {
        final File fromModule = new File("../forge-gui/res/quest/commanderprecons").getCanonicalFile();
        if (fromModule.isDirectory()) {
            return fromModule;
        }
        final File fromRoot = new File("forge-gui/res/quest/commanderprecons").getCanonicalFile();
        assertTrue("Commander precon fixtures were not found from " + fromModule + " or " + fromRoot,
                fromRoot.isDirectory());
        return fromRoot;
    }

    private static ProbeResult runMain(final File fakeHome, final String... args) throws Exception {
        final List<String> command = new ArrayList<>();
        command.add(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java");
        command.add("-Duser.home=" + fakeHome.getAbsolutePath());
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add(Main.class.getName());
        for (final String arg : args) {
            command.add(arg);
        }

        final File outputFile = File.createTempFile("sim-exit-probe", ".log");
        final File emptyStdin = File.createTempFile("sim-exit-probe-stdin", "");
        final ProcessBuilder pb = new ProcessBuilder(command);
        pb.environment().put("APPDATA", fakeHome.getAbsolutePath());
        pb.environment().put("LOCALAPPDATA", fakeHome.getAbsolutePath());
        pb.redirectErrorStream(true);
        pb.redirectOutput(outputFile);
        pb.redirectInput(emptyStdin);

        final Process process = pb.start();
        try {
            if (!process.waitFor(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("simulation probe timed out after " + PROBE_TIMEOUT_SECONDS
                        + "s, output so far:\n" + read(outputFile));
            }
            return new ProbeResult(process.exitValue(), read(outputFile));
        } finally {
            process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            outputFile.delete();
            emptyStdin.delete();
        }
    }

    private static String read(final File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    private static void deleteRecursively(final File file) {
        final File[] children = file.listFiles();
        if (children != null) {
            for (final File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
