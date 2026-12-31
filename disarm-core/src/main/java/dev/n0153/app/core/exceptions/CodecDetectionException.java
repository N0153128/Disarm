package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when the codec or the duration of an audio or video file can't be read. Carries the
 * path to the file, which is also added to the message.
 * @since 0.1
 */
public class CodecDetectionException extends DisarmException {

    private final Path pathToFile;

    /**
     * Creates an exception for the given media file.
     * @param message what went wrong
     * @param path path to the media file
     * @since 0.1
     */
    public CodecDetectionException(String message, Path path) {
        super(message);
        this.pathToFile = path;
    }

    /**
     * Creates an exception for the given media file, keeping the original cause.
     * @param message what went wrong
     * @param path path to the media file
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public CodecDetectionException(String message, Path path, Throwable cause) {
        super(message, cause);
        this.pathToFile = path;
    }

    /**
     * Returns the path to the media file that couldn't be read.
     * @return the path to the file
     * @since 0.1
     */
    public Path getPathToFile() {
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
