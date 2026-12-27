package goldforge.worker;

import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import forge.util.MyRandom;

/**
 * Executes one headless Commander request in a single dedicated thread with a bounded timeout.
 *
 * <p>Bootstrap, deck resolution, and game execution all run on the same worker thread so the
 * caller-provided seed is installed on that thread's {@link MyRandom} stream before any deck or
 * game randomness is consumed. No worker pool, retries, persistence, or scheduling is performed.</p>
 */
public final class HeadlessWorker {
    private static final String GAME_THREAD_NAME = "goldforge-worker-game";

    private final BootstrapFunction bootstrapper;
    private final GameRunner runner;

    public HeadlessWorker() {
        this(HeadlessBootstrap::bootstrap, new ForgeGameRunner());
    }

    HeadlessWorker(final BootstrapFunction bootstrapper, final GameRunner runner) {
        this.bootstrapper = bootstrapper;
        this.runner = runner;
    }

    public WorkerResult execute(final WorkerRequest request) {
        final long startNanos = System.nanoTime();
        final ManifestReport manifestReport = new ResourceManifest(request.resources()).validate();

        DeckSummary deck1 = DeckSummary.pathOnly(request.deck1());
        DeckSummary deck2 = DeckSummary.pathOnly(request.deck2());
        final DeckValidator.DeckInput input1;
        final DeckValidator.DeckInput input2;
        try {
            input1 = DeckValidator.readStructure(request.deck1(), "player1");
            deck1 = DeckSummary.fromInput(input1);
            input2 = DeckValidator.readStructure(request.deck2(), "player2");
            deck2 = DeckSummary.fromInput(input2);
        } catch (final InvalidInputException e) {
            return WorkerResult.failure(request, manifestReport, deck1, deck2,
                    WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), exceptionType(e),
                    null, elapsedMillis(startNanos));
        }

