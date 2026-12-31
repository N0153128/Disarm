package dev.n0153.app.core.exceptions;

/**
 * Thrown when no loaded plugin supports a file's type. Files that fail this way are skipped
 * when {@code --skip-unsupported} is on. Carries the detected type, which is also added to
 * the message.
 * @since 0.1
 */
public class UnsupportedFileTypeException extends DisarmException {

    private final String detectedType;

    /**
     * Creates an exception for the given type.
     * @param message what went wrong
     * @param type the detected MIME subtype, e.g. {@code "pdf"}
     * @since 0.1
     */
    public UnsupportedFileTypeException(String message, String type) {
        super(message);
        this.detectedType = type;
    }

    /**
     * Creates an exception for the given type, keeping the original cause.
     * @param message what went wrong
     * @param detectedType the detected MIME subtype, e.g. {@code "pdf"}
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public UnsupportedFileTypeException(String message, String detectedType, Throwable cause) {
        super(message, cause);
        this.detectedType = detectedType;
    }

    /**
     * Returns the detected type that isn't supported.
     * @return the detected MIME subtype
     * @since 0.1
     */
    public String getDetectedType() {
        return detectedType;
    }

    /**
     * Returns the message followed by the detected type, as {@code message[detectedType: type]}.
     * @return the message, including the detected type
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage() + "[detectedType: " + detectedType + "]";
    }
}

