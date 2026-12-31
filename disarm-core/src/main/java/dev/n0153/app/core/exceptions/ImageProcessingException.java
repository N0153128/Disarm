package dev.n0153.app.core.exceptions;

import java.nio.file.Path;

/**
 * Thrown when an image or a watermark logo can't be processed. Can carry the path to the
 * image, which is also added to the message.
 * @since 0.1
 */
public class ImageProcessingException extends DisarmException{

    private final Path imagePath;

    /**
     * Creates an exception for the given image.
     * @param message what went wrong
     * @param osImagePath path to the image being processed
     * @since 0.1
     */
    public ImageProcessingException(String message, Path osImagePath) {
        super(message);
        this.imagePath = osImagePath;
    }

    /**
     * Creates an exception for the given image, keeping the original cause.
     * @param message what went wrong
     * @param osImagePath path to the image being processed
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public ImageProcessingException(String message, Path osImagePath, Throwable cause) {
        super(message, cause);
        this.imagePath = osImagePath;
    }

    /**
     * Creates an exception without an image path, keeping the original cause.
     * @param message what went wrong
     * @param cause the exception that caused the failure
     * @since 0.1
     */
    public ImageProcessingException(String message, Throwable cause) {
        super(message, cause);
        this.imagePath = null;
    }

    /**
     * Creates an exception without an image path.
     * @param message what went wrong
     * @since 0.1
     */
    public ImageProcessingException(String message) {
        super(message);
        this.imagePath = null;
    }

    /**
     * Returns the path to the image that couldn't be processed.
     * @return the path to the image, or {@code null} if none was given
     * @since 0.1
     */
    public Path getImagePath() {
        return imagePath;
    }

    /**
     * Returns the message followed by the path to the image, as {@code message[Image:path]}.
     * If no path was given, it is shown as {@code null}.
     * @return the message, including the image path
     * @since 0.1
     */
    @Override
    public String getMessage() {
        return super.getMessage() + "[Image:" + imagePath + "]";
    }
}
