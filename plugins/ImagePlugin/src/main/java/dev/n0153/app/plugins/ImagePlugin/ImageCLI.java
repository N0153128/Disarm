package dev.n0153.app.plugins.ImagePlugin;

import dev.n0153.app.core.DisarmCLI;
import dev.n0153.app.core.PluginRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.nio.file.Path;

/**
 * PicoCLI options for the Image plugin. Main adds this class as a mixin to
 * {@link DisarmCLI} only when an input file is detected as an image. Each option
 * that is set overrides the matching value in this plugin's {@link ImageConfig}.
 * <p>
 * Covers watermarking (logo path, size limit, maximum dimensions, transparency,
 * corner position, keeping a disarmed copy of the logo), image dimension limits
 * and fixed-value scaling, the output format, file size ceilings per format
 * (PNG, JPEG, WebP), and a benchmark-only no-save mode.
 * <p>
 * Numeric options apply only when greater than {@code 0}, and boolean options
 * only when passed, so options that aren't given leave the config defaults unchanged.
 * @since 0.2
 */
@Command(name = "image", description = "Image Processing Plugin.")
public class ImageCLI implements Runnable {
    private static final Logger logger = LogManager.getLogger(ImageCLI.class);

    private final ImageConfig config = new ImageConfig();
    private final PluginRegistry registry;
    private final ImageContext context;

    /**
     * Creates the Image CLI with a fresh {@link ImageConfig} and registers that
     * config under the {@code "image"} file type, so the registry holds a default
     * config before any options are applied.
     * @param registry the plugin registry to register the config with
     * @param context the runtime context shared with the Image plugin
     * @since 0.2
     */
    public ImageCLI (PluginRegistry registry, ImageContext context) {
        this.registry = registry;
        this.context = context;
        registry.updateConfig("image", config);
    }

    /**
     * The parent {@link DisarmCLI} command, injected by PicoCLI.
     * @since 0.2
     */
    @CommandLine.ParentCommand
    DisarmCLI inputPath;

    @CommandLine.Option(names = {"-l", "--logo"}, description =
            """
                    Apply watermark to specified image file.
                    Accepts path to logo image.
                    Example: resources/logos/logo.png""")
    private Path logo;

    @CommandLine.Option(names = {"-lsz", "--logo-size-limit"}, description =
            """
                    Changes file size limit for logo image file.
                    This is a separate file size limit from the other image files.
                    Accepts bytes as integers.
                    Example for 10MB limit: -lsz 10000000""")
    private int logoSizeLimit;

    @CommandLine.Option(names = {"-kl", "--keep-logo"}, description =
            """
                    Saves logo as a separate, disarmed file after processing.
                    Defaults to false.
                    Example: -kl""")
    private boolean keepLogo;

    @CommandLine.Option(names = {"-dsi", "--dont-save-image"}, description =
            """
                    Executes an entire image disarming cycle for benchmarking purposes.
                    Resulting file will not be saved to disk.
                    Similar to -dr, but image-specific and skips the write entirely.
                    Example: -dsi""")
    private boolean dontSaveImage;

    @CommandLine.Option(names = {"-imw", "--image-max-width"}, description =
            """
                    Changes maximum allowed image width.
                    Accepts pixels as integers, defaults to 512.
                    Example: -imw 1920""")
    private int imageMaxWidth;

    @CommandLine.Option(names = {"-imh", "--image-max-height"}, description =
            """
                    Changes maximum allowed image height.
                    Accepts pixels as integers, defaults to 512.
                    Example: -imh 1080""")
    private int imageMaxHeight;

    @CommandLine.Option(names = {"-lmw", "--logo-max-width"}, description =
            """
                    Changes maximum allowed logo width.
                    Accepts pixels as integers, defaults to 50.
                    Example: -lmw 100""")
    private int logoMaxWidth;

    @CommandLine.Option(names = {"-lmh", "--logo-max-height"}, description =
            """
                    Changes maximum allowed logo height.
                    Accepts pixels as integers, defaults to 50.
                    Example: -lmh 100""")
    private int logoMaxHeight;

    @CommandLine.Option(names = {"-fvs", "--fixed-value-scaling"}, description =
            """
                    Specify fixed value scaling parameters in the following format: WidthxHeight.
                    Example: 1920x1080""")
    private String fixedValueScaling;

