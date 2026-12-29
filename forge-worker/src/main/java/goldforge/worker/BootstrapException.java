package goldforge.worker;

/**
 * Raised when the worker cannot initialize the Forge engine or its resources.
 */
public class BootstrapException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String category;

    public BootstrapException(final String category, final String message) {
        super(message);
        this.category = category;
    }

    public BootstrapException(final String category, final String message, final Throwable cause) {
        super(message, cause);
        this.category = category;
    }

    public String category() {
        return category;
    }
}
