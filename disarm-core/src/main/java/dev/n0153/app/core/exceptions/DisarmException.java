package dev.n0153.app.core.exceptions;

/**
 * Base class for all exceptions defined by Disarm. Unchecked, so methods don't have to declare
 * it. {@link dev.n0153.app.core.MediaApp} catches this type to decide whether a failed file
 * can be skipped.
 * @since 0.1
 */
public class DisarmException extends RuntimeException {

    /**
     * Creates an exception with a message.
     * @param message what went wrong
     * @since 0.1
     */
    public DisarmException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a message, keeping the original cause.
     * @param message what went wrong
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public DisarmException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Creates an exception from its cause. The message is taken from the cause.
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public DisarmException(Throwable cause) {
        super(cause);
    }
}