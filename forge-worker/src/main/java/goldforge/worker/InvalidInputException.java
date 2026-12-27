package goldforge.worker;

/**
 * Raised for request, deck, or AI-profile input that cannot be executed.
 */
public class InvalidInputException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String category;

    public InvalidInputException(final String category, final String message) {
        super(message);
        this.category = category;
    }

    public InvalidInputException(final String category, final String message, final Throwable cause) {
        super(message, cause);
        this.category = category;
    }

    public String category() {
        return category;
    }
}
