package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when a text file can't be processed, for example when saving the result fails.
 * Carries the path to the file, which is also added to the message.
 * @since 0.1
 */
public class TextProcessingException extends DisarmException{

    private final Path pathToText;

    /**
     * Creates an exception for the given text file.
     * @param message what went wrong
     * @param osTargetPath path to the text file being processed
     * @since 0.1
     */
    public TextProcessingException(String message, Path osTargetPath) {
        super(message);
        this.pathToText = osTargetPath;
    }

    /**
     * Creates an exception for the given text file, keeping the original cause.
     * @param message what went wrong
     * @param osTargetPath path to the text file being processed
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public TextProcessingException(String message, Path osTargetPath, Throwable cause) {
        super(message, cause);
        this.pathToText = osTargetPath;
    }

    /**
     * Returns the path to the text file that couldn't be processed.
     * @return the path to the text file
     * @since 0.1
     */
    public Path getPathToText() {
        return pathToText;
    }

    /**
     * Returns the message followed by the path to the text file, as
     * {@code message[pathToText: path]}.
     * @return the message, including the file path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage() + "[pathToText: " + pathToText + "]";
    }
}