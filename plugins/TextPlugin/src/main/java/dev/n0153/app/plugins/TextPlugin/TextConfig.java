package dev.n0153.app.plugins.TextPlugin;

import dev.n0153.app.core.MediaConfig;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

/**
 * Configuration for the Text plugin. Every setting is stored in an internal
 * key/value map. Typed getters fall back to a hardcoded default when nothing has
 * been stored, and typed setters validate input before storing it.
 * <p>
 * The config has three groups of settings:
 * <ul>
 *   <li><b>Validation ceilings</b> used by {@link TextValidator}: file size per format
 *       (5 MB each for TXT, LOG and JSON). An overall text size limit (5 MB) is also
 *       stored, but is not currently enforced.</li>
 *   <li><b>Sanitization settings</b> used by {@link TextProcessor}: Unicode normalization
 *       form (NFKC), zero-length characters to remove (U+200B, U+200D, U+FEFF), URL schemes
 *       to remove ({@code javascript:}, {@code data:}, {@code vbscript:}), control character
 *       ranges to remove ({@code 0x0000}–{@code 0x001F} and {@code 0x007F}–{@code 0x009F}),
 *       and a script-stripping exemption for a single format (none by default).</li>
 *   <li><b>Output settings</b> used by {@link TextProcessor}: encoding (UTF-8), output format
 *       ({@code "default"} saves as {@code .txt}), and a no-save mode for benchmarking.</li>
 * </ul>
 * Control characters are matched with a precomputed lookup table rather than a regex, so
 * user-supplied ranges are never turned into a pattern.
 * <p>
 * Supported formats: TXT (also as {@code "text"} and {@code "plain"}), LOG and JSON.
 * @since 0.2
 */
public class TextConfig implements MediaConfig {

    /**
     * An inclusive range of UTF-16 code units to strip from text.
     * @param rangeStart the first code unit in the range
     * @param rangeEnd the last code unit in the range
     * @since 0.2
     */
    public record ControlCharactersRange(int rangeStart, int rangeEnd) {
        /**
         * Validates the range bounds.
         * @throws IllegalArgumentException if either bound is negative, {@code rangeStart} is
         *         greater than {@code rangeEnd}, or {@code rangeEnd} exceeds {@code 0xFFFF}
         * @since 0.2
         */
        public ControlCharactersRange {
            if (rangeStart < 0) {
                throw new IllegalArgumentException("Control character range start cannot be less than zero");
            }
            if (rangeEnd < 0) {
                throw new IllegalArgumentException("Control character end start cannot be less than zero");
            }
            if (rangeStart > rangeEnd) {
                throw new IllegalArgumentException("Control character range start cannot be greater than range end");
            }
            if (rangeEnd > 0xFFFF) {
                throw new IllegalArgumentException("Control character range start cannot exceed 0xFFFF");
            }
        }
    }

    private final int maxTextSize = 5_000_000; //5MB
    private final String[] urlSchemes = {"javascript:", "data:", "vbscript:"};
    private final Set<Character> zeroLengthChars = new HashSet<>(Set.of(
            '\u200B', '\u200D', '\uFEFF'
    ));
    private final Normalizer.Form normalizeForm = Normalizer.Form.NFKC;
    private final Charset outputEncoding = StandardCharsets.UTF_8;
    private final boolean dontSaveText = false;
    private final String textDefaultOutputTo = "default";
    private final List<ControlCharactersRange> controlCharactersRanges = List.of(
            new ControlCharactersRange(0x0000, 0x001F),
            new ControlCharactersRange(0x007F, 0x009F)
    );
    private final String skipScriptStripFor = "default";
    private final int txtSizeLimit = 5_000_000; //5MB
    private final int logSizeLimit = 5_000_000; //5MB
    private final int jsonSizeLimit = 5_000_000; //5MB
    private final boolean textDummyDebugTriggered = false;

    private final String KEY_MAX_TEXT_SIZE = "maxTextSize";
    private final String KEY_URL_SCHEMES = "urlSchemes";
    private final String KEY_ZERO_LENGTH_CHARS = "zeroLengthChars";
    private final String KEY_NORMALIZE_FORM = "normalizeForm";
    private final String KEY_OUTPUT_ENCODING = "outputEncoding";
    private final String KEY_DONT_SAVE_TEXT = "dontSaveText";
    private final String KEY_TEXT_DEFAULT_OUTPUT_TO = "textDefaultOutputTo";
    private final String KEY_CONTROL_CHARACTERS_RANGES = "controlCharactersRanges";
    private final String KEY_SKIP_SCRIPT_STRIP_FOR = "skipScriptStripFor";
    private final String KEY_TXT_SIZE_LIMIT = "txtSizeLimit";
    private final String KEY_JSON_SIZE_LIMIT = "jsonSizeLimit";
    private final String KEY_LOG_SIZE_LIMIT = "logSizeLimit";
    private final String KEY_TEXT_DUMMY_DEBUG_TRIGGERED = "textDummyDebugTriggered";

