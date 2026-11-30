package dev.n0153.app.plugins.ImagePlugin;

import dev.n0153.app.core.MediaConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Configuration for the Image plugin. Every setting is stored in an internal
 * key/value map. Typed getters fall back to a hardcoded default when nothing has
 * been stored, and typed setters validate input before storing it.
 * <p>
 * The config has two groups of settings:
 * <ul>
 *   <li><b>Image settings</b>: file size ceiling per format (5 MB each), used by
 *       {@link ImageValidator}; maximum dimensions (512×512), which larger images are
 *       scaled down to fit; optional fixed-value scaling ({@code WidthxHeight}), which
 *       overrides those limits; output format ({@code "default"} keeps the input's format);
 *       and a no-save mode for benchmarking.</li>
 *   <li><b>Watermark settings</b>, used by {@link ImageProcessor} when a logo path is set:
 *       logo file size limit (5 MB), logo dimensions (50×50), transparency (0.5),
 *       corner position ({@code "random"} by default), and whether to keep a disarmed
 *       copy of the logo.</li>
 * </ul>
 * Supported formats: PNG, JPEG and WebP.
 * @since 0.2
 */
public class ImageConfig implements MediaConfig {
    private static final Logger logger = LogManager.getLogger(ImageConfig.class);

    private final int logoSizeLimit = 5_000_000; //5MB
    private final boolean keepLogo = false;
    private final boolean dontSaveImage = false;
    private final int imgMaxWidth = 512;
    private final int imgMaxHeight = 512;
    private final int logoMaxWidth = 50;
    private final int logoMaxHeight = 50;
    private final double transparency = 0.5;
    private final String fixedValueScaling = "";
    private final String imageDefaultOutputTo = "default";
    private final Path pathToLogo = null;
    private final String logoPosition = "random";
    private final int pngSizeLimit = 5_000_000; //5MB;
    private final int jpgSizeLimit = 5_000_000; //5MB;
    private final int webpSizeLimit = 5_000_000; //5MB;
    private final boolean imageDummyDebugTriggered = false;

    private final String KEY_LOGO_SIZE_LIMIT = "logoSizeLimit";
    private final String KEY_KEEP_LOGO = "keepLogo";
    private final String KEY_DONT_SAVE_IMAGE = "dontSaveImage";
    private final String KEY_IMG_MAX_WIDTH = "imgMaxWidth";
    private final String KEY_IMG_MAX_HEIGHT = "imgMaxHeight";
    private final String KEY_LOGO_MAX_WIDTH = "logoMaxWidth";
    private final String KEY_LOGO_MAX_HEIGHT = "logoMaxHeight";
    private final String KEY_TRANSPARENCY = "transparency";
    private final String KEY_FIXED_VALUE_SCALING = "fixedValueScaling";
    private final String KEY_IMAGE_DEFAULT_OUTPUT_TO = "imageDefaultOutputTo";
    private final String KEY_PATH_TO_LOGO = "pathToLogo";
    private final String KEY_LOGO_POSITION = "logoPosition";
    private final String KEY_PNG_SIZE_LIMIT = "pngSizeLimit";
    private final String KEY_JPG_SIZE_LIMIT = "jpgSizeLimit";
    private final String KEY_WEBP_SIZE_LIMIT = "webpSizeLimit";
    private final String KEY_IMAGE_DUMMY_DEBUG_TRIGGERED = "imageDummyDebugTriggered";

    private final Map<String, Object> configStorage = new HashMap<>() {{
        put(KEY_LOGO_SIZE_LIMIT, logoSizeLimit);
        put(KEY_KEEP_LOGO, keepLogo);
        put(KEY_DONT_SAVE_IMAGE, dontSaveImage);
        put(KEY_IMG_MAX_WIDTH, imgMaxWidth);
        put(KEY_IMG_MAX_HEIGHT, imgMaxHeight);
        put(KEY_LOGO_MAX_WIDTH, logoMaxWidth);
        put(KEY_LOGO_MAX_HEIGHT, logoMaxHeight);
        put(KEY_TRANSPARENCY, transparency);
        put(KEY_FIXED_VALUE_SCALING, fixedValueScaling);
        put(KEY_IMAGE_DEFAULT_OUTPUT_TO, imageDefaultOutputTo);
        put(KEY_PATH_TO_LOGO, pathToLogo);
        put(KEY_LOGO_POSITION, logoPosition);
        put(KEY_PNG_SIZE_LIMIT, pngSizeLimit);
        put(KEY_JPG_SIZE_LIMIT, jpgSizeLimit);
        put(KEY_WEBP_SIZE_LIMIT, webpSizeLimit);
        put(KEY_IMAGE_DUMMY_DEBUG_TRIGGERED, imageDummyDebugTriggered);
    }};

    /**
     * {@inheritDoc}
     * Only the predefined config keys are accepted; this method skips the typed setters' validation.
     * @throws IllegalArgumentException if the key is not a predefined config key
     * @since 0.2
     */
    @Override
    public void put(String key, Object value) {
        if (!configStorage.containsKey(key)) {
            throw new IllegalArgumentException("Specified key doesn't exist");
        }
        configStorage.replace(key, value);
    }

    /**
     * {@inheritDoc}
     * @return the stored value cast to {@code type}, or {@code null} if the key is unset or unknown
     * @throws ClassCastException if the stored value is not an instance of {@code type}
     * @since 0.2
     */
    @Override
    public <$ValueType> $ValueType get(String key, Class<$ValueType> type) {
        return type.cast(configStorage.get(key));
    }

    /**
     * {@inheritDoc}
     * After this call, the typed getters return their hardcoded defaults and
     * {@link #put(String, Object)} rejects every key.
     * @since 0.2
     */
    @Override
    public void release() {
        configStorage.clear();
    }

    /**
     * Returns the name of the plugin this config belongs to.
     * @return the plugin name, {@code "Image"}
     * @since 0.2
     */
    @Override
    public String getName() {
        return "Image";
    }

    /**
     * Builds a readable snapshot of every stored config key and its current value,
     * for debugging and logging.
     * @return the snapshot, under an {@code IMAGE PLUGIN CONFIG} header
     * @since 0.2
     */
    @Override
    public String toDebugString() {
        StringBuilder output = new StringBuilder("\n\n=== IMAGE PLUGIN CONFIG === \n");
        for (Map.Entry<String, Object> entry : configStorage.entrySet()) {
            output.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        output.append("\n=== END OF SNAPSHOT ===\n");
        return output.toString();
    }

    /**
     * Returns the version of the plugin this config belongs to.
     * @return the plugin version, currently {@code 1}
     * @since 0.2
     */
    @Override
    public double getVersion() {
        return 1;
    }

    /**
     * Returns the image formats this plugin can process. The same set is used to
     * validate the output format passed to {@link #setImageOutputTo(String)}.
     * @return the supported format names: {@code "png"}, {@code "jpeg"}, {@code "jpg"} and {@code "webp"}
     * @since 0.2
     */
    @Override
    public Set<String> supports() {
        return Set.of("png", "jpeg", "jpg", "webp");
    }


    /**
     * Returns the file size ceiling for an image format, used to reject oversized input.
     * {@code "jpeg"} and {@code "jpg"} share the JPEG ceiling.
     * @param mime a supported format name or MIME subtype
     * @return the maximum allowed file size for that format, in bytes
     * @throws IllegalArgumentException if {@code mime} is not a supported image type
     * @since 0.2
     */
    @Override
    public int maxFileSizeInBytes(String mime) {
        return switch (mime) {
            case "png" -> getPngSizeLimit();
            case "jpeg", "jpg" -> getJpgSizeLimit();
            case "webp" -> getWebpSizeLimit();
            default -> throw new IllegalArgumentException("Unsupported mime: " + mime);
        };
    }

    //getters

    /**
     * Returns whether the debug dummy option was passed. Used only to check that
     * plugin CLI options reach the config.
     * @return {@code true} if the debug dummy flag is set; defaults to {@code false}
     * @since 0.2
     */
    public boolean getImageDummyDebugTriggered() {
        return Objects.requireNonNullElse(
                get(KEY_IMAGE_DUMMY_DEBUG_TRIGGERED, Boolean.class),
                imageDummyDebugTriggered
        );
    }

    /**
     * Returns the maximum file size allowed for PNG input.
     * @return the PNG file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getPngSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_PNG_SIZE_LIMIT, Integer.class),
                pngSizeLimit
        );
    }

    /**
     * Returns the maximum file size allowed for JPEG input.
     * @return the JPEG file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getJpgSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_JPG_SIZE_LIMIT, Integer.class),
                jpgSizeLimit
        );
    }

    /**
     * Returns the maximum file size allowed for WebP input.
     * @return the WebP file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getWebpSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_WEBP_SIZE_LIMIT, Integer.class),
                webpSizeLimit
        );
    }

    /**
     * Returns the corner of the image the watermark logo is placed in.
     * @return {@code "top-left"}, {@code "top-right"}, {@code "bottom-left"} or
     *         {@code "bottom-right"}, or {@code "random"} to pick a corner at random for
     *         each image; defaults to {@code "random"}
     * @since 0.2
     */
    public String getLogoPosition() {
        return Objects.requireNonNullElse(
                get(KEY_LOGO_POSITION, String.class),
                logoPosition
        );
    }

    /**
     * Returns the path to the logo used to watermark processed images.
     * @return the logo path, or {@code null} if no watermark should be applied
     * @since 0.2
     */
    public Path getPathToLogo() {
        return get(KEY_PATH_TO_LOGO, Path.class);
    }

    /**
     * Returns the maximum file size allowed for the logo. This limit is separate
     * from the per-format image ceilings.
     * @return the logo file size limit in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getLogoSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_LOGO_SIZE_LIMIT, Integer.class),
                logoSizeLimit);
    }

    /**
     * Returns the format processed images are saved in.
     * @return the output format name, or {@code "default"} to keep the input file's
     *         format; defaults to {@code "default"}
     * @since 0.2
     */
    public String getImageDefaultOutputTo() {
        return Objects.requireNonNullElse(
                get(KEY_IMAGE_DEFAULT_OUTPUT_TO, String.class),
                imageDefaultOutputTo);
    }

    /**
     * Returns the fixed size processed images are scaled to. When set, it overrides
     * scaling by the maximum image dimensions.
     * @return the size as {@code WidthxHeight} (e.g. {@code "1920x1080"}), or an empty
     *         string to scale by the maximum dimensions instead; defaults to {@code ""}
     * @since 0.2
     */
    public String getFixedValueScaling() {
        return Objects.requireNonNullElse(
                get(KEY_FIXED_VALUE_SCALING, String.class),
                fixedValueScaling);
    }

    /**
     * Returns whether a disarmed copy of the logo is saved after processing.
     * @return {@code true} if the logo is kept; defaults to {@code false}
     * @since 0.2
     */
    public boolean isKeepLogo() {
        return Objects.requireNonNullElse(
                get(KEY_KEEP_LOGO, Boolean.class),
                keepLogo);
    }

    /**
     * Returns whether no-save mode is on. In this mode the full processing cycle runs
     * but the result is not written to disk, for benchmarking.
     * @return {@code true} if output is not saved; defaults to {@code false}
     * @since 0.2
     */
    public boolean getDontSaveImage() {
        return Objects.requireNonNullElse(
                get(KEY_DONT_SAVE_IMAGE, Boolean.class),
                dontSaveImage);
    }

    /**
     * Returns the maximum width of a processed image. Wider images are scaled down to fit.
     * @return the maximum image width in pixels; defaults to 512
     * @since 0.2
     */
    public int getImgMaxWidth() {
        return Objects.requireNonNullElse(
                get(KEY_IMG_MAX_WIDTH, Integer.class),
                imgMaxWidth);
    }

    /**
     * Returns the maximum height of a processed image. Taller images are scaled down to fit.
     * @return the maximum image height in pixels; defaults to 512
     * @since 0.2
     */
    public int getImgMaxHeight() {
        return Objects.requireNonNullElse(
                get(KEY_IMG_MAX_HEIGHT, Integer.class),
                imgMaxHeight);
    }

    /**
     * Returns the width the logo is scaled to before it is applied to an image.
     * @return the logo width in pixels; defaults to 50
     * @since 0.2
     */
    public int getLogoMaxWidth() {
        return Objects.requireNonNullElse(
                get(KEY_LOGO_MAX_WIDTH, Integer.class),
                logoMaxWidth);
    }

    /**
     * Returns the height the logo is scaled to before it is applied to an image.
     * @return the logo height in pixels; defaults to 50
     * @since 0.2
     */
    public int getLogoMaxHeight() {
        return Objects.requireNonNullElse(
                get(KEY_LOGO_MAX_HEIGHT, Integer.class),
                logoMaxHeight);
    }

    /**
     * Returns the opacity the logo is applied with.
     * @return the logo opacity, from {@code 0.0} (invisible) to {@code 1.0} (opaque); defaults to 0.5
     * @since 0.2
     */
    public double getTransparency() {
        return Objects.requireNonNullElse(
                get(KEY_TRANSPARENCY, Double.class),
                transparency);
    }

    //setters

    /**
     * Sets the debug dummy flag. Used only to check that plugin CLI options reach the config.
     * @param newImageDummyDebugTriggered {@code true} to mark the debug option as passed
     * @since 0.2
     */
    public void setImageDummyDebugTriggered(boolean newImageDummyDebugTriggered) {
        put(KEY_IMAGE_DUMMY_DEBUG_TRIGGERED, newImageDummyDebugTriggered);
    }

    /**
     * Sets the maximum file size allowed for PNG input.
     * @param newPngSizeLimit the new PNG file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newPngSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setPngSizeLimit(int newPngSizeLimit) {
        if (newPngSizeLimit == 0) {
            throw new IllegalArgumentException("Png size limit cannot be zero");
        }
        if (newPngSizeLimit < 0) {
            throw new IllegalArgumentException("Png size limit cannot be less than zero");
        }
        put(KEY_PNG_SIZE_LIMIT, newPngSizeLimit);
    }

    /**
     * Sets the maximum file size allowed for JPEG input.
     * @param newJpgSizeLimit the new JPEG file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newJpgSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setJpgSizeLimit(int newJpgSizeLimit) {
        if (newJpgSizeLimit == 0) {
            throw new IllegalArgumentException("Jpg size limit cannot be zero");
        }
        if (newJpgSizeLimit < 0) {
            throw new IllegalArgumentException("Jpg size limit cannot be less than zero");
        }
        put(KEY_PNG_SIZE_LIMIT, newJpgSizeLimit);
    }

    /**
     * Sets the maximum file size allowed for WebP input.
     * @param newWebpSizeLimit the new WebP file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newWebpSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setWebpSizeLimit(int newWebpSizeLimit) {
        if (newWebpSizeLimit == 0) {
            throw new IllegalArgumentException("Webp size limit cannot be zero");
        }
        if (newWebpSizeLimit < 0) {
            throw new IllegalArgumentException("Webp size limit cannot be less than zero");
        }
        put(KEY_PNG_SIZE_LIMIT, newWebpSizeLimit);
    }

    /**
     * Sets the corner of the image the watermark logo is placed in.
     * @param newLogoPosition one of {@code "top-left"}, {@code "top-right"},
     *        {@code "bottom-left"} or {@code "bottom-right"}
     * @throws IllegalArgumentException if {@code newLogoPosition} is {@code null}, empty,
     *         or not one of the four corners
     * @since 0.2
     */
    public void setLogoPosition(String newLogoPosition) {
        if (newLogoPosition == null) {
            throw new IllegalArgumentException("Logo position cannot be null");
        }
        if (newLogoPosition.isEmpty()) {
            throw new IllegalArgumentException("Logo position cannot be empty");
        }
        Set<String> validPositions = Set.of("top-right", "top-left", "bottom-right", "bottom-left");
        if (!validPositions.contains(newLogoPosition.toLowerCase())) {
            throw new IllegalArgumentException("Invalid logo position was provided");
        }
        put(KEY_LOGO_POSITION, newLogoPosition);
    }

    /**
     * Sets the logo used to watermark processed images. The logo is validated and
     * disarmed like any other input before it is applied.
     * @param newPathToLogo the path to the logo image
     * @throws IllegalArgumentException if {@code newPathToLogo} is {@code null}
     * @since 0.2
     */
    public void setPathToLogo(Path newPathToLogo) {
        if (newPathToLogo == null) {
            throw new IllegalArgumentException("Path to logo cannot be null");
        }
        put(KEY_PATH_TO_LOGO, newPathToLogo);
    }

    /**
     * Sets the opacity the logo is applied with.
     * @param newTransparency the new opacity, from {@code 0.0} (invisible) to {@code 1.0} (opaque)
     * @throws IllegalArgumentException if {@code newTransparency} is outside {@code 0.0}–{@code 1.0}
     * @since 0.2
     */
    public void setTransparency(double newTransparency) {
        if (newTransparency < 0.0) {
            throw new IllegalArgumentException("Transparency cannot be less than zero");
        }
        if (newTransparency > 1.0) {
            throw new IllegalArgumentException("Transparency cannot be greater than one");
        }
        put(KEY_TRANSPARENCY, newTransparency);
    }

    /**
     * Sets the format processed images are saved in.
     * @param newImageOutputTo the new output format, one of the formats in {@link #supports()}
     * @throws IllegalArgumentException if {@code newImageOutputTo} is {@code null}, empty,
     *         or not a supported format
     * @since 0.2
     */
    public void setImageOutputTo(String newImageOutputTo) {
        if (newImageOutputTo == null) {
            throw new IllegalArgumentException("Image output format cannot be null");
        }
        if (newImageOutputTo.isEmpty()) {
            throw new IllegalArgumentException("Image output format cannot be empty");
        }
        if (!supports().contains(newImageOutputTo)) {
            throw new IllegalArgumentException("Provided image output format is not supported");
        }
        put(KEY_IMAGE_DEFAULT_OUTPUT_TO, newImageOutputTo);
    }

    /**
     * Sets the maximum file size allowed for the logo. This limit is separate from
     * the per-format image ceilings.
     * @param newLogoSizeLimit the new logo file size limit, in bytes
     * @throws IllegalArgumentException if {@code newLogoSizeLimit} is negative
     * @since 0.2
     */
    public void setLogoSizeLimit(int newLogoSizeLimit) {
        if (newLogoSizeLimit < 0) {
            throw new IllegalArgumentException("Logo size limit cannot be less than zero");
        }
        put(KEY_LOGO_SIZE_LIMIT, newLogoSizeLimit);
    }

    /**
     * Sets a fixed size processed images are scaled to, overriding scaling by the
     * maximum image dimensions. The size is checked against the current maximum
     * dimensions, so set those first.
     * @param newFixedValueScaling the size as {@code WidthxHeight}, e.g. {@code "1920x1080"}
     * @throws IllegalArgumentException if {@code newFixedValueScaling} is {@code null}, if either
     *         dimension is negative, or if either exceeds the current maximum image dimensions
     * @throws NumberFormatException if either dimension is not an integer
     * @throws ArrayIndexOutOfBoundsException if the value has no {@code x} separator
     * @since 0.2
     */
    public void setFixedValueScaling(String newFixedValueScaling) {
        if (newFixedValueScaling == null) {
            throw new IllegalArgumentException("Fixed value scaling cannot be null");
        }
        int width = Integer.parseInt(newFixedValueScaling.split("x")[0]);
        int height = Integer.parseInt(newFixedValueScaling.split("x")[1]);
        if (width < 0) {
            throw new IllegalArgumentException("Width cannot be less than zero");
        }
        if (height < 0) {
            throw new IllegalArgumentException("Height cannot be less than zero");
        }
        if (width > getImgMaxWidth()) {
            throw new IllegalArgumentException("Width cannot exceed maximum image width value");
        }
        if (height > getImgMaxHeight()) {
            throw new IllegalArgumentException("Height cannot exceed maximum image height value");
        }
        put(KEY_FIXED_VALUE_SCALING, newFixedValueScaling);
    }

    /**
     * Sets whether a disarmed copy of the logo is saved after processing.
     * @param keepLogo {@code true} to save the logo, {@code false} to discard it
     * @since 0.2
     */
    public void setKeepLogo(boolean keepLogo) {
        put(KEY_KEEP_LOGO, keepLogo);
    }

    /**
     * Turns no-save mode on or off. In this mode the full processing cycle runs but
     * the result is not written to disk, for benchmarking.
     * @param newDontSaveImage {@code true} to skip writing output, {@code false} to save it
     * @since 0.2
     */
    public void setDontSaveImage(boolean newDontSaveImage) {
        put(KEY_DONT_SAVE_IMAGE, newDontSaveImage);
    }

    /**
     * Sets the maximum width of a processed image. Wider images are scaled down to fit.
     * @param newImgMaxWidth the new maximum image width, in pixels
     * @throws IllegalArgumentException if {@code newImgMaxWidth} is negative
     * @since 0.2
     */
    public void setImgMaxWidth(int newImgMaxWidth) {
        if (newImgMaxWidth < 0) {
            throw new IllegalArgumentException("Image max width cannot be less than zero");
        }
        put(KEY_IMG_MAX_WIDTH, newImgMaxWidth);
    }

    /**
     * Sets the maximum height of a processed image. Taller images are scaled down to fit.
     * @param newImageMaxHeight the new maximum image height, in pixels
     * @throws IllegalArgumentException if {@code newImageMaxHeight} is negative
     * @since 0.2
     */
    public void setImgMaxHeight(int newImageMaxHeight) {
        if (newImageMaxHeight < 0) {
            throw new IllegalArgumentException("Image max height cannot be less than zero");
        }
        put(KEY_IMG_MAX_HEIGHT, newImageMaxHeight);
    }

    /**
     * Sets the width the logo is scaled to before it is applied to an image.
     * @param newLogoMaxWidth the new logo width, in pixels
     * @throws IllegalArgumentException if {@code newLogoMaxWidth} is negative
     * @since 0.2
     */
    public void setLogoMaxWidth(int newLogoMaxWidth) {
        if (newLogoMaxWidth < 0) {
            throw new IllegalArgumentException("Logo max width cannot be less than zero");
        }
        put(KEY_LOGO_MAX_WIDTH, newLogoMaxWidth);
    }

    /**
     * Sets the height the logo is scaled to before it is applied to an image.
     * @param newLogoMaxHeight the new logo height, in pixels
     * @throws IllegalArgumentException if {@code newLogoMaxHeight} is negative
     * @since 0.2
     */
    public void setLogoMaxHeight(int newLogoMaxHeight) {
        if (newLogoMaxHeight < 0) {
            throw new IllegalArgumentException("Logo max height cannot be less than zero");
        }
        put(KEY_LOGO_MAX_HEIGHT, newLogoMaxHeight);
    }
}
