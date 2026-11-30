package dev.n0153.app.plugins.ImagePlugin;

import dev.n0153.app.core.MediaContext;
import org.opencv.core.Mat;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-file runtime state for the Image plugin: the decoded image and logo as OpenCV
 * {@link Mat}s, the pixel position the logo is placed at, and the output file names
 * of the image and the logo. {@link ImageProcessor} fills these in while it scales
 * and watermarks the image, then reads them back when saving the results.
 * <p>
 * Values are stored in a key/value map, and every value starts as {@code null}.
 * Typed setters validate input before storing it. The image and logo setters store
 * a copy of the {@link Mat} they are given and release the {@link Mat} they replace.
 * <p>
 * Holds native OpenCV memory: call {@link #release()} (or use try-with-resources)
 * once the file has been processed. Not thread-safe. Intended for one file processed
 * sequentially.
 * @since 0.2
 */
public class ImageContext implements MediaContext {
    private final Map<String, Object> contextStorage = new HashMap<>() {{
        put(KEY_IMAGE, null);
        put(KEY_LOGO, null);
        put(KEY_X, null);
        put(KEY_Y, null);
        put(KEY_LOGO_TITLE, null);
        put(KEY_IMAGE_TITLE, null);
    }};

    /**
     * Stores a raw value under a context key, replacing the current value. Any key is
     * accepted, including ones not predefined by this class. Unlike the typed setters,
     * this method doesn't validate the value or release a {@link Mat} it replaces.
     * @param key the context key to update
     * @param value the new value
     * @since 0.2
     */
    @Override
    public void put(String key, Object value) {
        contextStorage.put(key, value);
    }

    /**
     * Reads the raw value stored under a context key, cast to the requested type.
     * @param key the context key to read
     * @param type the expected type of the value
     * @return the value stored under {@code key}, or {@code null} if the key is unset or unknown
     * @throws ClassCastException if the stored value is not an instance of {@code type}
     * @since 0.2
     */
    @Override
    public <ValueType> ValueType get(String key, Class<ValueType> type) {
        return type.cast(contextStorage.get(key));
    }

    /**
     * Frees the native memory held by the image and logo {@link Mat}s, then clears every
     * stored value. Afterwards the object getters return {@code null}.
     * @since 0.2
     */
    @Override
    public void release() {
        if (getImage() != null) {
            getImage().release();
        }
        if (getLogo() != null) {
            getLogo().release();
        }
        contextStorage.clear();
    }

    /**
     * Returns the file name the processed image is saved under.
     * @return the output file name of the image, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    @Override
    public String getOutputTitle() {
        return getImageTitle();
    }

    /**
     * Releases this context's resources so it can be used in a try-with-resources block.
     * Same as {@link #release()}.
     * @since 0.2
     */
    @Override
    public void close() throws Exception {
        release();
    }

    /** Context key for the image being processed, stored as a {@link Mat}. @since 0.2 */
    public final String KEY_IMAGE = "image";
    /** Context key for the watermark logo, stored as a {@link Mat}. @since 0.2 */
    public final String KEY_LOGO = "logo";
    /** Context key for the X coordinate the logo is placed at, stored as an {@link Integer}. @since 0.2 */
    public final String KEY_X = "x";
    /** Context key for the Y coordinate the logo is placed at, stored as an {@link Integer}. @since 0.2 */
    public final String KEY_Y = "y";
    /** Context key for the output file name of the logo, stored as a {@link String}. @since 0.2 */
    public final String KEY_LOGO_TITLE = "logoTitle";
    /** Context key for the output file name of the image, stored as a {@link String}. @since 0.2 */
    public final String KEY_IMAGE_TITLE = "imageTitle";

    /**
     * Returns the image being processed. This is the stored {@link Mat} itself, not a copy:
     * changes to it affect the context, and it must not be released by the caller.
     * @return the image, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public Mat getImage() {
        return get(KEY_IMAGE, Mat.class);
    }

    /**
     * Returns the watermark logo. This is the stored {@link Mat} itself, not a copy:
     * changes to it affect the context, and it must not be released by the caller.
     * @return the logo, or {@code null} if no logo has been set
     * @since 0.2
     */
    public Mat getLogo() {
        return get(KEY_LOGO, Mat.class);
    }

    /**
     * Returns the X coordinate the logo is placed at, measured from the left edge of the image.
     * @return the X coordinate of the logo's top-left corner, in pixels
     * @throws NullPointerException if the coordinate hasn't been set yet
     * @since 0.2
     */
    public int getImgX(){
        return get(KEY_X, Integer.class);
    }

    /**
     * Returns the Y coordinate the logo is placed at, measured from the top edge of the image.
     * @return the Y coordinate of the logo's top-left corner, in pixels
     * @throws NullPointerException if the coordinate hasn't been set yet
     * @since 0.2
     */
    public int getImgY(){
        return get(KEY_Y, Integer.class);
    }

    /**
     * Returns the file name a disarmed copy of the logo is saved under.
     * @return the output file name of the logo, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getLogoTitle(){
        return get(KEY_LOGO_TITLE, String.class);
    }

    /**
     * Returns the file name the processed image is saved under.
     * @return the output file name of the image, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getImageTitle(){
        return get(KEY_IMAGE_TITLE, String.class);
    }

    /**
     * Sets the image being processed. A copy of {@code newImage} is stored, and the
     * previously stored image is released. The caller keeps ownership of {@code newImage}.
     * @param newImage the new image
     * @throws IllegalArgumentException if {@code newImage} is {@code null} or empty
     * @since 0.2
     */
    public void setImage(Mat newImage) {
        if (newImage == null) {
            throw new IllegalArgumentException("Image cannot be null");
        }
        if (newImage.empty()) {
            throw new IllegalArgumentException("Empty image passed");
        }
        if (get(KEY_IMAGE, Mat.class) != null) {
            get(KEY_IMAGE, Mat.class).release();
        }
        put(KEY_IMAGE, newImage.clone());
    }

    /**
     * Sets the watermark logo. A copy of {@code newLogo} is stored, and the previously
     * stored logo is released. The caller keeps ownership of {@code newLogo}.
     * @param newLogo the new logo
     * @throws IllegalArgumentException if {@code newLogo} is {@code null} or empty
     * @since 0.2
     */
    public void setLogo(Mat newLogo) {
        if (newLogo == null) {
            throw new IllegalArgumentException("Logo cannot be null");
        }
        if (newLogo.empty()) {
            throw new IllegalArgumentException("Empty logo passed");
        }
        if (get(KEY_LOGO, Mat.class) != null) {
            get(KEY_LOGO, Mat.class).release();
        }
        put(KEY_LOGO, newLogo.clone());
    }

    /**
     * Sets the X coordinate the logo is placed at, measured from the left edge of the image.
     * When an image is set, the coordinate must lie inside it.
     * @param newX the X coordinate of the logo's top-left corner, in pixels
     * @throws IllegalArgumentException if {@code newX} is negative, or not less than
     *         the width of the current image
     * @since 0.2
     */
    public void setImgX(int newX) {
        if (newX < 0) {
            throw new IllegalArgumentException("X value cannot be lower than 0");
        }
        if (get(KEY_IMAGE, Mat.class) != null && !get(KEY_IMAGE, Mat.class).empty() && newX >= get(KEY_IMAGE, Mat.class).width()) {
            throw new IllegalArgumentException("X coordinate exceeds image width");
        }
        put(KEY_X, newX);
    }

    /**
     * Sets the Y coordinate the logo is placed at, measured from the top edge of the image.
     * When an image is set, the coordinate must lie inside it.
     * @param newY the Y coordinate of the logo's top-left corner, in pixels
     * @throws IllegalArgumentException if {@code newY} is negative, or not less than
     *         the height of the current image
     * @since 0.2
     */
    public void setImgY(int newY) {
        if (newY < 0) {
            throw new IllegalArgumentException("Y value cannot be lower than 0");
        }
        if (get(KEY_IMAGE, Mat.class) != null && !get(KEY_IMAGE, Mat.class).empty() && newY >= get(KEY_IMAGE, Mat.class).height()) {
            throw new IllegalArgumentException("Y coordinate exceeds image height");
        }
        put(KEY_Y, newY);
    }

    /**
     * Sets the file name a disarmed copy of the logo is saved under.
     * @param newLogoTitle the new output file name of the logo
     * @throws IllegalArgumentException if {@code newLogoTitle} is {@code null} or empty
     * @since 0.2
     */
    public void setLogoTitle(String newLogoTitle) {
        if (newLogoTitle == null) {
            throw new IllegalArgumentException("Logo file name cannot be null");
        }
        if (newLogoTitle.isEmpty()) {
            throw new IllegalArgumentException("Logo file name cannot be empty");
        }
        put(KEY_LOGO_TITLE, newLogoTitle);
    }

    /**
     * Sets the file name the processed image is saved under.
     * @param newImageTitle the new output file name of the image
     * @throws IllegalArgumentException if {@code newImageTitle} is {@code null} or empty
     * @since 0.2
     */
    public void setImageTitle(String newImageTitle) {
        if (newImageTitle == null) {
            throw new IllegalArgumentException("Logo file name cannot be null");
        }
        if (newImageTitle.isEmpty()) {
            throw new IllegalArgumentException("Logo file name cannot be empty");
        }
        put(KEY_IMAGE_TITLE, newImageTitle);
    }
}
