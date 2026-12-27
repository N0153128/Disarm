package dev.n0153.app.plugins.ImagePlugin;

import dev.n0153.app.core.MediaValidator;
import dev.n0153.app.core.Utils;
import dev.n0153.app.core.exceptions.ValidationException;

import java.nio.file.Path;

/**
 * Image-specific validation for the Image plugin. It runs after
 * {@link dev.n0153.app.core.GlobalValidator} and before {@link ImageProcessor}. Each input
 * image is checked against the file size ceiling for its format in {@link ImageConfig}.
 * Logos used for watermarking are checked separately, against their own size limit.
 * <p>
 * Before {@link #validate(Path)} or {@link #validateLogo(Path)} is called, a config and context
 * must be bound with {@link #createMeta(ImageConfig, ImageContext)}.
 * {@link ImagePlugin#getValidator} does this.
 * @since 0.2
 */
public class ImageValidator implements MediaValidator {
    private ImageConfig config;
    private ImageContext context;

    /**
     * Binds the config and context this validator checks against. Replaces any previously bound pair.
     * @param config the Image plugin's config, supplying file size ceilings
     * @param context the per-file image context
     * @since 0.2
     */
    public void createMeta(ImageConfig config, ImageContext context) {
        this.config = config;
        this.context = context;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Checks the bound meta first, then the per-format file size. Image dimensions are not
     * validated here, since {@link ImageProcessor} scales images to the configured size.
     * @param osTargetPath path to the input file
     * @return {@code true} if all checks pass; a failed check throws rather than returning {@code false}
     * @throws ValidationException if no config/context is bound, or the file exceeds its format's ceiling
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the file's format cannot be detected
     * @throws IllegalArgumentException if the detected format is not a supported image format
     * @since 0.2
     */
    @Override
    public boolean validate(Path osTargetPath) {
        if (!checkMeta()) {
            throw new ValidationException("Plugin meta data is empty");
        }
        if (!validateFileSize(osTargetPath)) {
            throw new ValidationException("Image Validator: Image file size validation failed");
        }
        return true;
    }

    /**
     * {@inheritDoc}
     * The file's format is detected from its signature, and its size is checked against that
     * format's ceiling: {@link ImageConfig#getPngSizeLimit()}, {@link ImageConfig#getJpgSizeLimit()}
     * or {@link ImageConfig#getWebpSizeLimit()}.
     * @param osTargetPath path to the input file
     * @return {@code true} if the file size is within its format's ceiling
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the file's format cannot be detected
     * @throws IllegalArgumentException if the detected format is not a supported image format
     * @since 0.2
     */
    @Override
    public boolean validateFileSize(Path osTargetPath) {
        String mime = Utils.getMimeType(osTargetPath);
        int size = (int) Utils.getSize(osTargetPath);
        if (size > config.maxFileSizeInBytes(mime)) {
            return false;
        }
        if (mime.equals("webp") && size > config.getWebpSizeLimit()) {
            return false;
        } else if (mime.equals("jpeg") && size > config.getJpgSizeLimit()) {
            return false;
        } else if (mime.equals("png") && size > config.getPngSizeLimit()) {
            return false;
        }
        return true;
    }

    /**
     * Checks whether a config and a context have been bound.
     * @return {@code true} if both have been bound via {@link #createMeta(ImageConfig, ImageContext)}
     * @since 0.2
     */
    public boolean checkMeta() {
        return this.config != null && this.context != null;
    }

    /**
     * Validates a logo file before it is used as a watermark. Only the bound meta and the logo's
     * file size are checked; the logo's format is not.
     * @param osTargetPath path to the logo file
     * @return {@code true} if all checks pass; a failed check throws rather than returning {@code false}
     * @throws ValidationException if no config/context is bound, or the logo exceeds its size limit
     * @since 0.2
     */
    public boolean validateLogo(Path osTargetPath) {
        if (!checkMeta()) {
            throw new ValidationException("Plugin meta data is empty");
        }
        if (!checkLogoSizeLimit(osTargetPath)) {
            throw new ValidationException("Logo file size exceeds logo file size limit");
        }
        return true;
    }


    /**
     * Checks that the logo's file size doesn't exceed {@link ImageConfig#getLogoSizeLimit()}.
     * This limit is separate from the per-format image ceilings.
     * @param osTargetPath path to the logo file
     * @return {@code true} if the file size is within the limit. A missing file has a size of
     *         {@code 0}, so it also passes.
     * @since 0.2
     */
    public boolean checkLogoSizeLimit(Path osTargetPath) {
        long size = Utils.getSize(osTargetPath);
        return size <= config.getLogoSizeLimit();
    }
}
