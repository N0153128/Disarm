package dev.n0153.app.plugins.TextPlugin;

import dev.n0153.app.core.GlobalConfig;
import dev.n0153.app.core.MediaContext;
import dev.n0153.app.core.MediaProcessor;
import dev.n0153.app.core.Utils;
import dev.n0153.app.core.exceptions.TextProcessingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Sanitizes text files. The input is decoded and normalized, zero-length characters, URL schemes,
 * script tags and control characters are removed, and HTML special characters are escaped. The
 * result is saved to the output directory as {@code .txt} or in the configured output format.
 * <p>
 * The text is held in the shared {@link TextContext}, and each step reads it from there and stores
 * its result back. The raw input bytes must already be in the context; {@link TextValidator} puts
 * them there during validation.
 * @since 0.2
 */
public class TextProcessor implements MediaProcessor<TextConfig> {
    private final TextConfig config;
    private final TextContext context;
    private final GlobalConfig globalConfig;
    private static final Logger logger = LogManager.getLogger(TextProcessor.class);

    /**
     * Creates a processor bound to the given config, context and global config.
     * @param config the Text plugin's config, supplying sanitization and output settings
     * @param context the per-file context holding the raw input bytes, the text and the output title
     * @param globalConfig the global config, supplying the output path and title mode
     * @since 0.2
     */
    public TextProcessor(TextConfig config, TextContext context, GlobalConfig globalConfig) {
        this.config = config;
        this.context = context;
        this.globalConfig = globalConfig;
    }

    /**
     * Normalizes the text in the context to the configured Unicode form (NFKC by default), then
     * removes the configured zero-length characters. NFKC folds compatibility characters, such as
     * fullwidth letters, into their standard forms, so they can't be used to get past the later
     * steps. It doesn't convert lookalike letters from other alphabets.
     * @since 0.1
     */
    public void normalizeUnicode() {
        String text = Normalizer.normalize(context.getTextContent(), config.getNormalizeForm());
        for (char c : config.getZeroLengthChars()) {
            text = text.replace(String.valueOf(c), "");
        }
        context.setTextContent(text);
    }

    /**
     * Escapes HTML special characters in the context's text: {@code &}, {@code <}, {@code >},
     * {@code "} and {@code '} are replaced with character references. Applies to every format,
     * including JSON. Text that is already escaped gets escaped again.
     * @since 0.1
     */
    public void escapeHTML() {
        String text = context.getTextContent()
                .replaceAll("&", "&amp;")
                .replaceAll("<", "&lt;")
                .replaceAll(">", "&gt;")
                .replaceAll("\"", "&quot;")
                .replaceAll("'", "&#39;");
        context.setTextContent(text);
    }

    /**
     * Removes unwanted patterns from the text in the context, in this order:
     * <ol>
     *   <li>the configured URL schemes, matched literally</li>
     *   <li>{@code <script>} tags and their content, unless the file's format is exempt</li>
     *   <li>characters in the configured control character ranges; the default ranges include
     *       line breaks and tabs</li>
     * </ol>
     * Schemes and script tags are matched case-sensitively in a single pass, and a script tag
     * is only matched if it is on one line.
     * @param osTargetPath path to the input file, used to detect its format when a
     *        script-stripping exemption is set
     * @since 0.1
     */
    public void stripPatterns(Path osTargetPath) {
        String text = context.getTextContent();
        for(String scheme : config.getUrlSchemes()) {
            text = text.replaceAll(Pattern.quote(scheme), "");
        }

        if (config.getSkipScriptStripFor().equals("default")) {
            text = text.replaceAll("<script.*?>.*?</script>", "");
        } else if (config.getSkipScriptStripFor().equals(Utils.getMimeType(osTargetPath))) {
            text = text.replaceAll("<script.*?>.*?</script>", "");
        } else {
            logger.warn("Skipping script stripping");
        }
        StringBuilder strippedText = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char currentCharacter = text.charAt(i);
            if (!config.shouldStripControlCharacter(currentCharacter)) {
                strippedText.append(currentCharacter);
            }
        }
        text = strippedText.toString();
        context.setTextContent(text);
    }

    /**
     * Writes the text in the context to the output directory, using the configured output encoding.
     * By default the file name is the context's title with {@code .txt} appended. When an output
     * format is configured, the title's extension is replaced with that format instead. The title
     * stored in the context is not updated.
     * @throws IOException if the file can't be written
     * @since 0.1
     */
    public void saveTextData() throws IOException {
        Path toFile = globalConfig.getGeneralOutputPath().resolve(context.getTextTitle()+".txt");
        if (Objects.equals(config.getTextDefaultOutputTo(), "default")) {
            Files.writeString(toFile, context.getTextContent(), config.getOutputEncoding());
        } else {
            String baseTitle = context.getTextTitle().split("\\.")[0];
            toFile = globalConfig.getGeneralOutputPath().resolve(baseTitle+"."+config.getTextDefaultOutputTo());
            Files.writeString(toFile, context.getTextContent(), config.getOutputEncoding());
        }
    }

    /**
     * Disarms one text file. Decodes the raw bytes in the context using the configured output
     * encoding, generates an output title, then normalizes, strips and escapes the text. The
     * result is saved unless no-save mode ({@code -dst}) is on.
     * <p>
     * The content comes from the context, not from {@code osTargetPath}, so the file must have
     * been validated first.
     * @param osTargetPath path to the input file, used to detect its format and generate the title
     * @throws TextProcessingException if the result can't be saved
     * @throws NullPointerException if the context holds no raw bytes
     * @since 0.2
     */
    @Override
    public void process(Path osTargetPath) throws TextProcessingException {
        try {
            logger.info("Processing text file: {}", osTargetPath.toString());
            byte[] text = context.getRawBytes();
            context.setTextContent(new String(text, config.getOutputEncoding()));
            context.setTextTitle(Utils.getTitle(
                    osTargetPath,
                    Utils.getMimeType(osTargetPath),
                    globalConfig.getRandomCharactersTitle())
            );

            normalizeUnicode();
            stripPatterns(osTargetPath);
            escapeHTML();
            if (!config.getDontSaveText()) {
                saveTextData();
            }
        } catch (IOException e) {
            throw new TextProcessingException("Failed to save text file", osTargetPath);
        }
    }

    /**
     * Returns the context holding this processor's per-file state.
     * @return this processor's {@link TextContext}
     * @since 0.2
     */
    @Override
    public MediaContext getContext() {
        return context;
    }
}
