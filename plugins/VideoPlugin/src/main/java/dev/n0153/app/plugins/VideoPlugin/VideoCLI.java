package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.DisarmCLI;
import dev.n0153.app.core.PluginRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import picocli.CommandLine;

/**
 * PicoCLI options for the Video plugin. Main adds this class to {@link DisarmCLI} as
 * both a mixin and the {@code video} subcommand whenever the Video plugin is loaded,
 * whatever the input file types are. Each option that is set overrides the matching
 * value in this plugin's {@link VideoConfig}.
 * <p>
 * Covers validation ceilings (duration, dimensions, frame rate, and file size, video
 * bitrate, audio bitrate and audio sampling rate per format), output settings (video and
 * audio codec, bitrates, frame rate, audio sampling rate, channels, format), the codec
 * that replaces AV1, a fallback bitrate for Vorbis audio, and a benchmark-only mode that
 * deletes the result.
 * <p>
 * Numeric options apply only when greater than {@code 0}, and boolean options
 * only when passed, so options that aren't given leave the config defaults unchanged.
 * @since 0.2
 */
@CommandLine.Command(name = "video", description = "Video Processing Plugin.")
public class VideoCLI implements Runnable {
    private static final Logger logger = LogManager.getLogger(VideoCLI.class);

    private final VideoConfig config = new VideoConfig();
    private final PluginRegistry registry;

    /**
     * Creates the Video CLI with a fresh {@link VideoConfig} and registers that
     * config under the {@code "video"} file type, so the registry holds a default
     * config before any options are applied.
     * @param registry the plugin registry that holds the Video plugin's config
     * @since 0.2
     */
    public VideoCLI(PluginRegistry registry) {
        this.registry = registry;
        registry.updateConfig("video", config);
    }

    /**
     * The parent {@link DisarmCLI} command, injected by PicoCLI.
     * @since 0.2
     */
    @CommandLine.ParentCommand
    DisarmCLI inputPath;

    @CommandLine.Option(names = {"-mvd", "--max-video-duration"}, description =
            """
                    Changes maximum video duration limit in milliseconds.
                    Default limit is set to 5 minutes (300,000).
                    Example: -mvd 600000""")
    private int maxVideoDuration;

    @CommandLine.Option(names = {"-tvb", "--target-video-bitrate"}, description =
            """
                    Changes output video bitrate, accepts an integer.
                    Defaults to 8,000,000.
                    Example: -tvb 10000000""")
    private int targetVideoBitrate;

    @CommandLine.Option(names = {"-tfr", "--target-frame-rate"}, description =
            """
                    Changes output frame rate, accepts an integer.
                    Defaults to 30.
                    Example: -tfr 60""")
    private int targetFrameRate;

    @CommandLine.Option(names = {"-tvc", "--target-video-codec"}, description =
            """
                    Changes output video codec, accepts a string.
                    Defaults to an input video file's codec.
                    Example: -tvc h.264""")
    private String targetVideoCodec;

    @CommandLine.Option(names = {"-tacv", "--target-audio-codec-video"}, description =
            """
                    Changes output audio codec for video, accepts a string.
                    Defaults to an input video file's audio codec.
                    Example: -tacv ac3""")
    private String targetAudioCodec;

    @CommandLine.Option(names = {"-tabrv", "--target-audio-bitrate-video"}, description =
            """
                    Changes output audio bitrate for video, accepts an integer.
                    Defaults to an input video file's audio bitrate.
                    Example: -tabrv 44800""")
    private int targetAudioBitrate;

    @CommandLine.Option(names = {"-tasrv", "--target-audio-sampling-rate-video"}, description =
            """
                    Changes output audio sampling rate for video, accepts an integer.
                    Defaults to an input video file's audio sampling rate.
                    Example: -tasrv 44100""")
    private int targetAudioSamplingRate;

    @CommandLine.Option(names = {"-tac", "--target-audio-channels"}, description =
            """
                    Changes output audio channels for video, accepts an integer.
                    Defaults to an input video file's audio channels.
                    Example: -tac 2""")
    private int targetAudioChannels;

    @CommandLine.Option(names = {"-sav1", "--swap-av1"}, description =
            """
                    Swaps AV1 codec with a more performant VP8. Accepted values: vp8, vp9, av1.
                    Defaults to vp8.
                    Example: -sav1 vp9""")
    private String swapAV1;

    @CommandLine.Option(names = {"-dsv", "--dont-save-video"}, description =
            """
                    Executes an entire video disarming cycle for benchmarking purposes.
                    Resulting file will be deleted immediately after processing.
                    Similar to -dr, but video-specific.
                    Example: -dsv""")
    private boolean dontSaveVideo;

    @CommandLine.Option(names = {"-vof", "--video-output-format"}, description =
            """
                    Changes output file's format, accepts one of supported formats: mp4, mov, mkv (matroska), webm.
                    WARNING: certain container combinations will fail to save.
                    Example: -vof wav""")
    private String videoOutputFormat;

