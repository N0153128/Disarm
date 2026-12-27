package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when an audio file can't be processed, for example when re-encoding it or reading its
 * details fails. Carries the path to the file, which is also added to the message.
 * @since 0.1
 */
public class AudioProcessingException extends DisarmException{

    private final Path pathToAudio;

    /**
     * Creates an exception for the given audio file.
     * @param message what went wrong
     * @param osTargetPath path to the audio file being processed
     * @since 0.1
     */
    public AudioProcessingException(String message, Path osTargetPath) {
        super(message);
        this.pathToAudio = osTargetPath;
    }

    /**
     * Creates an exception for the given audio file, keeping the original cause.
     * @param message what went wrong
     * @param osTargetPath path to the audio file being processed
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public AudioProcessingException(String message, Path osTargetPath, Throwable cause) {
        super(message, cause);
        this.pathToAudio = osTargetPath;
    }

    /**
     * Returns the path to the audio file that couldn't be processed.
     * @return the path to the audio file
     * @since 0.1
     */
    public Path getPathToAudio() {
        return pathToAudio;
    }

    /**
     * Returns the message followed by the path to the audio file, as
     * {@code message[pathToAudio: path]}.
     * @return the message, including the file path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage()+"[pathToAudio: " + pathToAudio + "]";
    }
}
