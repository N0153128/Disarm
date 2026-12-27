package dev.n0153.app.plugins.TextPlugin;

import dev.n0153.app.core.MediaContext;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-file runtime state for the Text plugin: the raw bytes of the input, its detected
 * encoding, whether it starts with a byte order mark (BOM), the text being sanitized,
 * and the title of the output file. {@link TextValidator} fills in the raw bytes and
 * the encoding details, then {@link TextProcessor} decodes the bytes and updates the
 * text at each sanitization step.
 * <p>
 * Values are stored in a key/value map, and every value starts as {@code null}.
 * Typed setters validate input before storing it, except {@link #setBom(boolean)},
 * which accepts either value.
 * <p>
 * Not thread-safe. Intended for one file processed sequentially. {@link TextPlugin}
 * reuses one instance for every file, so a value stays in place until it is overwritten.
 * @since 0.2
 */
public class TextContext implements MediaContext {

    private final String KEY_TEXT_CONTENT = "textContent";
    private final String KEY_TEXT_TITLE = "textTitle";
    private final String KEY_DETECTED_ENCODING = "detectedEncoding";
    private final String KEY_HAS_BOM = "hasBom";
    private final String KEY_RAW_BYTES = "rawBytes";

    private final Map<String, Object> contextStorage = new HashMap<>() {{
        put(KEY_TEXT_CONTENT, null);
        put(KEY_TEXT_TITLE, null);
        put(KEY_DETECTED_ENCODING, null);
        put(KEY_HAS_BOM, null);
        put(KEY_RAW_BYTES, null);
    }};


    /**
     * Stores a raw value under a context key, replacing the current value. Only the keys
     * predefined by this class are stored; any other key is silently ignored. Unlike the
     * typed setters, this method doesn't validate the value.
     * @param key the context key to update
     * @param value the new value
     * @since 0.2
     */
    @Override
    public void put(String key, Object value) {
        contextStorage.replace(key, value);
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
     * Clears every stored value and key. Afterwards the object getters return {@code null},
     * {@link #isBom()} returns {@code false}, and new values are silently ignored, so the
     * context can't be reused.
     * @since 0.2
     */
    @Override
    public void release() {
        contextStorage.clear();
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

    /**
     * Returns the title of the output file. Same as {@link #getTextTitle()}, so it can
     * differ from the name the file is saved under.
     * @return the output title, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    @Override
    public String getOutputTitle() {
        return getTextTitle();
    }


    /**
     * Returns the text being processed, as left by the most recent sanitization step.
     * @return the text, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getTextContent() {
        return get(KEY_TEXT_CONTENT, String.class);
    }

    /**
     * Returns the title {@link TextProcessor} builds the output file name from. The title
     * includes the input's format as an extension. When saving, the processor appends
     * {@code .txt} to it, or replaces the extension if an output format is configured.
     * @return the output title, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getTextTitle() {
        return get(KEY_TEXT_TITLE, String.class);
    }

    /**
     * Returns the name of the encoding detected in the input, either from its BOM or by
     * checking its bytes. Informational only: {@link TextProcessor} decodes the input
     * with {@link TextConfig#getOutputEncoding()} instead.
     * @return the encoding name (e.g. {@code "UTF-8"}), or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getDetectedEncoding() {
        return get(KEY_DETECTED_ENCODING, String.class);
    }

    /**
     * Returns whether a BOM was detected in the input.
     * @return {@code true} if a BOM was detected; {@code false} if not, or if the flag
     *         hasn't been set yet
     * @since 0.2
     */
    public boolean isBom() {
        Boolean bom = get(KEY_HAS_BOM, Boolean.class);
        if (bom == null) {
            return false;
        } else {
            return get(KEY_HAS_BOM, Boolean.class);
        }
    }

    /**
     * Returns the undecoded content of the input file. This is the stored array itself,
     * not a copy: changes to it affect the context.
     * @return the raw bytes, or {@code null} if they haven't been set yet
     * @since 0.2
     */
    public byte[] getRawBytes() {
        return get(KEY_RAW_BYTES, byte[].class);
    }

    /**
     * Sets the text being processed. An empty string is accepted, since sanitization can
     * remove all the content.
     * @param newTextContent the new text
     * @throws IllegalArgumentException if {@code newTextContent} is {@code null}
     * @since 0.2
     */
    public void setTextContent(String newTextContent) {
        if (newTextContent == null) {
            throw new IllegalArgumentException("Text content cannot be null");
        }
        put(KEY_TEXT_CONTENT, newTextContent);
    }

    /**
     * Sets the title the output file name is built from.
     * @param newTextTitle the new output title, including an extension
     * @throws IllegalArgumentException if {@code newTextTitle} is {@code null} or empty
     * @since 0.2
     */
    public void setTextTitle(String newTextTitle) {
        if (newTextTitle == null) {
            throw new IllegalArgumentException("Text title cannot be null");
        }
        if (newTextTitle.isEmpty()) {
            throw new IllegalArgumentException("Text title cannot be empty");
        }
        put(KEY_TEXT_TITLE, newTextTitle);
    }

    /**
     * Sets the name of the encoding detected in the input. The name is not checked
     * against the supported charsets.
     * @param newDetectedEncoding the encoding name, e.g. {@code "UTF-8"}
     * @throws IllegalArgumentException if {@code newDetectedEncoding} is {@code null} or empty
     * @since 0.2
     */
    public void setDetectedEncoding(String newDetectedEncoding) {
        if (newDetectedEncoding == null) {
            throw new IllegalArgumentException("Text encoding cannot be null");
        }
        if (newDetectedEncoding.isEmpty()) {
            throw new IllegalArgumentException("Text encoding cannot be empty");
        }
        put(KEY_DETECTED_ENCODING, newDetectedEncoding);
    }

    /**
     * Sets whether a BOM was detected in the input.
     * @param newBom {@code true} if the input starts with a BOM
     * @since 0.2
     */
    public void setBom(boolean newBom) {
        put(KEY_HAS_BOM, newBom);
    }

    /**
     * Sets the undecoded content of the input file. The array is stored as is, not copied.
     * @param newRawBytes the raw bytes of the input file
     * @throws IllegalArgumentException if {@code newRawBytes} is {@code null} or empty
     * @since 0.2
     */
    public void setRawBytes(byte[] newRawBytes) {
        if (newRawBytes == null) {
            throw new IllegalArgumentException("Text raw bytes cannot be null");
        }
        if (newRawBytes.length == 0) {
            throw new IllegalArgumentException("Text raw bytes cannot be empty");
        }
        put(KEY_RAW_BYTES, newRawBytes);
    }
}
