package dev.n0153.app.plugins.TextPlugin;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Static text helpers for the Text plugin: detecting a file's encoding from its
 * byte order mark (BOM).
 * @since 0.2
 */
public class TextUtils {

    /**
     * Detects the encoding of text from the BOM at its start. Recognizes the BOMs of UTF-8,
     * UTF-16 BE, UTF-16 LE, UTF-32 BE and UTF-32 LE. Only the BOM is checked; the rest of the
     * content is not validated against the detected encoding.
     * <p>
     * The UTF-32 LE BOM ({@code FF FE 00 00}) starts with the UTF-16 LE one ({@code FF FE}), so
     * it is checked first. UTF-16 LE text whose first character after the BOM is U+0000 is
     * therefore detected as UTF-32 LE.
     * @param text the raw bytes of the text, starting from the beginning of the file
     * @return the encoding indicated by the BOM
     * @throws IllegalArgumentException if {@code text} is shorter than two bytes or doesn't
     *         start with a recognized BOM
     * @throws NullPointerException if {@code text} is {@code null}
     * @since 0.2
     */
    public static Charset detectEncoding(byte[] text) {
        if (text.length < 2) {
            throw new IllegalArgumentException("Provided byte array is too short");
        }

        // UTF-8 BOM: EF BB BF
        if (text.length >= 3 &&
                text[0] == (byte) 0xEF &&
                text[1] == (byte) 0xBB &&
                text[2] == (byte) 0xBF) {
            return StandardCharsets.UTF_8;
        }

        // UTF-16 BE BOM: FE FF
        if (text[0] == (byte) 0xFE && text[1] == (byte) 0xFF) {
            return StandardCharsets.UTF_16BE;
        }

        // UTF-32 LE BOM FF FE 00 00 (comes before UTF-16 LE - shares the same first 2 bytes)

        if (text.length >= 4 &&
                text[0] == (byte) 0xFF &&
                text[1] == (byte) 0xFE &&
                text[2] == 0x00 &&
                text[3] == 0x00) {
            return StandardCharsets.UTF_32LE;
        }

        // UTF-16 LE BOM: FF FE
        if (text[0] == (byte) 0xFF && text[1] == (byte) 0xFE) {
            return StandardCharsets.UTF_16LE;
        }

        // UTF-32 BE BOM: 00 00 FE FF
        if (text.length >= 4 &&
                text[0] == 0x00 && text[1] == 0x00 &&
                text[2] == (byte) 0xFE && text[3] == (byte) 0xFF) {
            return StandardCharsets.UTF_32BE;
        }
        throw new IllegalArgumentException("Failed to detect encoding");
    }
}
