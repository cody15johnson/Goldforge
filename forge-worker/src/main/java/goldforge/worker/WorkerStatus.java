package goldforge.worker;

/**
 * Outcome classification for one headless worker request.
 *
 * <p>TIMEOUT and CANCELLED are never reported as COMPLETED.</p>
 */
public enum WorkerStatus {
    COMPLETED(0),
    INVALID_INPUT(2),
    INIT_FAILURE(3),
    EXECUTION_FAILURE(4),
    TIMEOUT(5),
    CANCELLED(6);

    private final int exitCode;

    WorkerStatus(final int exitCode) {
        this.exitCode = exitCode;
    }

    public int exitCode() {
        return exitCode;
    }
}