    private final Map<String, Object> configStorage = new HashMap<>() {{
        put(KEY_MAX_TEXT_SIZE, maxTextSize);
        put(KEY_URL_SCHEMES, urlSchemes);
        put(KEY_ZERO_LENGTH_CHARS, zeroLengthChars);
        put(KEY_NORMALIZE_FORM, normalizeForm);
        put(KEY_OUTPUT_ENCODING, outputEncoding);
        put(KEY_TEXT_DEFAULT_OUTPUT_TO, textDefaultOutputTo);
        put(KEY_CONTROL_CHARACTERS_RANGES, controlCharactersRanges);
        put(KEY_SKIP_SCRIPT_STRIP_FOR, skipScriptStripFor);
        put(KEY_TXT_SIZE_LIMIT, txtSizeLimit);
        put(KEY_LOG_SIZE_LIMIT, logSizeLimit);
        put(KEY_JSON_SIZE_LIMIT, jsonSizeLimit);
        put(KEY_TEXT_DUMMY_DEBUG_TRIGGERED, textDummyDebugTriggered);
    }};

    /**
     * Builds the control character lookup table from the given ranges.
     * @param ranges the ranges to mark for stripping
     * @return a table with one entry per UTF-16 code unit (65,536), where {@code true}
     *         marks a character to strip
     * @since 0.2
     */
    private boolean[] buildControlCharactersStripTable(List<ControlCharactersRange> ranges) {
        boolean[] stripTable = new boolean[65536];
        for (ControlCharactersRange range : ranges) {
            for (int codePoint = range.rangeStart(); codePoint <= range.rangeEnd(); codePoint++) {
                stripTable[codePoint] = true;
            }
        }
        return stripTable;
    }

    private boolean[] controlCharactersStripTable = buildControlCharactersStripTable(controlCharactersRanges);

    /**
     * Returns whether a character falls in one of the configured control character ranges.
     * @param character the character to check
     * @return {@code true} if the character should be stripped
     * @since 0.2
     */
    public boolean shouldStripControlCharacter(char character) {
        return controlCharactersStripTable[character];
    }

    /**
     * {@inheritDoc}
     * Only the predefined config keys are accepted; this method skips the typed setters'
     * validation and does not rebuild the control character lookup table.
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
     * {@link #put(String, Object)} rejects every key. The control character lookup
     * table is not reset.
     * @since 0.2
     */
    @Override
    public void release() {
        configStorage.clear();
    }

    /**
     * Returns the name of the plugin this config belongs to.
     * @return the plugin name, {@code "Text"}
     * @since 0.2
     */
    @Override
    public String getName() {
        return "Text";
    }

