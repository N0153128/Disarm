package dev.n0153.app.core.exceptions;

/**
 * Thrown when a file fails a validation check, or when a check can't be carried out, for example
 * because the file can't be read or a plugin's config is missing.
 * @since 0.1
 */
public class ValidationException extends DisarmException {

    /**
     * Creates an exception with a message.
     * @param message which check failed, or why it couldn't be carried out
     * @since 0.1
     */
    public ValidationException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a message, keeping the original cause.
     * @param message which check failed, or why it couldn't be carried out
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
