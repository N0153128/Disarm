package dev.n0153.app.plugins.TextPlugin;

import dev.n0153.app.core.DisarmCLI;
import dev.n0153.app.core.PluginRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;


/**
 * PicoCLI options for the Text plugin. Main adds this class as a mixin to
 * {@link DisarmCLI} only when an input file is detected as text. Each option
 * that is set overrides or extends the matching value in this plugin's {@link TextConfig}.
 * <p>
 * Covers the output encoding and format, Unicode normalization form, the characters
 * and URL schemes to strip (control character ranges, zero-length characters, URL
 * schemes), a script-stripping exemption for a single format, file size limits
 * (overall and per format: TXT, LOG, JSON), and a benchmark-only no-save mode.
 * <p>
 * {@code -ccr}, {@code -us} and {@code -zlc} add to the values already in the config
 * rather than replacing them, so the default stripping rules always stay in place.
 * <p>
 * Numeric options apply only when greater than {@code 0}, and boolean options
 * only when passed, so options that aren't given leave the config defaults unchanged.
 * @since 0.2
 */
@Command(name = "text", description = "Text Processing Plugin.")
public class TextCLI  implements Runnable {
    private static final Logger logger = LogManager.getLogger(TextCLI.class);

    private final TextConfig config = new TextConfig();
    private final PluginRegistry registry;

    /**
     * Creates the Text CLI with a fresh {@link TextConfig} and registers that
     * config under the {@code "text"} file type, so the registry holds a default
     * config before any options are applied.
     * @param registry the plugin registry that holds the Text plugin's config
     * @since 0.2
     */
    public TextCLI(PluginRegistry registry) {
        this.registry = registry;
        registry.updateConfig("text", config);
    }

    /**
     * The parent {@link DisarmCLI} command, injected by PicoCLI.
     * @since 0.2
     */
    @CommandLine.ParentCommand
    DisarmCLI inputPath;

    @CommandLine.Option(names = {"-mts", "--max-text-size"}, description =
            """
                    Changes text file size limit.
                    Accepts bytes as integers.
                    Example for 10MB: -mts 10000000""")
    private int textSize;

    @CommandLine.Option(names = {"-oe", "--output-encoding"}, description =
            """
                    Changes output encoding, defaults to UTF-8.
                    Accepts one of the supported values: UTF-16, US_ASCII, UTF-16BE, UTF-16LE and ISO_8859_1.
                    Example: -oe UTF-16BE""")
    private String outputEncoding;

    @CommandLine.Option(names = {"-nf", "--normalize-form"}, description =
            """
                    Changes text normalization form, defaults to NFKC.
                    Accepts one of the supported values: NFKC, NFC, NFD, NFKD.
                    Example: -nf NFD""")
    private String normalizeForm;

    @CommandLine.Option(names = {"-dst", "--dont-save-text"}, description =
            """
                    Executes an entire text disarming cycle for benchmarking purposes.
                    Resulting file will not be saved to disk.
                    Similar to -dr, but text-specific and skips the write entirely.
                    Example: -dst""")
    private boolean dontSaveText;

    @CommandLine.Option(names = {"-tof", "--text-output-format"}, description =
            """
                    Changes output file's format, accepts one of supported formats: json, log, txt.
                    WARNING: certain format combinations will fail to save.
                    Example: -tof json""")
    private String textOutputFormat;

    @CommandLine.Option(names = {"-sssf", "--skip-script-strip-for"}, description =
            """
                    Disable script tag stripping from one of the supported text formats.
                    WARNING! using this flag may pose a security risk. It should be used only for legitimate
                    source code files that contain script tags.
                    Script stripping is enabled by default and advised to lease as is.
                    Example: -sssf json""")
    private String skipScriptStripFor;

    @CommandLine.Option(names = {"-ccr", "--control-characters-range"}, description =
            """
                    Add an additional range of characters to trim whiles disarming text.
                    Default ranges are: 0x0000 to 0x001F and 0x007F to 0x009F.
                    Accepts the following format: rangeStart:rangeEnd, where rangeStart and rangeEnd are
                    hexadecimal integer literals.
                    Example: -ccr 0x0000:0x001F""")
    private String controlCharactersRanges;

    @CommandLine.Option(names = {"-us", "--url-schemes"}, description =
            """
                    Add an additional keyword to trim whiles disarming text file.
                    Default schemes to trim: "javascript:", "vbscript:", "data:"
                    Accepts the following format: scheme,scheme,scheme.
                    Example: -us vbscript:,livescript:,mocha:""")
    private String urlSchemes;

    @CommandLine.Option(names = {"-zlc", "--zero-length-chars"}, description =
            """
                    Add an additional zero-length-char to trim whiles disarming text file.
                    Defaults to U+200B, U+200D, U+FEFF.
                    Accepts comma-separated hexadecimal code points.
                    Example: -zlc 0x200C,0x2060""")
    private String zeroLengthChars;

    @CommandLine.Option(names = {"-txtpfs", "--txt-file-size"}, description =
            """
                    Changes file size ceiling specifically for txt text.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -txtpfs 3000000""")
    private int txtFileSize;

    @CommandLine.Option(names = {"-logpfs", "--log-file-size"}, description =
            """
                    Changes file size ceiling specifically for log text.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -logpfs 3000000""")
    private int logFileSize;

