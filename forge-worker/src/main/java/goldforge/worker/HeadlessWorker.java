package goldforge.worker;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import forge.util.MyRandom;

/**
 * Executes one headless Commander request in a single dedicated thread with one end-to-end
 * deadline.
 *
 * <p>A {@code HeadlessWorker} instance accepts exactly one execution. Sequential or concurrent
 * reuse of that same instance is rejected without disturbing the first job. The class does not
 * enforce a JVM-wide single-job restriction: multiple {@code HeadlessWorker} instances in one
 * JVM are not prevented from executing, and that execution model is not supported or validated.
 * Forge initializes process-global state during bootstrap, deck resolution, and gameplay that is
 * not reset between jobs, so callers embedding the worker must provide process isolation
 * themselves. Separate worker JVMs are the intended isolation boundary; the CLI handles one
 * request per process and exits.</p>
 *
 * <p>The timeout is cooperative: the caller stops waiting at the deadline and interrupts the
 * worker thread, but interruption cannot forcibly terminate a Forge operation that ignores it. A
 * parent process is responsible for hard termination of an unresponsive worker JVM.</p>
 */
public final class HeadlessWorker {
    private static final String GAME_THREAD_NAME = "goldforge-worker-game";

    @FunctionalInterface
    interface ResourceValidator {
        ManifestReport validate(WorkerRequest request);
    }

    @FunctionalInterface
    interface DeckReader {
        DeckValidator.DeckInput read(Path deckPath, String role);
    }

    private final BootstrapFunction bootstrapper;
    private final GameRunner runner;
    private final ResourceValidator resourceValidator;
    private final DeckReader deckReader;
    private final AtomicBoolean started = new AtomicBoolean(false);

    public HeadlessWorker() {
        this(HeadlessBootstrap::bootstrap, new ForgeGameRunner());
    }

    HeadlessWorker(final BootstrapFunction bootstrapper, final GameRunner runner) {
        this(bootstrapper, runner,
                request -> new ResourceManifest(request.resources()).validate(),
                DeckValidator::readStructure);
    }

    HeadlessWorker(final BootstrapFunction bootstrapper, final GameRunner runner,
                   final ResourceValidator resourceValidator, final DeckReader deckReader) {
        this.bootstrapper = bootstrapper;
        this.runner = runner;
        this.resourceValidator = resourceValidator;
        this.deckReader = deckReader;
    }

