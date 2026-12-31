package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when an input path fails the safety check: it is a symbolic link, doesn't exist, or
 * lies outside the allowed input folder while that restriction is on. Carries the path, which
 * is also added to the message.
 * @since 0.1
 */
public class UnsafePathException extends DisarmException {

    private final Path detectedPath;

    /**
     * Creates an exception for the given path.
     * @param message what went wrong
     * @param path the rejected path
     * @since 0.1
     */
    public UnsafePathException(String message, Path path) {
        super(message);
        this.detectedPath = path;
    }

    /**
     * Creates an exception for the given path, keeping the original cause.
     * @param message what went wrong
     * @param path the rejected path
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public UnsafePathException(String message, Path path, Throwable cause) {
        super(message, cause);
        this.detectedPath = path;
    }

    /**
     * Returns the path that was rejected.
     * @return the rejected path
     * @since 0.1
     */
    public Path getDetectedPath() {
        return detectedPath;
    }

    /**
     * Returns the message followed by the rejected path, as {@code message[detectedPath: path]}.
     * @return the message, including the rejected path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage()+"[detectedPath: " + detectedPath + "]";
    }

}
