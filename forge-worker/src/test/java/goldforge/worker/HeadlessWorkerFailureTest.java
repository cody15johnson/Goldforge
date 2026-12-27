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