        final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
            final Thread thread = new Thread(r, GAME_THREAD_NAME);
            thread.setDaemon(true);
            return thread;
        });
        final Future<TaskSuccess> future = executor.submit(() -> runTask(request, input1, input2));
        try {
            final TaskSuccess success = future.get(request.timeoutMs(), TimeUnit.MILLISECONDS);
            return WorkerResult.completed(request, manifestReport, success.deck1(), success.deck2(),
                    success.bootstrap(), success.game(), elapsedMillis(startNanos));
        } catch (final TimeoutException e) {
            future.cancel(true);
            return WorkerResult.failure(request, manifestReport, deck1, deck2, WorkerStatus.TIMEOUT,
                    "timeout", "Job exceeded timeout of " + request.timeoutMs() + " ms",
                    TimeoutException.class.getName(), null, elapsedMillis(startNanos));
        } catch (final InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            return WorkerResult.failure(request, manifestReport, deck1, deck2, WorkerStatus.CANCELLED,
                    "cancelled", "Worker was interrupted while waiting for the job",
                    InterruptedException.class.getName(), null, elapsedMillis(startNanos));
        } catch (final CancellationException e) {
            future.cancel(true);
            return WorkerResult.failure(request, manifestReport, deck1, deck2, WorkerStatus.CANCELLED,
                    "cancelled", "Job was cancelled", CancellationException.class.getName(),
                    null, elapsedMillis(startNanos));
        } catch (final ExecutionException e) {
            final Throwable cause = e.getCause();
            if (cause instanceof TaskFailure failure) {
                return WorkerResult.failure(request, manifestReport,
                        failure.deck1() != null ? failure.deck1() : deck1,
                        failure.deck2() != null ? failure.deck2() : deck2,
                        failure.status(), failure.category(), failure.getMessage(),
                        failure.exceptionType(), failure.bootstrap(), elapsedMillis(startNanos));
            }
            if (cause instanceof InvalidInputException invalid) {
                return WorkerResult.failure(request, manifestReport, deck1, deck2,
                        WorkerStatus.INVALID_INPUT, invalid.category(), invalid.getMessage(),
                        exceptionType(invalid), null, elapsedMillis(startNanos));
            }
            if (cause instanceof BootstrapException bootstrap) {
                return WorkerResult.failure(request, manifestReport, deck1, deck2,
                        WorkerStatus.INIT_FAILURE, bootstrap.category(), bootstrap.getMessage(),
                        exceptionType(bootstrap), null, elapsedMillis(startNanos));
            }
            if (cause instanceof InterruptedException || cause instanceof CancellationException) {
                return WorkerResult.failure(request, manifestReport, deck1, deck2, WorkerStatus.CANCELLED,
                        "cancelled", "Job was cancelled during execution",
                        exceptionType(cause), null, elapsedMillis(startNanos));
            }
            return WorkerResult.failure(request, manifestReport, deck1, deck2,
                    WorkerStatus.EXECUTION_FAILURE, "execution-failure",
                    "Unexpected worker failure: " + describe(cause), exceptionType(cause),
                    null, elapsedMillis(startNanos));
        } finally {
            executor.shutdownNow();
        }
    }

    private TaskSuccess runTask(final WorkerRequest request, final DeckValidator.DeckInput input1,
                                final DeckValidator.DeckInput input2) {
        // Apply the caller-provided seed on this worker thread before bootstrap, deck loading,
        // or game execution can draw from MyRandom.
        MyRandom.setRandom(new Random(request.seed()));

        final BootstrapContext context;
        try {
            context = bootstrapper.bootstrap(request.resources(), request.mulliganRule());
            if (context == null) {
                throw new IllegalStateException("Bootstrap returned no context");
            }
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled during bootstrap", t, null);
            }
            final String category = t instanceof BootstrapException be ? be.category() : "bootstrap-error";
            final String message = t instanceof BootstrapException
                    ? t.getMessage()
                    : "Headless bootstrap failed: " + describe(t);
            throw new TaskFailure(WorkerStatus.INIT_FAILURE, category, message, t, null, null, null);
        }

        final BootstrapInfo bootstrapInfo = new BootstrapInfo(
                context.durationMs(), context.availableProfiles(), context.warnings());

        try {
            requireProfile(context, request.profile1(), "player1");
            requireProfile(context, request.profile2(), "player2");
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e,
                    bootstrapInfo, null, null);
        }

        final DeckValidator.ValidatedDeck validated1;
        final DeckValidator.ValidatedDeck validated2;
        try {
            validated1 = DeckValidator.resolveAndValidate(context, input1, "player1");
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e,
                    bootstrapInfo, DeckSummary.fromInput(input1), DeckSummary.fromInput(input2));
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled while resolving player1 deck", t, bootstrapInfo);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "deck-processing-error",
                    "Unexpected error while resolving player1 deck: " + describe(t), t,
                    bootstrapInfo, DeckSummary.fromInput(input1), DeckSummary.fromInput(input2));
        }
        try {
            validated2 = DeckValidator.resolveAndValidate(context, input2, "player2");
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e,
                    bootstrapInfo, validated1.summary(), DeckSummary.fromInput(input2));
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled while resolving player2 deck", t, bootstrapInfo);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "deck-processing-error",
                    "Unexpected error while resolving player2 deck: " + describe(t), t,
                    bootstrapInfo, validated1.summary(), DeckSummary.fromInput(input2));
        }

        try {
            final GameRunReport game = runner.run(context,
                    new GameRunInput(request, validated1.deck(), validated2.deck()));
            if (game == null) {
                throw new IllegalStateException("Game runner returned no result");
            }
            return new TaskSuccess(bootstrapInfo, validated1.summary(), validated2.summary(), game);
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled during game execution", t, bootstrapInfo);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "game-execution-error",
                    "Forge game execution failed: " + describe(t), t,
                    bootstrapInfo, validated1.summary(), validated2.summary());
        }
    }

    private static void requireProfile(final BootstrapContext context, final String profile,
                                       final String player) {
        if (!context.hasProfile(profile)) {
            throw new InvalidInputException("unknown-profile",
                    "Unknown AI profile '" + profile + "' for " + player + "; available profiles: "
                            + String.join(", ", context.availableProfiles()));
        }
    }

    private static TaskFailure cancelled(final String message, final Throwable cause,
                                         final BootstrapInfo bootstrap) {
        return new TaskFailure(WorkerStatus.CANCELLED, "cancelled", message, cause, bootstrap, null, null);
    }

    private static boolean isCancellation(final Throwable t) {
        if (Thread.currentThread().isInterrupted()) {
            return true;
        }
        Throwable current = t;
        while (current != null) {
            if (current instanceof InterruptedException || current instanceof CancellationException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static String exceptionType(final Throwable t) {
        return t == null ? null : t.getClass().getName();
    }

    private static String describe(final Throwable t) {
        if (t == null) {
            return "unknown error";
        }
        final String message = t.getMessage();
        return message == null || message.isBlank()
                ? t.getClass().getName()
                : t.getClass().getSimpleName() + ": " + message;
    }

    private static long elapsedMillis(final long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private record TaskSuccess(BootstrapInfo bootstrap, DeckSummary deck1, DeckSummary deck2,
                               GameRunReport game) {
    }

    private static final class TaskFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;

        private final WorkerStatus status;
        private final String category;
        private final BootstrapInfo bootstrap;
        private final DeckSummary deck1;
        private final DeckSummary deck2;

        private TaskFailure(final WorkerStatus status, final String category, final String message,
                            final Throwable cause, final BootstrapInfo bootstrap,
                            final DeckSummary deck1, final DeckSummary deck2) {
            super(message, cause);
            this.status = status;
            this.category = category;
            this.bootstrap = bootstrap;
            this.deck1 = deck1;
            this.deck2 = deck2;
        }

        WorkerStatus status() {
            return status;
        }

        String category() {
            return category;
        }

        BootstrapInfo bootstrap() {
            return bootstrap;
        }

        DeckSummary deck1() {
            return deck1;
        }

        DeckSummary deck2() {
            return deck2;
        }

        String exceptionType() {
            return HeadlessWorker.exceptionType(getCause());
        }
    }
}
