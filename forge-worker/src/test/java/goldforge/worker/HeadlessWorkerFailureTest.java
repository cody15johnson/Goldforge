package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.testng.annotations.Test;

/**
 * Failure classification tests for timeout, cancellation, and execution failure.
 */
public class HeadlessWorkerFailureTest {
    @Test
    public void gameTimeoutIsClassifiedAsTimeoutAndNeverCompleted() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final GameRunner blockingRunner = (context, input) -> {
            entered.countDown();
            try {
                new CountDownLatch(1).await();
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CancellationException("interrupted after timeout");
            }
            throw new AssertionError("unreachable");
        };
        final WorkerRequest request = TestFixtures.request("timeout-job", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                1_500L, "London");
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext(blockingRunner);

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.TIMEOUT);
        assertEquals(result.exitCode(), 5);
        assertFalse(result.completed());
        assertEquals(result.terminationReason(), "timeout");
        assertNotNull(result.error());
        assertEquals(result.error().category(), "timeout");
        assertTrue(result.error().message().contains("1500"), result.error().message());
        assertEquals(result.jobId(), "timeout-job");
        assertEquals(result.seed(), TestFixtures.SEED);
        assertEquals(result.gameType(), "Commander");
        assertNull(result.game());
        assertNotNull(result.deck1().sha256());
        assertNotNull(result.deck2().sha256());
        assertEquals(entered.getCount(), 0L, "game runner should have been started before timeout");
        final String json = result.toJson();
        assertTrue(json.contains("\"status\":\"TIMEOUT\""), json);
        assertTrue(json.contains("\"completed\":false"), json);
        assertTrue(json.contains("\"exit_code\":5"), json);
        assertTrue(json.contains("\"termination_reason\":\"timeout\""), json);
        assertTrue(json.contains("\"game\":null"), json);
    }

    @Test
    public void timeoutDuringBootstrapIsClassifiedAsTimeout() {
        final HeadlessWorker worker = new HeadlessWorker(
                (resources, mulligan) -> {
                    try {
                        Thread.sleep(5_000L);
                    } catch (final InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new CancellationException("bootstrap interrupted");
                    }
                    return null;
                },
                (context, input) -> {
                    throw new AssertionError("game must not run after bootstrap timeout");
                });
        final WorkerRequest request = TestFixtures.request("bootstrap-timeout-job", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                200L, "London");

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.TIMEOUT);
        assertEquals(result.exitCode(), 5);
        assertFalse(result.completed());
        assertNull(result.game());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "timeout");
    }

    @Test
    public void manifestValidationTimeCountsTowardEndToEndTimeout() throws Exception {
        final CountDownLatch validationEntered = new CountDownLatch(1);
        final CountDownLatch validationReturned = new CountDownLatch(1);
        final AtomicBoolean deckReadCalled = new AtomicBoolean(false);
        final AtomicBoolean bootstrapCalled = new AtomicBoolean(false);
        final AtomicBoolean gameCalled = new AtomicBoolean(false);
        final HeadlessWorker worker = new HeadlessWorker(
                (resources, mulligan) -> {
                    bootstrapCalled.set(true);
                    throw new AssertionError("bootstrap must not start after preparation timeout");
                },
                (context, input) -> {
                    gameCalled.set(true);
                    throw new AssertionError("game must not start after preparation timeout");
                },
                request -> {
                    validationEntered.countDown();
                    try {
                        Thread.sleep(5_000L);
                    } catch (final InterruptedException e) {
                        // Deliberately ignore cooperative cancellation to verify the deadline
                        // still prevents later stages from starting after the timeout.
                    }
                    validationReturned.countDown();
                    return new ResourceManifest(request.resources()).validate();
                },
                (path, role) -> {
                    deckReadCalled.set(true);
                    throw new AssertionError("deck reading must not start after preparation timeout");
                });
        final WorkerRequest request = TestFixtures.request("manifest-prep-timeout", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                200L, "London");

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.TIMEOUT);
        assertEquals(result.exitCode(), 5);
        assertFalse(result.completed());
        assertNull(result.game());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "timeout");
        assertTrue(result.error().message().contains("200"), result.error().message());
        assertEquals(validationEntered.getCount(), 0L);
        assertTrue(validationReturned.await(2, TimeUnit.SECONDS),
                "synthetic manifest validation did not finish");
        Thread.sleep(150L);
        assertFalse(deckReadCalled.get(), "deck reading must not proceed after deadline expiry");
        assertFalse(bootstrapCalled.get(), "bootstrap must not proceed after deadline expiry");
        assertFalse(gameCalled.get(), "game execution must not proceed after deadline expiry");
        assertNull(result.deck1().sha256(), "deck was never read");
    }

    @Test
    public void deckPreparationTimeCountsTowardEndToEndTimeout() throws Exception {
        final CountDownLatch deckEntered = new CountDownLatch(1);
        final CountDownLatch deckReturned = new CountDownLatch(1);
        final AtomicBoolean bootstrapCalled = new AtomicBoolean(false);
        final AtomicBoolean gameCalled = new AtomicBoolean(false);
        final HeadlessWorker worker = new HeadlessWorker(
                (resources, mulligan) -> {
                    bootstrapCalled.set(true);
                    throw new AssertionError("bootstrap must not start after preparation timeout");
                },
                (context, input) -> {
                    gameCalled.set(true);
                    throw new AssertionError("game must not start after preparation timeout");
                },
                request -> new ResourceManifest(request.resources()).validate(),
                (path, role) -> {
                    deckEntered.countDown();
                    try {
                        Thread.sleep(5_000L);
                    } catch (final InterruptedException e) {
                        // Deliberately ignore cooperative cancellation to verify the deadline
                        // is checked after the preparation stage returns.
                    }
                    deckReturned.countDown();
                    return DeckValidator.readStructure(path, role);
                });
        final WorkerRequest request = TestFixtures.request("deck-prep-timeout", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                200L, "London");

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.TIMEOUT);
        assertEquals(result.exitCode(), 5);
        assertFalse(result.completed());
        assertNull(result.game());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "timeout");
        assertTrue(result.error().message().contains("200"), result.error().message());
        assertEquals(result.deck1().path(), request.deck1().toString());
        assertEquals(deckEntered.getCount(), 0L);
        assertTrue(deckReturned.await(2, TimeUnit.SECONDS), "synthetic deck preparation did not finish");
        Thread.sleep(150L);
        assertFalse(bootstrapCalled.get(), "bootstrap must not proceed after deadline expiry");
        assertFalse(gameCalled.get(), "game execution must not proceed after deadline expiry");
    }

    @Test
    public void secondExecutionOnSameWorkerIsRejected() {
        final AtomicInteger invocations = new AtomicInteger();
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext((context, input) -> {
            invocations.incrementAndGet();
            return new GameRunReport("WIN", 1, "Ai(1)-test", false, "AllOpponentsLost", 4, 2, 40,
                    List.of("player 1 wins"), 1L);
        });

        final WorkerResult first = worker.execute(TestFixtures.validRequest("first-job"));
        final WorkerResult second = worker.execute(TestFixtures.validRequest("second-job"));

        assertTrue(first.completed(), first.toJson());
        assertEquals(first.jobId(), "first-job");
        assertEquals(second.status(), WorkerStatus.EXECUTION_FAILURE);
        assertEquals(second.exitCode(), 4);
        assertFalse(second.completed());
        assertEquals(second.jobId(), "second-job");
        assertEquals(second.terminationReason(), "execution_failure");
        assertNotNull(second.error());
        assertEquals(second.error().category(), "worker-reuse-rejected");
        assertTrue(second.error().message().contains("one job"), second.error().message());
        assertEquals(second.error().exception(), IllegalStateException.class.getName());
        assertNull(second.resources());
        assertNull(second.bootstrap());
        assertNull(second.game());
        assertEquals(second.durationMs(), 0L);
        assertEquals(invocations.get(), 1, "second invocation must not run the game runner");
    }

    @Test
    public void concurrentSecondInvocationIsRejectedWithoutDisruptingFirst() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger invocations = new AtomicInteger();
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext((context, input) -> {
            invocations.incrementAndGet();
            entered.countDown();
            try {
                if (!release.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("test release timed out");
                }
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CancellationException("test runner interrupted");
            }
            return new GameRunReport("WIN", 1, "Ai(1)-test", false, "AllOpponentsLost", 4, 2, 40,
                    List.of("player 1 wins"), 1L);
        });
        final AtomicReference<WorkerResult> firstRef = new AtomicReference<>();
        final AtomicReference<Throwable> firstError = new AtomicReference<>();
        final Thread firstThread = new Thread(() -> {
            try {
                firstRef.set(worker.execute(TestFixtures.validRequest("concurrent-first")));
            } catch (final Throwable t) {
                firstError.set(t);
            }
        }, "goldforge-concurrent-first-test");

        firstThread.start();
        final WorkerResult second;
        final boolean firstAliveAfterSecond;
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS), "first job did not reach the game runner");
            assertTrue(firstThread.isAlive(), "first job should still be blocked in the runner");
            second = worker.execute(TestFixtures.validRequest("concurrent-second"));
            firstAliveAfterSecond = firstThread.isAlive();
        } finally {
            release.countDown();
            firstThread.join(5_000L);
        }

        assertFalse(firstThread.isAlive(), "first job did not finish after release");
        assertNull(firstError.get(), "unexpected first-job exception: " + firstError.get());
        assertTrue(firstAliveAfterSecond, "rejected concurrent invocation must not finish the first job");
        assertEquals(second.status(), WorkerStatus.EXECUTION_FAILURE);
        assertEquals(second.exitCode(), 4);
        assertFalse(second.completed());
        assertEquals(second.error().category(), "worker-reuse-rejected");
        assertNull(second.game());
        assertEquals(second.durationMs(), 0L);
        final WorkerResult first = firstRef.get();
        assertNotNull(first);
        assertTrue(first.completed(), first.toJson());
        assertEquals(first.jobId(), "concurrent-first");
        assertEquals(first.game().winnerIndex(), 1);
        assertEquals(invocations.get(), 1, "only the first invocation may execute the runner");
    }

    @Test
    public void cancellationIsClassifiedAsCancelledAndNeverCompleted() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch runnerExited = new CountDownLatch(1);
        final GameRunner blockingRunner = (context, input) -> {
            entered.countDown();
            try {
                new CountDownLatch(1).await();
            } catch (final InterruptedException e) {
                runnerExited.countDown();
                Thread.currentThread().interrupt();
                throw new CancellationException("cancelled");
            }
            throw new AssertionError("unreachable");
        };
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext(blockingRunner);
        final WorkerRequest request = TestFixtures.request("cancel-job", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                60_000L, "London");
        final AtomicReference<WorkerResult> resultRef = new AtomicReference<>();
        final AtomicReference<Throwable> errorRef = new AtomicReference<>();
        final Thread caller = new Thread(() -> {
            try {
                resultRef.set(worker.execute(request));
            } catch (final Throwable t) {
                errorRef.set(t);
            }
        }, "goldforge-cancel-test-caller");
        caller.start();
        assertTrue(entered.await(5, TimeUnit.SECONDS), "runner did not start");
        caller.interrupt();
        caller.join(5_000L);

        assertFalse(caller.isAlive(), "worker execute did not return after interruption");
        assertNull(errorRef.get(), "unexpected exception: " + errorRef.get());
        final WorkerResult result = resultRef.get();
        assertNotNull(result);
        assertEquals(result.status(), WorkerStatus.CANCELLED);
        assertEquals(result.exitCode(), 6);
        assertFalse(result.completed());
        assertEquals(result.terminationReason(), "cancelled");
        assertNotNull(result.error());
        assertEquals(result.error().category(), "cancelled");
        assertNull(result.game());
        assertTrue(runnerExited.await(5, TimeUnit.SECONDS),
                "cancellation interrupt should reach the running game thread");
    }

    @Test
    public void gameExecutionExceptionIsClassifiedAsExecutionFailure() {
        final GameRunner failingRunner = (context, input) -> {
            throw new IllegalStateException("synthetic game failure");
        };
        final WorkerRequest request = TestFixtures.request("execution-failure-job", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                60_000L, "London");
        final WorkerResult result = TestFixtures.workerWithSharedContext(failingRunner).execute(request);

        assertEquals(result.status(), WorkerStatus.EXECUTION_FAILURE);
        assertEquals(result.exitCode(), 4);
        assertFalse(result.completed());
        assertEquals(result.terminationReason(), "execution_failure");
        assertNotNull(result.error());
        assertEquals(result.error().category(), "game-execution-error");
        assertEquals(result.error().exception(), IllegalStateException.class.getName());
        assertTrue(result.error().message().contains("synthetic game failure"),
                result.error().message());
        assertNull(result.game());
        assertNotNull(result.bootstrap());
        assertNotNull(result.deck1().sha256());
        assertNotNull(result.deck2().sha256());
        assertEquals(result.deck1().commanders(), List.of("Estrid, the Masked"));
        final String json = result.toJson();
        assertTrue(json.contains("\"status\":\"EXECUTION_FAILURE\""), json);
        assertTrue(json.contains("\"exit_code\":4"), json);
        assertTrue(json.contains("\"game\":null"), json);
    }

    @Test
    public void nullGameReportIsExecutionFailure() {
        final GameRunner nullRunner = (context, input) -> null;
        final WorkerRequest request = TestFixtures.request("null-report-job", TestFixtures.DECK1,
                TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2, TestFixtures.SEED,
                60_000L, "London");
        final WorkerResult result = TestFixtures.workerWithSharedContext(nullRunner).execute(request);

        assertEquals(result.status(), WorkerStatus.EXECUTION_FAILURE);
        assertEquals(result.exitCode(), 4);
        assertFalse(result.completed());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "game-execution-error");
        assertTrue(result.error().message().contains("no result"), result.error().message());
        assertNull(result.game());
    }
}