    @CommandLine.Option(names = {"-mvsff", "--max-video-size-for-format"}, description =
            """
                    Changes video file size ceiling for specified supported video format.
                    Accepts the following format: format:size,
                    where size is the amount of bytes expressed as integer.
                    Example: -mvsff mp4:5000000""")
    private String maxVideoSizeForFormat;

    @CommandLine.Option(names = {"-mvbr", "--max-video-bitrate"}, description =
            """
                    Changes video bitrate ceiling for specified supported video format.
                    Accepts the following format: format:bitrate,
                    where bitrate is expressed as integer.
                    Example: -mvbr mp4:10000000""")
    private String maxVideoBitrate;

    @CommandLine.Option(names = {"-mabrfv", "--max-audio-bitrate-for-video"}, description =
            """
                    Changes audio bitrate ceiling for specified supported video format.
                    Accepts the following format: format:bitrate,
                    where bitrate is expressed as integer.
                    Example: -mabrfv mp4:10000000""")
    private String maxAudioBitrateForVideo;

    @CommandLine.Option(names = {"-masr", "--max-audio-sampling-rate"}, description =
            """
                    Changes audio sampling rate ceiling for specified supported video format.
                    Accepts the following format: format:sampling rate,
                    where sampling rate is expressed as integer.
                    Example: -masr mp4:48000""")
    private String maxAudioSamplingRate;

    @CommandLine.Option(names = {"-mvw", "--max-video-width"}, description =
            """
                    Changes maximum width limit for all video files.
                    Defaults to 1920, accepts the amount of pixels as integer.
                    Example: -mvw 1200""")
    private int maxVideoWidth;

    @CommandLine.Option(names = {"-mvh", "--max-video-height"}, description =
            """
                    Changes maximum height limit for all video files.
                    Defaults to 1080, accepts the amount of pixels as integer.
                    Example: -mvh 800""")
    private int maxVideoHeight;

    @CommandLine.Option(names = {"-mvfr", "--max-video-frame-rate"}, description =
            """
                    Changes maximum frame rate limit for all video files.
                    Defaults to 60, accepts an integer.
                    Example: -mvfr 90""")
    private int maxVideoFrameRate;

    @CommandLine.Option(names = {"-mp4fs", "--mp4-file-size"}, description =
            """
                    Changes file size ceiling specifically for mp4 video.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -mp4pfs 3000000""")
    private int mp4FileSize;

    @CommandLine.Option(names = {"-matroskafs", "--matroska-file-size"}, description =
            """
                    Changes file size ceiling specifically for matroska video.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -matroskapfs 3000000""")
    private int matroskaFileSize;

    @CommandLine.Option(names = {"-webmfs", "--webm-file-size"}, description =
            """
                    Changes file size ceiling specifically for webm video.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -webmfs 3000000""")
    private int webmFileSize;

    @CommandLine.Option(names = {"-movfs", "--mov-file-size"}, description =
            """
                    Changes file size ceiling specifically for mov video.
                    Accepts bytes as integers.
                    Example for 3MB ceiling: -movfs 3000000""")
    private int movFileSize;

    @CommandLine.Option(names = {"-vfbbr", "--vorbis-fallback-bitrate"}, description =
            """
                    Changes output audio bitrate for Vorbis codec if bitrate cannot be determined from the source.
                    Accepts kbps as integers.
                    Example for 320kbps: -vfbbr 320000""")
    private int vorbisFallbackBitrate;

    @CommandLine.Option(names = {"-vddt", "--video-dummy-debug-triggered"}, description =
            """
                   video dummy""")
    private boolean videoDummyDebugTriggered;