    @CommandLine.Option(names = {"-iof", "--image-output-format"}, description =
            """
                    Changes output file's format, accepts one of supported formats: jpeg (jpg), png, webp.
                    WARNING: certain format combinations will fail to save.
                    Example: -iof jpeg""")
    private String imageOutputFormat;

    @CommandLine.Option(names = {"-lt", "--logo-transparency"}, description =
            """
                    Changes transparency value for logo images, accepts values from 0.1 to 1.0.
                    Defaults to 0.5.
                    Example: -lt 0.3""")
    private double logoTransparency;

    @CommandLine.Option(names = {"-lp", "--logo-position"}, description =
            """
                    Specify exactly at which corner of the screen the logo will be displayed.
                    Defaults to random position. Accepts one of four positions:
                    top-left, top-right, bottom-left and bottom-right.
                    Example: -lp bottom-left""")
    private String logoPosition;

    @CommandLine.Option(names = {"-pngfs", "--png-file-size"}, description =
            """
                    Changes file size ceiling specifically for png images.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -pngfs 3000000""")
    private int pngFileSize;

    @CommandLine.Option(names = {"-jpgfs", "--jpg-file-size"}, description =
            """
                    Changes file size ceiling specifically for jpg/jpeg images.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -jpgfs 3000000""")
    private int jpgFileSize;

    @CommandLine.Option(names = {"-webpfs", "--webp-file-size"}, description =
            """
                    Changes file size ceiling specifically for webp images.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -webpfs 3000000""")
    private int webpFileSize;

    @CommandLine.Option(names = {"-iddt", "--image-dummy-debug-triggered"}, description =
            """
                    image dummy""")
    private boolean imageDummyDebugTriggered;

    /**
     * Applies the parsed options to this plugin's {@link ImageConfig}, then
     * re-registers that config under the {@code "image"} file type.
     * Options that weren't passed (numeric values of {@code 0} or less, booleans
     * left {@code false}, {@code null} strings) are skipped.
     * <p>
     * Maximum image dimensions are applied before {@code -fvs}, so a fixed scaling
     * value is checked against the new limits rather than the defaults.
     * @throws IllegalArgumentException if a config setter rejects a value, for
     *         example an unsupported output format, an unknown logo position,
     *         a transparency outside {@code 0.0}–{@code 1.0}, or a fixed scaling
     *         value that exceeds the maximum image dimensions
     * @since 0.2
     */
    @Override
    public void run() {
        if (logoSizeLimit > 0) {
            this.config.setLogoSizeLimit(logoSizeLimit);
        }
        if (keepLogo) {
            this.config.setKeepLogo(true);
        }
        if (dontSaveImage) {
            this.config.setDontSaveImage(true);
        }
        if (imageMaxWidth > 0) {
            this.config.setImgMaxWidth(imageMaxWidth);
        }
        if (imageMaxHeight > 0) {
            this.config.setImgMaxHeight(imageMaxHeight);
        }
        if (logoMaxWidth > 0) {
            this.config.setLogoMaxWidth(logoMaxWidth);
        }
        if (logoMaxHeight > 0) {
            this.config.setLogoMaxHeight(logoMaxHeight);
        }
        if (logo != null) {
            this.config.setPathToLogo(logo);
        }
        if (fixedValueScaling != null) {
            this.config.setFixedValueScaling(fixedValueScaling);
        }
        if (imageOutputFormat != null) {
            this.config.setImageOutputTo(imageOutputFormat);
        }
        if (logoTransparency > 0.0) {
            this.config.setTransparency(logoTransparency);
        }
        if (logoPosition != null) {
            this.config.setLogoPosition(logoPosition);
        }
        if (pngFileSize > 0) {
            this.config.setPngSizeLimit(pngFileSize);
        }
        if (jpgFileSize > 0) {
            this.config.setJpgSizeLimit(jpgFileSize);
        }
        if (webpFileSize > 0) {
            this.config.setWebpSizeLimit(webpFileSize);
        }
        if (imageDummyDebugTriggered) {
            this.config.setImageDummyDebugTriggered(true);
            logger.info("Image dummy debug param triggered");
        }
        registry.updateConfig("image", config);
    }
}