    /**
     * Builds a readable snapshot of every stored config key and its current value,
     * for debugging and logging.
     * @return the snapshot, under a {@code TEXT PLUGIN CONFIG} header
     * @since 0.2
     */
    @Override
    public String toDebugString() {
        StringBuilder output = new StringBuilder("\n\n=== TEXT PLUGIN CONFIG === \n");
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
     * Returns the text formats this plugin can process. The same set is used to validate
     * the formats passed to {@link #setTextDefaultOutputTo(String)} and
     * {@link #setSkipScriptStripFor(String)}.
     * @return the supported format names: {@code "text"}, {@code "plain"}, {@code "txt"},
     *         {@code "log"} and {@code "json"}
     * @since 0.2
     */
    @Override
    public Set<String> supports() {
        return Set.of("text", "plain", "log", "json", "txt");
    }

    /**
     * Returns the file size ceiling for a text format, used to reject oversized input.
     * {@code "txt"}, {@code "plain"} and {@code "text"} share the TXT ceiling.
     * @param mime a supported format name or MIME subtype
     * @return the maximum allowed file size for that format, in bytes
     * @throws IllegalArgumentException if {@code mime} is not a supported text type
     * @since 0.2
     */
    @Override
    public int maxFileSizeInBytes(String mime) {
        return switch (mime) {
            case "txt", "plain", "text" -> getTxtSizeLimit();
            case "log" -> getLogSizeLimit();
            case "json" -> getJsonSizeLimit();
            default -> throw new IllegalArgumentException("Unsupported mime: " + mime);
        };
    }

    /**
     * Returns whether the debug dummy option was passed. Used only to check that
     * plugin CLI options reach the config.
     * @return {@code true} if the debug dummy flag is set; defaults to {@code false}
     * @since 0.2
     */
    public boolean getTextDummyDebugTriggered() {
        return Objects.requireNonNullElse(
                get(KEY_TEXT_DUMMY_DEBUG_TRIGGERED, Boolean.class),
                textDummyDebugTriggered
        );
    }

    /**
     * Returns the maximum file size allowed for TXT input.
     * @return the TXT file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getTxtSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_TXT_SIZE_LIMIT, Integer.class),
                txtSizeLimit
        );
    }

    /**
     * Returns the maximum file size allowed for LOG input.
     * @return the LOG file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getLogSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_LOG_SIZE_LIMIT, Integer.class),
                logSizeLimit
        );
    }

    /**
     * Returns the maximum file size allowed for JSON input.
     * @return the JSON file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getJsonSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_JSON_SIZE_LIMIT, Integer.class),
                jsonSizeLimit
        );
    }

    /**
     * Returns the control character ranges stripped from text.
     * @return the configured ranges; defaults to {@code 0x0000}–{@code 0x001F} and
     *         {@code 0x007F}–{@code 0x009F}
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public List<ControlCharactersRange> getControlCharactersRanges() {
        return Objects.requireNonNullElse(
                get(KEY_CONTROL_CHARACTERS_RANGES, List.class),
                controlCharactersRanges
        );
    }

    /**
     * Returns the format that is exempt from script tag stripping.
     * @return the exempt format name, or {@code "default"} if no format is exempt;
     *         defaults to {@code "default"}
     * @since 0.2
     */
    public String getSkipScriptStripFor() {
        return Objects.requireNonNullElse(
                get(KEY_SKIP_SCRIPT_STRIP_FOR, String.class),
                skipScriptStripFor
        );
    }

    /**
     * Returns the format processed text is saved in.
     * @return the output format name, or {@code "default"} to save as {@code .txt};
     *         defaults to {@code "default"}
     * @since 0.2
     */
    public String getTextDefaultOutputTo() {
        return Objects.requireNonNullElse(
                get(KEY_TEXT_DEFAULT_OUTPUT_TO, String.class),
                textDefaultOutputTo
        );
    }

    /**
     * Returns whether no-save mode is on. In this mode the full processing cycle runs
     * but the result is not written to disk, for benchmarking.
     * @return {@code true} if output is not saved; defaults to {@code false}
     * @since 0.2
     */
    public boolean getDontSaveText() {
        return Objects.requireNonNullElse(
                get(KEY_DONT_SAVE_TEXT, Boolean.class),
                dontSaveText
        );
    }

    /**
     * Returns the overall text file size limit. This limit is not currently enforced;
     * validation uses the per-format ceilings instead.
     * @return the overall size limit in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getMaxTextSize() {
        return Objects.requireNonNullElse(
                get(KEY_MAX_TEXT_SIZE, Integer.class),
                maxTextSize
        );
    }

    /**
     * Returns the URL schemes removed from text. Schemes are matched literally and
     * are case-sensitive.
     * @return the configured schemes; defaults to {@code "javascript:"}, {@code "data:"}
     *         and {@code "vbscript:"}
     * @since 0.2
     */
    public String[] getUrlSchemes() {
        return Objects.requireNonNullElse(
                get(KEY_URL_SCHEMES, String[].class),
                urlSchemes
        );
    }

    /**
     * Returns the zero-length characters removed from text after Unicode normalization.
     * @return the configured characters; defaults to U+200B, U+200D and U+FEFF
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public Set<Character> getZeroLengthChars() {
        return Objects.requireNonNullElse(
                get(KEY_ZERO_LENGTH_CHARS, Set.class),
                zeroLengthChars
        );
    }

    /**
     * Returns the Unicode normalization form applied to text.
     * @return the normalization form; defaults to {@link Normalizer.Form#NFKC}
     * @since 0.2
     */
    public Normalizer.Form getNormalizeForm() {
        return Objects.requireNonNullElse(
                get(KEY_NORMALIZE_FORM, Normalizer.Form.class),
                normalizeForm
        );
    }

    /**
     * Returns the encoding processed text is saved in. {@link TextProcessor} also uses
     * it to decode the input.
     * @return the output encoding; defaults to UTF-8
     * @since 0.2
     */
    public Charset getOutputEncoding() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_ENCODING, Charset.class),
                outputEncoding
        );
    }

