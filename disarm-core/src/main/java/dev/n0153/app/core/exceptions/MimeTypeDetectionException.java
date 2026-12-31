package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when a file's MIME type can't be detected, either because the file can't be read or
 * because its format isn't recognized. Carries the path to the file, which is also added to
 * the message.
 * @since 0.1
 */
public class MimeTypeDetectionException extends DisarmException {

    private final Path pathToFile;

    /**
     * Creates an exception for the given file.
     * @param message what went wrong
     * @param path path to the file
     * @since 0.1
     */
    public MimeTypeDetectionException(String message, Path path) {
        super(message);
        this.pathToFile = path;
    }

    /**
     * Creates an exception for the given file, keeping the original cause.
     * @param message what went wrong
     * @param path path to the file
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public MimeTypeDetectionException(String message, Path path, Throwable cause) {
        super(message, cause);
        this.pathToFile = path;
    }

    /**
     * Returns the path to the file whose MIME type couldn't be detected. Despite the method's
     * name, this is not a MIME type.
     * @return the path to the file
     * @since 0.1
     */
    public Path getDetectedMime() {
        return pathToFile;
    }

    /**
     * Returns the message followed by the path to the file, as {@code message[pathToFile: path]}.
     * @return the message, including the file path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage() + "[pathToFile: " + pathToFile + "]";
    }
}