    @CommandLine.Option(names = {"-jsonpfs", "--json-file-size"}, description =
            """
                    Changes file size ceiling specifically for json text.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -jsonpfs 3000000""")
    private int jsonFileSize;

    @CommandLine.Option(names = {"-tddt", "--text-dummy-debug-triggered"}, description =
            """
                    text dummy""")
    private boolean textDummyDebugTriggered;

    /**
     * Applies the parsed options to this plugin's {@link TextConfig}, then
     * re-registers that config under the {@code "text"} file type.
     * Options that weren't passed (numeric values of {@code 0} or less, booleans
     * left {@code false}, {@code null} strings) are skipped.
     * <p>
     * Unrecognized {@code -oe} and {@code -nf} values are ignored without an error and
     * leave the current setting unchanged. Both are case-sensitive.
     * <p>
     * {@code -us} and {@code -zlc} values must contain a comma, so a single value needs
     * a trailing one (e.g. {@code -us mocha:,}).
     * @throws IllegalArgumentException if {@code -ccr} has no colon, {@code -us} or
     *         {@code -zlc} has no comma, a character code isn't a valid number, or a
     *         config setter rejects a value, for example an unsupported output format
     *         or a control character range outside {@code 0x0000}–{@code 0xFFFF}
     * @throws ArrayIndexOutOfBoundsException if a {@code -ccr} value is missing its
     *         range end (e.g. {@code 0x0000:})
     * @since 0.2
     */
    @Override
    public void run() {
        if (textSize > 0) {
            this.config.setMaxTextSize(textSize);
        }
        if (Objects.equals(outputEncoding, "UTF-16")) {
            this.config.setOutputEncoding(StandardCharsets.UTF_16);
        }
        if (Objects.equals(outputEncoding, "US_ASCII")) {
            this.config.setOutputEncoding(StandardCharsets.US_ASCII);
        }
        if (Objects.equals(outputEncoding, "UTF-16BE")) {
            this.config.setOutputEncoding(StandardCharsets.UTF_16BE);
        }
        if (Objects.equals(outputEncoding, "UTF-16LE")) {
            this.config.setOutputEncoding(StandardCharsets.UTF_16LE);
        }
        if (Objects.equals(outputEncoding, "ISO_8859_1")) {
            this.config.setOutputEncoding(StandardCharsets.ISO_8859_1);
        }
        if (Objects.equals(normalizeForm, "NFKC")) {
            this.config.setNormalizeForm(Normalizer.Form.NFKC);
        }
        if (Objects.equals(normalizeForm, "NFC")) {
            this.config.setNormalizeForm(Normalizer.Form.NFC);
        }
        if (Objects.equals(normalizeForm, "NFD")) {
            this.config.setNormalizeForm(Normalizer.Form.NFD);
        }
        if (Objects.equals(normalizeForm, "NFKD")) {
            this.config.setNormalizeForm(Normalizer.Form.NFKD);
        }
        if (dontSaveText) {
            this.config.setDontSaveText(true);
        }
        if (textOutputFormat != null) {
            this.config.setTextDefaultOutputTo(textOutputFormat);
        }
        if (skipScriptStripFor != null) {
            this.config.setSkipScriptStripFor(skipScriptStripFor);
        }
        if (controlCharactersRanges != null) {
            if (controlCharactersRanges.contains(":")) {
                int rangeStart = Integer.decode(controlCharactersRanges.split(":")[0]);
                int rangeEnd= Integer.decode(controlCharactersRanges.split(":")[1]);
                List<TextConfig.ControlCharactersRange> ranges =
                        new ArrayList<>(this.config.getControlCharactersRanges());
                ranges.add(new TextConfig.ControlCharactersRange(rangeStart, rangeEnd));
                this.config.setControlCharactersRanges(ranges);
            } else {
                throw new IllegalArgumentException(
                        "An incorrectly formatted string was provided for control characters range"
                );
            }
        }
        if (urlSchemes != null) {
            if (urlSchemes.contains(",")) {
                List<String> schemes = new ArrayList<>(Arrays.asList(this.config.getUrlSchemes()));
                schemes.addAll(Arrays.asList(urlSchemes.split(",")));
                this.config.setUrlSchemes(schemes.toArray(new String[0]));
            } else {
                throw new IllegalArgumentException(
                        "An incorrectly formatted string was provided for url schemes"
                );
            }
        }
        if (zeroLengthChars != null) {
            if (zeroLengthChars.contains(",")) {
                Set<Character> chars = new HashSet<>(this.config.getZeroLengthChars());
                chars.addAll(Arrays.stream(zeroLengthChars.split(","))
                        .map(hex -> (char) Integer.decode(hex).intValue())
                        .collect(Collectors.toSet()));
                this.config.setZeroLengthChars(chars);
            } else {
                throw new IllegalArgumentException(
                        "An incorrectly formatted string was provided for zero length characters"
                );
            }
        }
        if (txtFileSize > 0) {
            this.config.setTxtSizeLimit(txtFileSize);
        }
        if (logFileSize > 0) {
            this.config.setLogSizeLimit(logFileSize);
        }
        if (jsonFileSize > 0) {
            this.config.setJsonSizeLimit(jsonFileSize);
        }
        if (textDummyDebugTriggered) {
            this.config.setTextDummyDebugTriggered(true);
            logger.info("Text dummy debug param triggered");
        }
        registry.updateConfig("text", config);
    }
}
