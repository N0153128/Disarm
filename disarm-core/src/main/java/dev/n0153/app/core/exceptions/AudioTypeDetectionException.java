package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Signals that the type of audio file can't be determined. Carries the path to the file,
 * which is also added to the message. Not currently thrown anywhere.
 * @since 0.1
 */
public class AudioTypeDetectionException extends DisarmException {

    private final Path pathToFile;

    /**
     * Creates an exception for the given audio file.
     * @param message what went wrong
     * @param path path to the audio file
     * @since 0.1
     */
    public AudioTypeDetectionException(String message, Path path) {
        super(message);
        this.pathToFile = path;
    }

    /**
     * Creates an exception for the given audio file, keeping the original cause.
     * @param message what went wrong
     * @param path path to the audio file
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public AudioTypeDetectionException(String message, Path path, Throwable cause) {
        super(message, cause);
        this.pathToFile = path;
    }

    /**
     * Returns the path to the audio file whose type couldn't be determined.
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
