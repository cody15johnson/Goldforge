package goldforge.worker;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Single-request command-line interface for the headless Commander worker.
 *
 * <p>Exactly one JSON result document is written to stdout (or to {@code --output}). Forge engine
 * diagnostics printed through {@code System.out}/{@code System.err} are captured and forwarded to
 * stderr only with {@code --verbose}, keeping stdout valid JSON.</p>
 *
 * <p>A CLI process handles one request and exits, which makes separate worker JVMs the intended
 * process-isolation boundary. The CLI does not enforce a JVM-wide single-job restriction or reset
 * Forge global state, so callers invoking {@link #run} in-process are responsible for their own
 * process isolation.</p>
 */
public final class GoldforgeWorkerCli {
    private GoldforgeWorkerCli() {
    }

    public static void main(final String[] args) {
        final int exitCode = run(args, System.out, System.err);
        System.exit(exitCode);
    }

    public static int run(final String[] args, final PrintStream out, final PrintStream err) {
        return run(args, out, err, new HeadlessWorker());
    }

    static int run(final String[] args, final PrintStream out, final PrintStream err,
                   final HeadlessWorker worker) {
        final RequestParser.Parsed parsed;
        try {
            parsed = RequestParser.parse(args);
        } catch (final InvalidInputException e) {
            final WorkerResult failure = WorkerResult.cliInputFailure(e.category(), e.getMessage(),
                    RequestParser.inferPlayerCount(args));
            out.println(failure.toJson());
            return failure.exitCode();
        }

        if (parsed.help()) {
            out.print(RequestParser.usage());
            return 0;
        }

        final WorkerRequest request = parsed.request();
        final PrintStream originalOut = System.out;
        final PrintStream originalErr = System.err;
        final ByteArrayOutputStream captured = new ByteArrayOutputStream();
        final PrintStream captureStream = new PrintStream(captured, true, StandardCharsets.UTF_8);

        WorkerResult result;
        System.setOut(captureStream);
        System.setErr(captureStream);
        try {
            try {
                result = worker.execute(request);
            } catch (final Throwable t) {
                final ManifestReport report = new ResourceManifest(request.resources()).validate();
                result = WorkerResult.failure(request, report,
                        WorkerResult.pathOnlyDecks(request),
                        WorkerStatus.EXECUTION_FAILURE, "worker-error",
                        "Unhandled worker error: " + t, t.getClass().getName(), null, 0L);
            }

            if (parsed.output() != null) {
                try {
                    writeOutput(parsed.output(), result.toJson());
                } catch (final IOException e) {
                    final WorkerResult outputFailure = WorkerResult.failure(request, result.resources(),
                            result.decks(), WorkerStatus.EXECUTION_FAILURE,
                            "output-write-failure",
                            "Could not write result file " + parsed.output() + ": " + e.getMessage(),
                            e.getClass().getName(), result.bootstrap(), result.durationMs());
                    out.println(outputFailure.toJson());
                    return outputFailure.exitCode();
                }
            } else {
                out.println(result.toJson());
            }

            if (parsed.verbose()) {
                captureStream.flush();
                final String engineOutput = captured.toString(StandardCharsets.UTF_8);
                if (!engineOutput.isEmpty()) {
                    err.print(engineOutput);
                    err.flush();
                }
            }
            return result.exitCode();
        } finally {
            captureStream.flush();
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }

    private static void writeOutput(final Path outputPath, final String json) throws IOException {
        final Path output = outputPath.toAbsolutePath().normalize();
        final Path parent = output.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(output, json + System.lineSeparator(), StandardCharsets.UTF_8);
    }
}
