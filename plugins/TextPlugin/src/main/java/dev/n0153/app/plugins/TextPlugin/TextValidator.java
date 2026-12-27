package dev.n0153.app.plugins.TextPlugin;

import dev.n0153.app.core.MediaValidator;
import dev.n0153.app.core.Utils;
import dev.n0153.app.core.exceptions.ValidationException;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Text-specific validation for the Text plugin. It runs after
 * {@link dev.n0153.app.core.GlobalValidator} and before {@link TextProcessor}. Each input file is
 * checked against the file size ceiling for its format in {@link TextConfig}, and its encoding
 * must be recognized.
 * <p>
 * Validation also prepares the {@link TextContext} for processing: it stores the file's raw bytes,
 * its detected encoding and whether it has a byte order mark (BOM).
 * <p>
 * Before {@link #validate(Path)} is called, a config and context must be bound with
 * {@link #createMeta(TextConfig, TextContext)}. {@link TextPlugin#getValidator} does this.
 * @since 0.2
 */
public class TextValidator implements MediaValidator {
    private TextConfig config;
    private TextContext context;

    /**
     * Binds the config and context this validator works with. Replaces any previously bound pair.
     * @param config the Text plugin's config, supplying file size ceilings
     * @param context the per-file text context, which receives the raw bytes and encoding details
     * @since 0.2
     */
    public void createMeta(TextConfig config, TextContext context) {
        this.config = config;
        this.context = context;
    }

    /**
     * Checks whether the raw bytes in the context start with a BOM recognized by
     * {@link TextUtils#detectEncoding(byte[])}. Doesn't change the context.
     * @return {@code true} if a BOM is found
     * @throws NullPointerException if the context holds no raw bytes
     * @since 0.1
     */
    public boolean isBom() {
        byte[] text = context.getRawBytes();
        try {
            TextUtils.detectEncoding(text);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }


    /**
     * Checks whether the raw bytes in the context are all ASCII (below {@code 0x80}).
     * @return {@code true} if every byte is ASCII
     * @throws NullPointerException if the context holds no raw bytes
     * @since 0.1
     */
    public boolean isASCII() {
        byte[] text = context.getRawBytes();
        for (byte b : text) {
            if ((b & 0x80) != 0) {
                return false; // Non-ASCII byte
            }
        }
        return true;
    }

    /**
     * Checks whether the raw bytes in the context are structured like UTF-8: each lead byte must be
     * followed by the right number of continuation bytes. ASCII text also passes. Only the structure
     * is checked, so overlong encodings, surrogates and values above U+10FFFF are not rejected.
     * @return {@code true} if every byte sequence has a valid UTF-8 structure
     * @throws NullPointerException if the context holds no raw bytes
     * @since 0.1
     */
    public boolean isUTF8() {
        byte[] text = context.getRawBytes();
        int i = 0;
        while (i < text.length) {
            byte b = text[i];

            // ASCII (0xxxxxxx)
            if ((b & 0x80) == 0) {
                i++;
                continue;
            }

            // 2-byte UTF-8 (110xxxxx 10xxxxxx)
            if ((b & 0xE0) == 0xC0) {
                if (i + 1 >= text.length) return false;
                if ((text[i + 1] & 0xC0) != 0x80) return false;
                i += 2;
                continue;
            }

            // 3-byte UTF-8 (1110xxxx 10xxxxxx 10xxxxxx)
            if ((b & 0xF0) == 0xE0) {
                if (i + 2 >= text.length) return false;
                if ((text[i + 1] & 0xC0) != 0x80) return false;
                if ((text[i + 2] & 0xC0) != 0x80) return false;
                i += 3;
                continue;
            }

            // 4-byte UTF-8 (11110xxx 10xxxxxx 10xxxxxx 10xxxxxx)
            if ((b & 0xF8) == 0xF0) {
                if (i + 3 >= text.length) return false;
                if ((text[i + 1] & 0xC0) != 0x80) return false;
                if ((text[i + 2] & 0xC0) != 0x80) return false;
                if ((text[i + 3] & 0xC0) != 0x80) return false;
                i += 4;
                continue;
            }

            // Invalid UTF-8 sequence
            return false;
        }
        return true;
    }

    /**
     * Detects the encoding of the raw bytes in the context and stores its name there. A BOM is
     * checked first and, if found, is trusted without checking the rest of the content. Without a
     * BOM, the bytes must pass {@link #isUTF8()} or {@link #isASCII()}. ASCII text is reported as
     * UTF-8, since it passes the UTF-8 check first.
     * <p>
     * The context's BOM flag is set to {@code true} when a BOM is found, and is otherwise left unchanged.
     * @return {@code true} if the encoding was recognized
     * @throws NullPointerException if the context holds no raw bytes
     * @since 0.1
     */
    public boolean validateEncoding() {
        try {
            Charset detected = TextUtils.detectEncoding(context.getRawBytes());
            context.setBom(true);
            context.setDetectedEncoding(detected.name());
            return true;
        } catch (IllegalArgumentException e) {
            if (isUTF8()) {
                context.setDetectedEncoding("UTF-8");
                return true;
            } else if (isASCII()) {
                context.setDetectedEncoding("ASCII");
                return true;
            } else {
                return false;
            }
        }
    }

    /**
     * Checks a file's size against the ceiling for its format in the given config. Applies t…
     * limits as {@link #validateFileSize(Path)}, but uses the config passed in rather than t…
     * @param osTargetPath path to the input file
     * @param config the config supplying the file size ceilings
     * @return {@code true} if the file size is within its format's ceiling
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the file's format …
     * @throws IllegalArgumentException if the detected format is not a supported text format
     * @since 0.2
     */
    public boolean checkSizeLimit(Path osTargetPath, TextConfig config) {
        String mime = Utils.getMimeType(osTargetPath);
        int size = (int) Utils.getSize(osTargetPath);
        if (size > config.maxFileSizeInBytes(mime)) {
            return false;
        }
//        "text", "plain", "log", "json", "txt"
        if (mime.equals("text") && size > config.getTxtSizeLimit()) {
            return false;
        } else if (mime.equals("plain") && size > config.getTxtSizeLimit()) {
            return false;
        } else if (mime.equals("log") && size > config.getLogSizeLimit()) {
            return false;
        } else if (mime.equals("json") && size > config.getJsonSizeLimit()) {
            return false;
        } else if (mime.equals("txt") && size > config.getTxtSizeLimit()) {
            return false;
        }
        return true;
    }

    /**
     * Checks whether a config and a context have been bound.
     * @return {@code true} if both have been bound via {@link #createMeta(TextConfig, TextContext)}
     * @since 0.2
     */
    public boolean checkMeta() {
        return this.config != null && this.context != null;
    }

    /**
     * {@inheritDoc}
     * The file's format is detected from its signature, or from its extension and content if it has
     * no known signature. Its size is then checked against that format's ceiling:
     * {@link TextConfig#getTxtSizeLimit()}, {@link TextConfig#getLogSizeLimit()} or
     * {@link TextConfig#getJsonSizeLimit()}.
     * @param osTargetPath path to the input file
     * @return {@code true} if the file size is within its format's ceiling
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the file's format cannot be detected
     * @throws IllegalArgumentException if the detected format is not a supported text format
     * @since 0.2
     */
    @Override
    public boolean validateFileSize(Path osTargetPath) {
        String mime = Utils.getMimeType(osTargetPath);
        int size = (int) Utils.getSize(osTargetPath);
        return size <= config.maxFileSizeInBytes(mime);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Checks the bound meta, reads the file into the context, then checks the per-format file size
     * and the encoding, in that order. {@link TextProcessor} relies on the raw bytes stored here.
     * @param osTargetPath path to the input file
     * @return {@code true} if all checks pass, or {@code false} if the encoding isn't recognized;
     *         any other failed check throws
     * @throws ValidationException if no config/context is bound, the file can't be read, or it
     *         exceeds its format's ceiling
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the file's format cannot be detected
     * @throws IllegalArgumentException if the file is empty or its detected format is not a
     *         supported text format
     * @since 0.2
     */
    @Override
    public boolean validate(Path osTargetPath) {
        try {
            if (!checkMeta()) {
                throw new ValidationException("Text Validator: meta is empty");
            }
            byte[] text = Files.readAllBytes(osTargetPath);
            context.setRawBytes(text);
            if (!checkSizeLimit(osTargetPath, config)) {
                throw new ValidationException("Text File size limit exceeded");
            }
            if (!validateFileSize(osTargetPath)) {
                throw new ValidationException("Text Validator: Text file size validation failed");
            }
            return validateEncoding();
        } catch (IOException e) {
            throw new ValidationException("Failed to read bytes");
        }

    }
}
