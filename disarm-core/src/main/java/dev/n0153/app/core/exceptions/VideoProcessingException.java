package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when a video file can't be processed, for example when re-encoding it or reading its
 * details fails. Carries the path to the file, which is also added to the message.
 * @since 0.1
 */
public class VideoProcessingException extends DisarmException{

    private final Path pathToVideo;

    /**
     * Creates an exception for the given video file.
     * @param message what went wrong
     * @param osTargetPath path to the video file being processed
     * @since 0.1
     */
    public VideoProcessingException(String message, Path osTargetPath) {
        super(message);
        this.pathToVideo = osTargetPath;
    }

    /**
     * Creates an exception for the given video file, keeping the original cause.
     * @param message what went wrong
     * @param osTargetPath path to the video file being processed
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public VideoProcessingException(String message, Path osTargetPath, Throwable cause) {
        super(message, cause);
        this.pathToVideo = osTargetPath;
    }

    /**
     * Returns the path to the video file that couldn't be processed.
     * @return the path to the video file
     * @since 0.1
     */
    public Path getPathToVideo() {
        return pathToVideo;
    }

    /**
     * Returns the message followed by the path to the video file, as
     * {@code message[pathToVideo: path]}.
     * @return the message, including the file path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage()+"[pathToVideo: " + pathToVideo + "]";
    }
}
