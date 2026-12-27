package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.GlobalConfig;
import dev.n0153.app.core.MediaContext;
import dev.n0153.app.core.MediaProcessor;
import dev.n0153.app.core.Utils;
import dev.n0153.app.core.exceptions.VideoProcessingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ws.schild.jave.Encoder;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;
import ws.schild.jave.encode.VideoAttributes;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Re-encodes video files for the Video plugin with JAVE/FFmpeg. Before re-encoding, the
 * input's MIME type, codecs, bitrates, frame rate, dimensions, audio sampling rate and
 * channel count are stored in the {@link VideoContext}, and an output title is generated.
 * Output settings in {@link VideoConfig} override those detected values when set.
 * <p>
 * The dimensions are always kept, since {@link VideoValidator} rejects oversized video. The
 * input must have an audio track. Metadata such as the title, comments and location is
 * currently carried over to the output.
 * <p>
 * Output is written to {@link GlobalConfig#getGeneralOutputPath()}.
 * @since 0.2
 */
public class VideoProcessor implements MediaProcessor<VideoConfig> {
    private final VideoConfig config;
    private final VideoContext context;
    private final GlobalConfig globalConfig;
    private static final Logger logger = LogManager.getLogger(VideoProcessor.class);

    /**
     * Creates a processor bound to the given config, context and global config.
     * @param config the Video plugin's config, supplying output settings and fallbacks
     * @param context the per-file context used to store detected input values and the output title
     * @param globalConfig the global config, supplying the output path and title mode
     * @since 0.2
     */
    public VideoProcessor(VideoConfig config, VideoContext context, GlobalConfig globalConfig) {
        this.config = config;
        this.context = context;
        this.globalConfig = globalConfig;
    }

    /**
     * Re-encodes video with JAVE/FFmpeg into the given container format. The video and audio
     * codecs come from the config, or from the context if the config is set to {@code "default"}.
     * The other settings are chosen as described in
     * {@link #setAttributes(AudioAttributes, VideoAttributes, Path)}. The output is written to
     * the general output path under the context's video title.
     * <p>
     * In no-save mode ({@code -dsv}), the output file is deleted after re-encoding; if that
     * deletion fails, an error is logged and no exception is thrown.
     * <p>
     * The context must already hold the input's details; {@link #process(Path)} stores them.
     * @param osTargetPath path to the input file
     * @param format the FFmpeg output format (e.g. {@code "mp4"}, {@code "matroska"})
     * @throws VideoProcessingException if encoding fails
     * @since 0.1
     */
    public void reEncodeVideo(Path osTargetPath, String format) {
        try {
            logger.info("params codec: {}, detected codec: {}", config.getOutputVideoCodec(), context.getVideoCodec());

            MultimediaObject input = new MultimediaObject(osTargetPath.toFile());
            Path outputPath = globalConfig.getGeneralOutputPath().resolve(context.getVideoTitle());

            VideoAttributes videoAttrs = new VideoAttributes();
            if (Objects.equals(config.getOutputVideoCodec(), "default")) {
                videoAttrs.setCodec(context.getVideoCodec());
            } else {
                videoAttrs.setCodec(config.getOutputVideoCodec());
            }
            AudioAttributes audioAttrs = new AudioAttributes();
            if (Objects.equals(config.getOutputAudioCodec(), "default")) {
                audioAttrs.setCodec(context.getAudioCodec());
            } else {
                audioAttrs.setCodec(config.getOutputAudioCodec());
            }
            EncodingAttributes attrs = setAttributes(audioAttrs, videoAttrs, osTargetPath);
            attrs.setOutputFormat(format);

            logger.info("Video bitrate: {},\n " +
                            "video framerate: {},\n" +
                            "video size: {},\n" +
                            "audio bitrate: {},\n" +
                            "audio samplerate: {},\n"+
                            "video codec detected: {}", context.getVideoBitrate(),
                    context.getVideoFrameRate(),
                    context.getVideoSize(), context.getAudioBitrate(),
                    context.getAudioSamplingRate(), context.getVideoCodec());
            Encoder encoder = new Encoder();
            encoder.encode(input, outputPath.toFile(), attrs);
            if (config.getDontSaveVideo()) {
                try {
                    Utils.fileDispose(globalConfig.getGeneralOutputPath().resolve(context.getVideoTitle()));
                } catch (IOException e) {
                    logger.error("failed to delete video file");
                }
            }
            logger.info("re-encoded successfully");

        } catch (EncoderException e) {
            throw new VideoProcessingException("Failed to process video", osTargetPath, e);
        }
    }

    /**
     * Builds the JAVE encoding attributes for the output. Each value uses the configured output
     * value if it is greater than {@code 0}, otherwise the detected input value from the context.
     * If the input's bitrate is unknown too, these fallbacks apply:
     * <ul>
     *   <li>Video bitrate: the ceiling from {@link VideoConfig#getMaxVideoBitrate(String)}</li>
     *   <li>Audio bitrate: {@link VideoConfig#getVorbisFallbackBitrate()} for Vorbis, otherwise the
     *       ceiling from {@link VideoConfig#getMaxAudioBitrate(String)}</li>
     * </ul>
     * The ceilings are looked up by detected MIME subtype, which gives {@code 0} for Matroska.
     * The video dimensions always come from the context.
     * @param audioAttrs the audio attributes to fill in; the codec should already be set
     * @param videoAttrs the video attributes to fill in; the codec should already be set
     * @param osTargetPath path to the input file; currently unused
     * @return encoding attributes wrapping {@code audioAttrs} and {@code videoAttrs}
     * @since 0.2
     */
    private EncodingAttributes setAttributes(AudioAttributes audioAttrs, VideoAttributes videoAttrs, Path osTargetPath) {
        int bitrate;
        if (config.getOutputVideoBitrate() > 0) {
            bitrate = config.getOutputVideoBitrate();
        } else if (context.getVideoBitrate() > 0) {
            bitrate = context.getVideoBitrate();
        } else {
            bitrate = config.getMaxVideoBitrate(context.getDetectedMime());
        }
        videoAttrs.setBitRate(bitrate);

        int frameRate = config.getOutputFrameRate() > 0 ? config.getOutputFrameRate() : context.getVideoFrameRate();
        videoAttrs.setFrameRate(frameRate);

        videoAttrs.setSize(context.getVideoSize());

        int audioBitrate;
        if (config.getOutputAudioBitrate() > 0) {
            audioBitrate = config.getOutputAudioBitrate();
        } else if (context.getAudioBitrate() > 0) {
            audioBitrate = context.getAudioBitrate();
        } else if (isVorbisCodec()) {
            audioBitrate = config.getVorbisFallbackBitrate();
        }
        else {
            audioBitrate = config.getMaxAudioBitrate(context.getDetectedMime());
        }
        audioAttrs.setBitRate(audioBitrate);

        int audioChannels = config.getOutputChannels() > 0 ? config.getOutputChannels() : context.getAudioChannels();
        audioAttrs.setChannels(audioChannels);

        int samplingRate = config.getOutputSampleRate() > 0 ? config.getOutputSampleRate() : context.getAudioSamplingRate();
        audioAttrs.setSamplingRate(samplingRate);

        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setVideoAttributes(videoAttrs);
        attrs.setAudioAttributes(audioAttrs);
        return attrs;
    }

    /**
     * Checks whether the input's audio codec, as stored in the context, is Vorbis.
     * @return {@code true} if the codec is {@code "vorbis"} or {@code "libvorbis"}
     * @since 0.2
     */
    private boolean isVorbisCodec() {
        return "libvorbis".equals(context.getAudioCodec()) || "vorbis".equals(context.getAudioCodec());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Stores the input's details in the context: the detected MIME type, a generated output
     * title, the bitrates, frame rate, dimensions, codecs, channel count and audio sampling
     * rate. AV1 video is switched to the codec set by {@link VideoConfig#getSwapAV1()}. Then
     * runs {@link #reEncodeVideo(Path, String)}.
     * <p>
     * A configured output format changes only the title's extension; the video is still encoded
     * into the input's container format.
     * @param osTargetPath path to the input file
     * @throws VideoProcessingException if reading the input's details or re-encoding fails
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the input's MIME type
     *         cannot be detected
     * @throws dev.n0153.app.core.exceptions.CodecDetectionException if a codec cannot be detected
     * @throws NullPointerException if the input has no audio track
     * @since 0.2
     */
    @Override
    public void process(Path osTargetPath) throws VideoProcessingException {
        context.setDetectedMime(Utils.getMimeType(osTargetPath));
        String format;
        try {
            format = config.getFormatFromMime(context.getDetectedMime());
            if (Objects.equals(config.getDefaultOutputTo(), "default")) {
                context.setVideoTitle(Utils.getTitle(osTargetPath,
                        config.getFormatFromMime(context.getDetectedMime()), globalConfig.getRandomCharactersTitle()));
            } else {
                context.setVideoTitle(Utils.getTitle(
                        osTargetPath,
                        config.getDefaultOutputTo(),
                        globalConfig.getRandomCharactersTitle()));
            }

            context.setVideoBitrate(VideoUtils.getBitrate(osTargetPath, "video"));
            context.setVideoFrameRate(VideoUtils.getVideoFrameRate(osTargetPath));
            context.setVideoSize(VideoUtils.getVideoDimensions(osTargetPath));
            context.setVideoCodec(VideoUtils.getVideoCodec(osTargetPath, config.getSwapAV1()));
            context.setAudioCodec(VideoUtils.getCodec(osTargetPath, "audio"));
            context.setAudioChannels(VideoUtils.getAudioChannels(osTargetPath));

            context.setAudioBitrate(VideoUtils.getBitrate(osTargetPath, "audio"));
            context.setAudioSamplingRate(VideoUtils.getSamplingRate(osTargetPath));

            reEncodeVideo(osTargetPath, format);
        } catch (IOException | EncoderException e) {
            throw new VideoProcessingException("Video Processor: failed to detect mime", osTargetPath);
        }
    }

    /**
     * {@inheritDoc}
     * @return this processor's {@link VideoContext}
     * @since 0.2
     */
    @Override
    public MediaContext getContext() {
        return context;
    }
}