    public WorkerResult execute(final WorkerRequest request) {
        Objects.requireNonNull(request, "request");
        final long startNanos = System.nanoTime();
        if (!started.compareAndSet(false, true)) {
            return WorkerResult.failure(request, null,
                    DeckSummary.pathOnly(request.deck1()), DeckSummary.pathOnly(request.deck2()),
                    WorkerStatus.EXECUTION_FAILURE, "worker-reuse-rejected",
                    "HeadlessWorker instances handle exactly one job; start a new worker JVM for another request",
                    IllegalStateException.class.getName(), null, 0L);
        }

        final Deadline deadline = new Deadline(startNanos, request.timeoutMs());
        final Progress progress = new Progress(request);
        if (deadline.expired()) {
            return timeoutResult(request, deadline, progress);
        }

        final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
            final Thread thread = new Thread(r, GAME_THREAD_NAME);
            thread.setDaemon(true);
            return thread;
        });
        final Future<TaskSuccess> future = executor.submit(() -> runTask(request, deadline, progress));
        try {
            final long remainingNanos = deadline.remainingNanos();
            if (remainingNanos <= 0L) {
                future.cancel(true);
                return timeoutResult(request, deadline, progress);
            }
            final TaskSuccess success = future.get(remainingNanos, TimeUnit.NANOSECONDS);
            progress.record(success);
            final WorkerResult completed = WorkerResult.completed(request, progress.resources(),
                    success.deck1(), success.deck2(), success.bootstrap(), success.game(),
                    elapsedMillis(startNanos));
            if (deadline.expired()) {
                return timeoutResult(request, deadline, progress);
            }
            return completed;
        } catch (final TimeoutException e) {
            future.cancel(true);
            return timeoutResult(request, deadline, progress);
        } catch (final InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                    WorkerStatus.CANCELLED, "cancelled", "Worker was interrupted while waiting for the job",
                    InterruptedException.class.getName(), progress.bootstrap(), elapsedMillis(startNanos));
        } catch (final CancellationException e) {
            future.cancel(true);
            return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                    WorkerStatus.CANCELLED, "cancelled", "Job was cancelled",
                    CancellationException.class.getName(), progress.bootstrap(), elapsedMillis(startNanos));
        } catch (final ExecutionException e) {
            if (deadline.expired()) {
                return timeoutResult(request, deadline, progress);
            }
            final Throwable cause = e.getCause();
            if (cause instanceof TaskFailure failure) {
                return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                        failure.status(), failure.category(), failure.getMessage(),
                        failure.exceptionType(), progress.bootstrap(), elapsedMillis(startNanos));
            }
            if (cause instanceof InvalidInputException invalid) {
                return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                        WorkerStatus.INVALID_INPUT, invalid.category(), invalid.getMessage(),
                        exceptionType(invalid), progress.bootstrap(), elapsedMillis(startNanos));
            }
            if (cause instanceof BootstrapException bootstrap) {
                return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                        WorkerStatus.INIT_FAILURE, bootstrap.category(), bootstrap.getMessage(),
                        exceptionType(bootstrap), progress.bootstrap(), elapsedMillis(startNanos));
            }
            if (cause instanceof InterruptedException || cause instanceof CancellationException) {
                return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                        WorkerStatus.CANCELLED, "cancelled", "Job was cancelled during execution",
                        exceptionType(cause), progress.bootstrap(), elapsedMillis(startNanos));
            }
            return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                    WorkerStatus.EXECUTION_FAILURE, "execution-failure",
                    "Unexpected worker failure: " + describe(cause), exceptionType(cause),
                    progress.bootstrap(), elapsedMillis(startNanos));
        } finally {
            executor.shutdownNow();
        }
    }

    private TaskSuccess runTask(final WorkerRequest request, final Deadline deadline,
                                final Progress progress) {
        // Apply the caller-provided seed on this worker thread before any Forge bootstrap, deck,
        // or game work can draw from MyRandom.
        MyRandom.setRandom(new Random(request.seed()));

        checkDeadline(deadline, request);
        final ManifestReport manifestReport;
        try {
            manifestReport = resourceValidator.validate(request);
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled during resource manifest validation", t);
            }
            if (t instanceof BootstrapException bootstrap) {
                throw new TaskFailure(WorkerStatus.INIT_FAILURE, bootstrap.category(),
                        bootstrap.getMessage(), bootstrap);
            }
            if (t instanceof InvalidInputException invalid) {
                throw new TaskFailure(WorkerStatus.INVALID_INPUT, invalid.category(),
                        invalid.getMessage(), invalid);
            }
            throw new TaskFailure(WorkerStatus.INIT_FAILURE, "resource-validation-error",
                    "Resource manifest validation failed: " + describe(t), t);
        }
        progress.setResources(manifestReport);
        checkDeadline(deadline, request);

        final DeckValidator.DeckInput input1 = readDeck(request.deck1(), "player1", deadline, request);
        progress.setDeck1(DeckSummary.fromInput(input1));
        checkDeadline(deadline, request);
        final DeckValidator.DeckInput input2 = readDeck(request.deck2(), "player2", deadline, request);
        progress.setDeck2(DeckSummary.fromInput(input2));
        checkDeadline(deadline, request);

        checkDeadline(deadline, request);
        final BootstrapContext context;
        try {
            context = bootstrapper.bootstrap(request.resources(), request.mulliganRule());
            if (context == null) {
                throw new IllegalStateException("Bootstrap returned no context");
            }
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled during bootstrap", t);
            }
            final String category = t instanceof BootstrapException be ? be.category() : "bootstrap-error";
            final String message = t instanceof BootstrapException
                    ? t.getMessage()
                    : "Headless bootstrap failed: " + describe(t);
            throw new TaskFailure(WorkerStatus.INIT_FAILURE, category, message, t);
        }

        final BootstrapInfo bootstrapInfo = new BootstrapInfo(
                context.durationMs(), context.availableProfiles(), context.warnings());
        progress.setBootstrap(bootstrapInfo);
        checkDeadline(deadline, request);

        try {
            requireProfile(context, request.profile1(), "player1");
            requireProfile(context, request.profile2(), "player2");
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e);
        }
        checkDeadline(deadline, request);

        final DeckValidator.ValidatedDeck validated1;
        try {
            validated1 = DeckValidator.resolveAndValidate(context, input1, "player1");
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e);
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled while resolving player1 deck", t);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "deck-processing-error",
                    "Unexpected error while resolving player1 deck: " + describe(t), t);
        }
        progress.setDeck1(validated1.summary());
        checkDeadline(deadline, request);

        final DeckValidator.ValidatedDeck validated2;
        try {
            validated2 = DeckValidator.resolveAndValidate(context, input2, "player2");
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e);
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled while resolving player2 deck", t);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "deck-processing-error",
                    "Unexpected error while resolving player2 deck: " + describe(t), t);
        }
        progress.setDeck2(validated2.summary());
        checkDeadline(deadline, request);

        final GameRunReport game;
        try {
            game = runner.run(context, new GameRunInput(request, validated1.deck(), validated2.deck()));
            if (game == null) {
                throw new IllegalStateException("Game runner returned no result");
            }
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled during game execution", t);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "game-execution-error",
                    "Forge game execution failed: " + describe(t), t);
        }
        checkDeadline(deadline, request);

        return new TaskSuccess(bootstrapInfo, validated1.summary(), validated2.summary(), game);
    }

    private DeckValidator.DeckInput readDeck(final Path deckPath, final String role,
                                              final Deadline deadline, final WorkerRequest request) {
        checkDeadline(deadline, request);
        try {
            return deckReader.read(deckPath, role);
        } catch (final InvalidInputException e) {
            throw new TaskFailure(WorkerStatus.INVALID_INPUT, e.category(), e.getMessage(), e);
        } catch (final Throwable t) {
            if (isCancellation(t)) {
                throw cancelled("Job was cancelled while reading " + role + " deck", t);
            }
            throw new TaskFailure(WorkerStatus.EXECUTION_FAILURE, "deck-processing-error",
                    "Unexpected error while reading " + role + " deck: " + describe(t), t);
        }
    }

    private static void checkDeadline(final Deadline deadline, final WorkerRequest request) {
        if (deadline.expired()) {
            final String message = timeoutMessage(request);
            throw new TaskFailure(WorkerStatus.TIMEOUT, "timeout", message, new TimeoutException(message));
        }
    }

    private static WorkerResult timeoutResult(final WorkerRequest request, final Deadline deadline,
                                              final Progress progress) {
        return WorkerResult.failure(request, progress.resources(), progress.deck1(), progress.deck2(),
                WorkerStatus.TIMEOUT, "timeout", timeoutMessage(request),
                TimeoutException.class.getName(), progress.bootstrap(),
                elapsedMillis(deadline.startNanos()));
    }

    private static String timeoutMessage(final WorkerRequest request) {
        return "Job exceeded end-to-end timeout of " + request.timeoutMs() + " ms";
    }

    private static void requireProfile(final BootstrapContext context, final String profile,
                                       final String player) {
        if (!context.hasProfile(profile)) {
            throw new InvalidInputException("unknown-profile",
                    "Unknown AI profile '" + profile + "' for " + player + "; available profiles: "
                            + String.join(", ", context.availableProfiles()));
        }
    }

    private static TaskFailure cancelled(final String message, final Throwable cause) {
        return new TaskFailure(WorkerStatus.CANCELLED, "cancelled", message, cause);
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

    private static final class Deadline {
        private final long startNanos;
        private final long timeoutNanos;

        private Deadline(final long startNanos, final long timeoutMs) {
            this.startNanos = startNanos;
            this.timeoutNanos = TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        }

        private long remainingNanos() {
            return timeoutNanos - (System.nanoTime() - startNanos);
        }

        private boolean expired() {
            return remainingNanos() <= 0L;
        }

        private long startNanos() {
            return startNanos;
        }
    }

    private static final class Progress {
        private volatile ManifestReport resources;
        private volatile DeckSummary deck1;
        private volatile DeckSummary deck2;
        private volatile BootstrapInfo bootstrap;

        private Progress(final WorkerRequest request) {
            deck1 = DeckSummary.pathOnly(request.deck1());
            deck2 = DeckSummary.pathOnly(request.deck2());
        }

        private ManifestReport resources() {
            return resources;
        }

        private DeckSummary deck1() {
            return deck1;
        }

        private DeckSummary deck2() {
            return deck2;
        }

        private BootstrapInfo bootstrap() {
            return bootstrap;
        }

        private void setResources(final ManifestReport resources) {
            this.resources = resources;
        }

        private void setDeck1(final DeckSummary deck1) {
            this.deck1 = deck1;
        }

        private void setDeck2(final DeckSummary deck2) {
            this.deck2 = deck2;
        }

        private void setBootstrap(final BootstrapInfo bootstrap) {
            this.bootstrap = bootstrap;
        }

        private void record(final TaskSuccess success) {
            this.bootstrap = success.bootstrap();
            this.deck1 = success.deck1();
            this.deck2 = success.deck2();
        }
    }

    private record TaskSuccess(BootstrapInfo bootstrap, DeckSummary deck1, DeckSummary deck2,
                               GameRunReport game) {
    }

    private static final class TaskFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;

        private final WorkerStatus status;
        private final String category;

        private TaskFailure(final WorkerStatus status, final String category, final String message,
                            final Throwable cause) {
            super(message, cause);
            this.status = status;
            this.category = category;
        }

        WorkerStatus status() {
            return status;
        }

        String category() {
            return category;
        }

        String exceptionType() {
            return HeadlessWorker.exceptionType(getCause());
        }
    }
}
