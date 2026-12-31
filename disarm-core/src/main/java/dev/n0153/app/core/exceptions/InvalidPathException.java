package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when a path can't be used: the input file isn't readable, or a missing directory
 * can't be created. Carries the path, which is also added to the message.
 * <p>
 * Not to be confused with {@link java.nio.file.InvalidPathException}, which isn't a
 * {@link DisarmException}.
 * @since 0.1
 */
public class InvalidPathException extends DisarmException {

    private final Path path;

    /**
     * Creates an exception for the given path.
     * @param message what went wrong
     * @param path the path that can't be used
     * @since 0.1
     */
    public InvalidPathException(String message, Path path) {
        super(message);
        this.path = path;
    }

    /**
     * Creates an exception for the given path, keeping the original cause.
     * @param message what went wrong
     * @param path the path that can't be used
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public InvalidPathException(String message, Path path, Throwable cause) {
        super(message, cause);
        this.path = path;
    }

    /**
     * Returns the path that can't be used.
     * @return the path
     * @since 0.1
     */
    public Path getPath() {
        return path;
    }

    /**
     * Returns the message followed by the path, as {@code message[Path:path]}.
     * @return the message, including the path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage() + "[Path:" + path + "]";
    }
}
