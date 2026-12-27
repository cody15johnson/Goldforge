package goldforge.worker;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Parses the single-request CLI arguments for the headless worker.
 */
final class RequestParser {
    record Parsed(WorkerRequest request, Path output, boolean verbose, boolean help) {
    }

    private static final String[] VALUE_OPTIONS = {
            "job-id", "resources", "deck1", "deck2", "profile1", "profile2",
            "seed", "timeout-ms", "mulligan", "output"
    };

    private RequestParser() {
    }

    static Parsed parse(final String[] args) {
        final Map<String, String> values = new HashMap<>();
        boolean verbose = false;
        boolean help = false;

        for (int i = 0; i < args.length; i++) {
            final String arg = args[i];
            if (arg == null) {
                throw new InvalidInputException("invalid-argument", "argument must not be null");
            }
            if (arg.equals("--help") || arg.equals("-h")) {
                help = true;
                continue;
            }
            if (!arg.startsWith("--")) {
                throw new InvalidInputException("invalid-argument", "unexpected argument: " + arg);
            }
            final String body = arg.substring(2);
            final int eq = body.indexOf('=');
            final String key;
            String value = null;
            if (eq >= 0) {
                key = body.substring(0, eq);
                value = body.substring(eq + 1);
            } else {
                key = body;
            }
            if (key.equals("verbose")) {
                if (value != null) {
                    throw new InvalidInputException("invalid-argument",
                            "--verbose is a flag and does not take a value");
                }
                verbose = true;
                continue;
            }
            if (!isValueOption(key)) {
                throw new InvalidInputException("unknown-option", "unknown option: --" + key);
            }
            if (value == null) {
                if (i + 1 >= args.length) {
                    throw new InvalidInputException("missing-argument",
                            "missing value for option --" + key);
                }
                value = args[++i];
            }
            values.put(key, value);
        }

        if (help) {
            return new Parsed(null, null, false, true);
        }

        final String jobId = required(values, "job-id");
        final Path resources = path(required(values, "resources"), "resources");
        final Path deck1 = path(required(values, "deck1"), "deck1");
        final Path deck2 = path(required(values, "deck2"), "deck2");
        final String profile1 = required(values, "profile1");
        final String profile2 = required(values, "profile2");
        final long seed = parseLong(required(values, "seed"), "seed");
        final long timeoutMs = values.containsKey("timeout-ms")
                ? parseLong(values.get("timeout-ms"), "timeout-ms")
                : WorkerRequest.DEFAULT_TIMEOUT_MS;
        final String mulligan = values.get("mulligan");
        final Path output = values.containsKey("output") ? path(values.get("output"), "output") : null;

        final WorkerRequest request = new WorkerRequest(jobId, resources, deck1, deck2, profile1, profile2,
                seed, timeoutMs, mulligan);
        return new Parsed(request, output, verbose, false);
    }

    private static boolean isValueOption(final String key) {
        for (final String option : VALUE_OPTIONS) {
            if (option.equals(key)) {
                return true;
            }
        }
        return false;
    }

    private static String required(final Map<String, String> values, final String key) {
        final String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new InvalidInputException("missing-argument", "missing required option --" + key);
        }
        return value;
    }

    private static Path path(final String value, final String option) {
        try {
            return Paths.get(value);
        } catch (final InvalidPathException e) {
            throw new InvalidInputException("invalid-argument",
                    "invalid path for --" + option + ": " + value, e);
        }
    }

    private static long parseLong(final String value, final String option) {
        try {
            return Long.parseLong(value.trim());
        } catch (final NumberFormatException e) {
            throw new InvalidInputException("invalid-argument",
                    "--" + option + " must be a 64-bit integer (got '" + value + "')", e);
        }
    }

    static String usage() {
        return """
                Usage: goldforge-worker --job-id ID --resources DIR --deck1 FILE --profile1 NAME
                                        --deck2 FILE --profile2 NAME --seed LONG
                                        [--timeout-ms MILLIS] [--mulligan RULE] [--output FILE] [--verbose]

                Runs one two-player AI-vs-AI Commander game headlessly and emits one JSON result.

                Required:
                  --job-id ID        Caller-supplied job identifier echoed in the result.
                  --resources DIR    Forge resource root (for example forge-gui/res).
                  --deck1 FILE       Player 1 Commander deck (.dck).
                  --deck2 FILE       Player 2 Commander deck (.dck).
                  --profile1 NAME    Explicit AI profile file name without .ai (for example Default).
                  --profile2 NAME    Explicit AI profile file name without .ai.
                  --seed LONG        Explicit 64-bit seed for deck loading and game randomness.

                Optional:
                  --timeout-ms N     Whole-job timeout in milliseconds (default 300000).
                  --mulligan RULE    Original|Paris|Vancouver|London|Houston (default London).
                  --output FILE      Write the JSON result to FILE instead of stdout.
                  --verbose          Forward captured Forge engine output to stderr.
                  --help             Show this help text.

                Exit codes: 0 COMPLETED, 2 INVALID_INPUT, 3 INIT_FAILURE,
                            4 EXECUTION_FAILURE, 5 TIMEOUT, 6 CANCELLED.
                """;
    }
}