    /**
     * Applies the parsed options to this plugin's {@link VideoConfig}, then
     * re-registers that config under the {@code "video"} file type.
     * Options that weren't passed (numeric values of {@code 0} or less, booleans
     * left {@code false}, {@code null} strings) are skipped. Empty {@code -tvc} and
     * {@code -tacv} values are skipped too.
     * <p>
     * {@code -mvsff}, {@code -mvbr}, {@code -mabrfv} and {@code -masr} take a
     * {@code format:value} pair and set the ceiling for that format only. The format is
     * case-insensitive and must be {@code mp4}, {@code matroska}, {@code webm} or
     * {@code mov}; any other format is ignored without an error.
     * <p>
     * {@code -mvsff} and the per-format size options ({@code -mp4fs}, {@code -matroskafs},
     * {@code -webmfs}, {@code -movfs}) set separate ceilings that are both enforced, so the
     * lower one applies.
     * <p>
     * Codec names passed to {@code -tvc} and {@code -tacv} are not checked here. An
     * unsupported codec only fails during encoding.
     * @throws IllegalArgumentException if a {@code format:value} pair is malformed, or a config
     *         setter rejects a value, for example an unsupported output format or AV1
     *         replacement codec, or a Vorbis fallback bitrate above 500,000
     * @since 0.2
     */
    @Override
    public void run() {
        if (maxVideoDuration > 0) {
            this.config.setMaxVideoDuration(maxVideoDuration);
        }
        if (targetVideoBitrate > 0) {
            this.config.setOutputVideoBitrate(targetVideoBitrate);
        }
        if (targetFrameRate > 0) {
            this.config.setOutputFrameRate(targetFrameRate);
        }
        if (targetVideoCodec != null && !targetVideoCodec.isEmpty()) {
            this.config.setOutputVideoCodec(targetVideoCodec);
        }
        if (targetAudioCodec != null && !targetAudioCodec.isEmpty()) {
            this.config.setOutputAudioCodec(targetAudioCodec);
        }
        if (swapAV1 != null) {
            this.config.setSwapAV1(swapAV1);
        }
        if (dontSaveVideo) {
            this.config.setDontSaveVideo(true);
        }
        if (videoOutputFormat != null) {
            this.config.setDefaultOutputTo(videoOutputFormat);
        }
        if (maxVideoSizeForFormat != null) {
            if (maxVideoSizeForFormat.contains(":")) {
                try {
                    String format = maxVideoSizeForFormat.toLowerCase().split(":")[0];
                    int size = Integer.parseInt(maxVideoSizeForFormat.toLowerCase().split(":")[1]);
                    this.config.setMaxFileSize(format, size);
                } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
                    throw new IllegalArgumentException("Provided param was incorrectly formatted.");
                }

            } else {
                throw new IllegalArgumentException("Provided param was incorrectly formatted.");
            }
        }
        if (maxVideoBitrate != null) {
            if (maxVideoBitrate.contains(":")) {
                try {
                    String format = maxVideoBitrate.toLowerCase().split(":")[0];
                    int bitrate = Integer.parseInt(maxVideoBitrate.toLowerCase().split(":")[1]);
                    this.config.setMaxVideoBitrate(format, bitrate);
                } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
                    throw new IllegalArgumentException("Provided param was incorrectly formatted.");
                }
            } else {
                throw new IllegalArgumentException("Provided param was incorrectly formatted.");
            }

        }
        if (maxAudioBitrateForVideo != null) {
            if (maxAudioBitrateForVideo.contains(":")) {
                try {
                    String format = maxAudioBitrateForVideo.toLowerCase().split(":")[0];
                    int bitrate = Integer.parseInt(maxAudioBitrateForVideo.toLowerCase().split(":")[1]);
                    this.config.setMaxAudioBitrate(format, bitrate);
                } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
                    throw new IllegalArgumentException("Provided param was incorrectly formatted.");
                }
            } else {
                throw new IllegalArgumentException("Provided param was incorrectly formatted.");
            }
        }
        if (maxAudioSamplingRate != null) {
            if (maxAudioSamplingRate.contains(":")) {
                try {
                    String format = maxAudioSamplingRate.toLowerCase().split(":")[0];
                    int samplingRate = Integer.parseInt(maxAudioSamplingRate.toLowerCase().split(":")[1]);
                    this.config.setMaxSampleRate(format, samplingRate);
                } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
                    throw new IllegalArgumentException("Provided param was incorrectly formatted.");
                }
            } else {
                throw new IllegalArgumentException("Provided param was incorrectly formatted.");
            }
        }
        if (maxVideoWidth > 0) {
            this.config.setMaxVideoWidth(maxVideoWidth);
        }
        if (maxVideoHeight > 0) {
            this.config.setMaxVideoHeight(maxVideoHeight);
        }
        if (maxVideoFrameRate > 0) {
            this.config.setMaxVideoFrameRate(maxVideoFrameRate);
        }
        if (targetAudioBitrate > 0) {
            this.config.setOutputAudioBitrate(targetAudioBitrate);
        }
        if (targetAudioSamplingRate > 0) {
            this.config.setOutputSampleRate(targetAudioSamplingRate);
        }
        if (targetAudioChannels > 0) {
            this.config.setOutputChannels(targetAudioChannels);
        }
        if (mp4FileSize > 0) {
            this.config.setMp4SizeLimit(mp4FileSize);
        }
        if (matroskaFileSize > 0) {
            this.config.setMatroskaSizeLimit(matroskaFileSize);
        }
        if (webmFileSize > 0) {
            this.config.setWebmSizeLimit(webmFileSize);
        }
        if (movFileSize > 0) {
            this.config.setMovSizeLimit(movFileSize);
        }
        if (vorbisFallbackBitrate > 0) {
            this.config.setVorbisFallbackBitrate(vorbisFallbackBitrate);
        }
        if (videoDummyDebugTriggered) {
            this.config.setVideoDummyDebugTriggered(true);
            logger.info("Video dummy debug param triggered");
        }
        registry.updateConfig("video", config);
    }
}