    /**
     * Sets the debug dummy flag. Used only to check that plugin CLI options reach the config.
     * @param newTextDummyDebugTriggered {@code true} to mark the debug option as passed
     * @since 0.2
     */
    public void setTextDummyDebugTriggered(boolean newTextDummyDebugTriggered) {
        put(KEY_TEXT_DUMMY_DEBUG_TRIGGERED, newTextDummyDebugTriggered);
    }

    /**
     * Sets the maximum file size allowed for TXT input.
     * @param newTxtSizeLimit the new TXT file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newTxtSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setTxtSizeLimit(int newTxtSizeLimit) {
        if (newTxtSizeLimit == 0) {
            throw new IllegalArgumentException("Txt size limit cannot be zero");
        }
        if (newTxtSizeLimit < 0) {
            throw new IllegalArgumentException("Txt size limit cannot be less than zero");
        }
        put(KEY_TXT_SIZE_LIMIT, newTxtSizeLimit);
    }

    /**
     * Sets the maximum file size allowed for LOG input.
     * @param newLogSizeLimit the new LOG file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newLogSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setLogSizeLimit(int newLogSizeLimit) {
        if (newLogSizeLimit == 0) {
            throw new IllegalArgumentException("Log size limit cannot be zero");
        }
        if (newLogSizeLimit < 0) {
            throw new IllegalArgumentException("Log size limit cannot be less than zero");
        }
        put(KEY_LOG_SIZE_LIMIT, newLogSizeLimit);
    }

    /**
     * Sets the maximum file size allowed for JSON input.
     * @param newJsonSizeLimit the new JSON file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newJsonSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setJsonSizeLimit(int newJsonSizeLimit) {
        if (newJsonSizeLimit == 0) {
            throw new IllegalArgumentException("Log size limit cannot be zero");
        }
        if (newJsonSizeLimit < 0) {
            throw new IllegalArgumentException("Log size limit cannot be less than zero");
        }
        put(KEY_JSON_SIZE_LIMIT, newJsonSizeLimit);
    }

    /**
     * Exempts one format from script tag stripping, replacing any previous exemption.
     * Only one format can be exempt at a time, so stripping can't be turned off for
     * every format.
     * @param newSkipScriptStripFor the format to exempt, one of the formats in {@link #supports()}
     * @throws IllegalArgumentException if {@code newSkipScriptStripFor} is {@code null}, empty,
     *         {@code "default"}, or not a supported format
     * @since 0.2
     */
    public void setSkipScriptStripFor(String newSkipScriptStripFor) {
        if (newSkipScriptStripFor == null) {
            throw new IllegalArgumentException("Skip script strip for format cannot be null");
        }
        if (newSkipScriptStripFor.isEmpty()) {
            throw new IllegalArgumentException("Skip script strip for format cannot be empty");
        }
        if (newSkipScriptStripFor.equals("default")) {
            throw new IllegalArgumentException("Skip script strip for format cannot be default");
        }
        if (!supports().contains(newSkipScriptStripFor)) {
            throw new IllegalArgumentException("Unsupported format specified");
        }
        put(KEY_SKIP_SCRIPT_STRIP_FOR, newSkipScriptStripFor);
    }

    /**
     * Replaces the control character ranges stripped from text and rebuilds the lookup
     * table. To add a range, pass the current ranges plus the new one.
     * @param newControlCharactersRanges the full list of ranges to strip
     * @throws IllegalArgumentException if {@code newControlCharactersRanges} is {@code null} or empty
     * @since 0.2
     */
    public void setControlCharactersRanges(List<ControlCharactersRange> newControlCharactersRanges) {
        if (newControlCharactersRanges == null) {
            throw new IllegalArgumentException("Control character ranges list cannot be null");
        }
        if (newControlCharactersRanges.isEmpty()) {
            throw new IllegalArgumentException("Control character ranges list cannot be empty");
        }
        controlCharactersStripTable = buildControlCharactersStripTable(newControlCharactersRanges);
        put(KEY_CONTROL_CHARACTERS_RANGES, newControlCharactersRanges);
    }

    /**
     * Turns no-save mode on or off. In this mode the full processing cycle runs but
     * the result is not written to disk, for benchmarking.
     * @param newDontSaveText {@code true} to skip writing output, {@code false} to save it
     * @throws IllegalArgumentException currently on every call, because the setting's key
     *         is missing from the config storage
     * @since 0.2
     */
    public void setDontSaveText(boolean newDontSaveText) {
        put(KEY_DONT_SAVE_TEXT, newDontSaveText);
    }

