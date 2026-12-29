package goldforge.worker;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parses the single-request CLI arguments for the headless worker.
 */
final class RequestParser {
    record Parsed(WorkerRequest request, Path output, boolean verbose, boolean help) {
    }

    private static final String[] FOUR_PLAYER_OPTIONS = {"deck3", "profile3", "deck4", "profile4"};

    private static final String[] TWO_PLAYER_SEAT_OPTIONS = {
            "deck1", "deck2", "profile1", "profile2"
    };

    private static final String[] VALUE_OPTIONS = {
            "job-id", "resources", "deck1", "deck2", "profile1", "profile2",
            "deck3", "profile3", "deck4", "profile4",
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
            if (values.containsKey(key)) {
                throw new InvalidInputException("invalid-argument",
                        "duplicate option: --" + key);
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

        final WorkerRequest request;
        if (usesFourPlayerOptions(values)) {
            final Path deck3 = path(requiredFourPlayer(values, "deck3"), "deck3");
            final String profile3 = requiredFourPlayer(values, "profile3");
            final Path deck4 = path(requiredFourPlayer(values, "deck4"), "deck4");
            final String profile4 = requiredFourPlayer(values, "profile4");
            request = new WorkerRequest(jobId, resources, deck1, deck2, deck3, deck4,
                    profile1, profile2, profile3, profile4, seed, timeoutMs, mulligan);
        } else {
            request = new WorkerRequest(jobId, resources, deck1, deck2, profile1, profile2,
                    seed, timeoutMs, mulligan);
        }
        return new Parsed(request, output, verbose, false);
    }

    private static boolean usesFourPlayerOptions(final Map<String, String> values) {
        for (final String option : FOUR_PLAYER_OPTIONS) {
            if (values.containsKey(option)) {
                return true;
            }
        }
        return false;
    }

    static Integer inferPlayerCount(final String[] args) {
        if (args == null) {
            return null;
        }
        final Set<String> seen = new HashSet<>();
        for (int i = 0; i < args.length; i++) {
            final String arg = args[i];
            if (arg == null || !arg.startsWith("--")) {
                continue;
            }
            final String body = arg.substring(2);
            final int eq = body.indexOf('=');
            final String key = eq >= 0 ? body.substring(0, eq) : body;
            if (!isValueOption(key)) {
                continue;
            }
            seen.add(key);
            if (eq < 0 && i + 1 < args.length) {
                i++;
            }
        }
        for (final String option : FOUR_PLAYER_OPTIONS) {
            if (seen.contains(option)) {
                return 4;
            }
        }
        for (final String option : TWO_PLAYER_SEAT_OPTIONS) {
            if (!seen.contains(option)) {
                return null;
            }
        }
        return 2;
    }

    private static String requiredFourPlayer(final Map<String, String> values, final String key) {
        final String value = values.get(key);
        if (value == null || value.isBlank()) {
            final List<String> missing = new ArrayList<>();
            for (final String option : FOUR_PLAYER_OPTIONS) {
                final String candidate = values.get(option);
                if (candidate == null || candidate.isBlank()) {
                    missing.add("--" + option);
                }
            }
            throw new InvalidInputException("missing-argument",
                    "four-player configuration requires --deck3, --profile3, --deck4, and --profile4; missing "
                            + String.join(", ", missing));
        }
        return value;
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
                                        [--deck3 FILE --profile3 NAME --deck4 FILE --profile4 NAME]
                                        [--timeout-ms MILLIS] [--mulligan RULE] [--output FILE] [--verbose]

                Runs one two- or four-player AI-vs-AI Commander game headlessly and emits one JSON result.

                Required (two-player configuration):
                  --job-id ID        Caller-supplied job identifier echoed in the result.
                  --resources DIR    Forge resource root (for example forge-gui/res).
                  --deck1 FILE       Player 1 Commander deck (.dck).
                  --deck2 FILE       Player 2 Commander deck (.dck).
                  --profile1 NAME    Explicit AI profile file name without .ai (for example Default).
                  --profile2 NAME    Explicit AI profile file name without .ai.
                  --seed LONG        Explicit 64-bit seed for deck loading and game randomness.

                Four-player configuration (all four options required together):
                  --deck3 FILE       Player 3 Commander deck (.dck).
                  --profile3 NAME    Explicit AI profile file name without .ai.
                  --deck4 FILE       Player 4 Commander deck (.dck).
                  --profile4 NAME    Explicit AI profile file name without .ai.

                Optional:
                  --timeout-ms N     Whole-job timeout in milliseconds (default 300000).
                  --mulligan RULE    Original|Paris|Vancouver|London|Houston (default London).
                  --output FILE      Write the JSON result to FILE instead of stdout.
                  --verbose          Forward captured Forge engine output to stderr.
                  --help             Show this help text.

                Exactly two or four players are supported; partial third/fourth seats are rejected.

                Exit codes: 0 COMPLETED, 2 INVALID_INPUT, 3 INIT_FAILURE,
                            4 EXECUTION_FAILURE, 5 TIMEOUT, 6 CANCELLED.
                """;
    }
}