    /**
     * Sets the overall text file size limit. This limit is not currently enforced;
     * validation uses the per-format ceilings instead.
     * @param newMaxTextSize the new overall size limit, in bytes
     * @throws IllegalArgumentException if {@code newMaxTextSize} is zero or negative
     * @since 0.2
     */
    public void setMaxTextSize(int newMaxTextSize) {
        if (newMaxTextSize < 0) {
            throw new IllegalArgumentException("Max text size cannot be less than zero");
        }
        if (newMaxTextSize == 0) {
            throw new IllegalArgumentException("Max text size cannot be zero");
        }
        put(KEY_MAX_TEXT_SIZE, newMaxTextSize);
    }

    /**
     * Replaces the URL schemes removed from text. To add a scheme, pass the current
     * schemes plus the new one.
     * @param newUrlSchemes the full list of schemes to remove, including the colon
     *        (e.g. {@code "javascript:"})
     * @throws IllegalArgumentException if {@code newUrlSchemes} is {@code null} or empty
     * @since 0.2
     */
    public void setUrlSchemes(String[] newUrlSchemes) {
        if (newUrlSchemes == null) {
            throw new IllegalArgumentException("URL schemes array cannot be null");
        }
        if (newUrlSchemes.length == 0) {
            throw new IllegalArgumentException("URL schemes array cannot be empty");
        }
        put(KEY_URL_SCHEMES, newUrlSchemes);
    }

    /**
     * Replaces the zero-length characters removed from text. To add a character, pass
     * the current set plus the new one.
     * @param newZeroLengthChars the full set of characters to remove
     * @throws IllegalArgumentException if {@code newZeroLengthChars} is {@code null} or empty
     * @since 0.2
     */
    public void setZeroLengthChars(Set<Character> newZeroLengthChars) {
        if (newZeroLengthChars == null) {
            throw new IllegalArgumentException("URL schemes array cannot be null");
        }
        if (newZeroLengthChars.isEmpty()) {
            throw new IllegalArgumentException("URL schemes array cannot be empty");
        }
        put(KEY_ZERO_LENGTH_CHARS, newZeroLengthChars);
    }

    /**
     * Sets the Unicode normalization form applied to text.
     * @param newNormalizeForm the new normalization form
     * @throws IllegalArgumentException if {@code newNormalizeForm} is {@code null}
     * @since 0.2
     */
    public void setNormalizeForm(Normalizer.Form newNormalizeForm) {
        if (newNormalizeForm == null) {
            throw new IllegalArgumentException("Normalization form cannot be null");
        }
        put(KEY_NORMALIZE_FORM, newNormalizeForm);
    }

    /**
     * Sets the encoding processed text is saved in. {@link TextProcessor} also uses it
     * to decode the input.
     * @param newOutputEncoding the new output encoding: UTF-16, UTF-16BE or UTF-16LE
     * @throws IllegalArgumentException if {@code newOutputEncoding} is {@code null} or not
     *         an accepted encoding. US-ASCII, ISO-8859-1 and UTF-8 are currently rejected
     * @since 0.2
     */
    public void setOutputEncoding(Charset newOutputEncoding) {
        if (newOutputEncoding == null) {
            throw new IllegalArgumentException("Output encoding cannot be null");
        }
        if (!Set.of("UTF-16", "US_ASCII", "UTF-16BE", "UTF-16LE", "ISO_8859_1").contains(newOutputEncoding.toString())) {
            throw new IllegalArgumentException("Provided output encoding is invalid");
        }
        put(KEY_OUTPUT_ENCODING, newOutputEncoding);
    }

    /**
     * Sets the format processed text is saved in. Only the file extension changes; the
     * content is not converted.
     * @param newTextDefaultOutputTo the new output format, one of the formats in {@link #supports()}
     * @throws IllegalArgumentException if {@code newTextDefaultOutputTo} is {@code null}, empty,
     *         or not a supported format
     * @since 0.2
     */
    public void setTextDefaultOutputTo(String newTextDefaultOutputTo) {
        if (newTextDefaultOutputTo == null) {
            throw new IllegalArgumentException("Text output format cannot be null");
        }
        if (newTextDefaultOutputTo.isEmpty()) {
            throw new IllegalArgumentException("Text output format cannot be empty");

        }
        if (!supports().contains(newTextDefaultOutputTo)) {
            throw new IllegalArgumentException("Provided text output format is not supported");
        }
        put(KEY_TEXT_DEFAULT_OUTPUT_TO, newTextDefaultOutputTo);
    }
}
