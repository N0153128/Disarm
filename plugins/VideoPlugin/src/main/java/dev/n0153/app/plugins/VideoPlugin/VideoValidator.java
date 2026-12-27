package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.MediaValidator;
import dev.n0153.app.core.Utils;
import dev.n0153.app.core.exceptions.MimeTypeDetectionException;
import dev.n0153.app.core.exceptions.ValidationException;
import ws.schild.jave.EncoderException;
import ws.schild.jave.info.VideoSize;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Video-specific validation for the Video plugin. It runs after
 * {@link dev.n0153.app.core.GlobalValidator} and before {@link VideoProcessor}. Each input file is
 * checked against the ceilings and allowlists in {@link VideoConfig}: video and audio bitrate,
 * audio sampling rate, frame rate, dimensions, video and audio codec, duration and file size.
 * Media details are read through JAVE/FFmpeg via {@link VideoUtils}.
 * <p>
 * Before {@link #validate(Path)} is called, a config and context must be bound with
 * {@link #createMeta(VideoConfig, VideoContext)}. {@link VideoPlugin#getValidator} does this.
 * <p>
 * Methods that take a format expect a format name used by {@link VideoConfig}: {@code "mp4"},
 * {@code "matroska"}, {@code "webm"} or {@code "mov"}.
 * @since 0.2
 */
public class VideoValidator implements MediaValidator {
    private VideoConfig config;
    private VideoContext context;

    /**
     * Binds the config and context this validator checks against. Replaces any previously bound pair.
     * @param config the Video plugin's config, supplying validation ceilings and codec allowlists
     * @param context the per-file video context; required by {@link #checkMeta()}, but otherwise unused
     * @since 0.2
     */
    public void createMeta(VideoConfig config, VideoContext context) {
        this.config = config;
        this.context = context;
    }

    /**
     * Checks whether a config and a context have been bound.
     * @return {@code true} if both have been bound via {@link #createMeta(VideoConfig, VideoContext)}
     * @since 0.2
     */
    public boolean checkMeta() {
        return this.config != null && this.context != null;
    }

    /**
     * Checks a video bitrate against the ceiling for its format. An unknown bitrate
     * ({@code -1}) passes.
     * @param format the format name
     * @param bitrate the video bitrate, in bits per second
     * @return {@code true} if the bitrate is within the ceiling; {@code false} if not, if it is
     *         below {@code -1}, or if {@code format} is {@code null}
     * @since 0.1
     */
    public boolean checkVideoBitrate(String format, int bitrate) {
        if (bitrate < -1) {
            return false;
        }
        if (format == null) {
            return false;
        }
        return bitrate <= config.getMaxVideoBitrate(format);
    }

    /**
     * Checks an audio bitrate against the ceiling for its video format. An unknown bitrate
     * ({@code -1}) passes.
     * @param format the format name
     * @param bitrate the audio bitrate, in bits per second
     * @return {@code true} if the bitrate is within the ceiling; {@code false} if not, if it is
     *         below {@code -1}, or if {@code format} is {@code null}
     * @since 0.1
     */
    public boolean checkAudioBitrateForVideo(String format, int bitrate) {
        if (bitrate < -1) {
            return false;
        }
        if (format == null) {
            return false;
        }
        return bitrate <= config.getMaxAudioBitrate(format);
    }

    /**
     * Checks an audio sampling rate against the ceiling for its video format. An unknown
     * sampling rate ({@code -1}) passes.
     * @param format the format name
     * @param samplingRate the sampling rate, in Hz
     * @return {@code true} if the sampling rate is within the ceiling; {@code false} if not, if it
     *         is zero or below {@code -1}, or if {@code format} is {@code null}
     * @since 0.1
     */
    public boolean checkAudioSampleRateForVideo(String format, int samplingRate) {
        if (samplingRate < -1) {
            return false;
        }
        if (samplingRate == 0) {
            return false;
        }
        if (format == null) {
            return false;
        }
        return samplingRate <= config.getMaxSampleRate(format);
    }

    /**
     * Checks whether a video codec is on the allowlist for a format.
     * @param format the format name
     * @param codec the video codec name
     * @return {@code true} if the codec is allowed; {@code false} if not, if the format is
     *         unknown, or if either argument is {@code null}
     * @since 0.1
     */
    public boolean checkVideoCodecWhiteList(String format, String codec) {
        if (format == null) {
            return false;
        }
        if (codec == null) {
            return false;
        }
        return config.isVideoCodecAllowedFor(format, codec);
    }

    /**
     * Checks whether an audio codec is on the allowlist for a video format.
     * @param format the format name
     * @param codec the audio codec name
     * @return {@code true} if the codec is allowed; {@code false} if not, if the format is
     *         unknown, or if either argument is {@code null}
     * @since 0.1
     */
    public boolean checkAudioCodecWhiteListForVideo(String format, String codec) {
        if (format == null) {
            return false;
        }
        if (codec == null) {
            return false;
        }
        return config.isAudioCodecAllowedFor(format, codec);
    }

    /**
     * Checks that a video's duration doesn't exceed {@link VideoConfig#getMaxVideoDuration()}.
     * @param osTargetPath path to the input file
     * @return {@code true} if the duration is within the limit
     * @throws dev.n0153.app.core.exceptions.CodecDetectionException if the duration can't be read
     * @since 0.1
     */
    public boolean validateVideoDuration(Path osTargetPath) {
        long videoDuration = VideoUtils.getTrackLength(osTargetPath);
        return videoDuration <= config.getMaxVideoDuration();
    }

    /**
     * Checks a file's size against {@link VideoConfig#getMaxFileSize(String)} for its detected
     * format. This ceiling is separate from the one used by {@link #validateFileSize(Path)}.
     * @param osTargetPath path to the input file
     * @return {@code true} if the file size is within the ceiling
     * @throws ValidationException if the file's format cannot be detected
     * @throws IllegalArgumentException if the detected format is not a supported video format
     * @since 0.1
     */
    public boolean ensureSizeLimit(Path osTargetPath) {
        long size = Utils.getSize(osTargetPath);
        try {
            return size <= config.getMaxFileSize(config.getFormatFromMime(Utils.getMimeType(osTargetPath)));
        } catch (MimeTypeDetectionException e) {
            throw new ValidationException("Failed to detect mime type");
        }
    }

    /**
     * Checks a frame rate against {@link VideoConfig#getMaxVideoFrameRate()}.
     * @param frameRate the frame rate, in frames per second
     * @return {@code true} if the frame rate is greater than zero and within the ceiling
     * @since 0.2
     */
    public boolean checkFrameRate(int frameRate) {
        if (frameRate <= 0) {
            return false;
        }
        return frameRate <= config.getMaxVideoFrameRate();
    }

    /**
     * Checks video dimensions against {@link VideoConfig#getMaxVideoWidth()} and
     * {@link VideoConfig#getMaxVideoHeight()}. Width and height are checked separately, so with
     * the default limits (1920×1080) a portrait 1080×1920 video is rejected.
     * @param size the width and height, in pixels
     * @return {@code true} if both dimensions are greater than zero and within their limits
     * @since 0.2
     */
    public boolean checkVideoDimensions(VideoSize size) {
        if (size.getWidth() <= 0) {
            return false;
        }
        if (size.getHeight() <= 0) {
            return false;
        }
        if (size.getWidth() > config.getMaxVideoWidth()) {
            return false;
        }
        return size.getHeight() <= config.getMaxVideoHeight();
    }

    /**
     * {@inheritDoc}
     * The file's format is detected from its signature, and its size is checked against that
     * format's ceiling: {@link VideoConfig#getMp4SizeLimit()},
     * {@link VideoConfig#getMatroskaSizeLimit()}, {@link VideoConfig#getWebmSizeLimit()} or
     * {@link VideoConfig#getMovSizeLimit()}.
     * @param osTargetPath path to the input file
     * @return {@code true} if the file size is within its format's ceiling
     * @throws dev.n0153.app.core.exceptions.MimeTypeDetectionException if the file's format cannot be detected
     * @throws NullPointerException if the detected format is not a supported video format
     * @since 0.2
     */
    @Override
    public boolean validateFileSize(Path osTargetPath) {
        String mime = config.getFormatFromMime(Utils.getMimeType(osTargetPath));
        int size = (int) Utils.getSize(osTargetPath);
        if (size > config.maxFileSizeInBytes(mime)) {
            return false;
        }
        if (mime.equals("mp4") && size > config.getMp4SizeLimit()) {
            return false;
        } else if (mime.equals("matroska") && size > config.getMatroskaSizeLimit()) {
            return false;
        } else if (mime.equals("webm") && size > config.getWebmSizeLimit()) {
            return false;
        } else if (mime.equals("mov") && size > config.getMovSizeLimit()) {
            return false;
        }
        return true;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Checks run in this order: audio bitrate, video bitrate, audio sampling rate, frame rate,
     * dimensions, video codec, audio codec, duration, then both file size ceilings. Validation
     * stops at the first failure.
     * @param osTargetPath path to the input file
     * @return {@code true} if all checks pass; a failed check throws rather than returning {@code false}
     * @throws ValidationException if the file's format cannot be detected, any check fails, no
     *         context is bound, or the bitrates, sampling rate, frame rate or dimensions can't be read
     * @throws dev.n0153.app.core.exceptions.CodecDetectionException if a codec or the duration can't be read
     * @throws NullPointerException if no config is bound, or the file has no audio track
     * @since 0.2
     */
    @Override
    public boolean validate(Path osTargetPath) {
        String mime;
        String format;
        try {
            mime = Utils.getMimeType(osTargetPath);
            format = config.getFormatFromMime(mime);
        } catch (MimeTypeDetectionException e) {
            throw new ValidationException("Video validator: failed to detect mime type");
        }
        if (!checkMeta()) {
            throw new ValidationException("Video Validator: meta is empty");
        }
        try {
            if (!checkAudioBitrateForVideo(format, VideoUtils.getBitrate(osTargetPath, "audio"))) {
                throw new ValidationException("Video Validator: Audio bitrate validation failed");
            }
            if (!checkVideoBitrate(format, VideoUtils.getBitrate(osTargetPath, "video"))) {
                throw new ValidationException("Video Validator: Video bitrate validation failed");
            }
            if (!checkAudioSampleRateForVideo(format, VideoUtils.getSamplingRate(osTargetPath))) {
                throw new ValidationException("Video Validator: Audio sampling rate validation failed");
            }
            if (!checkFrameRate(VideoUtils.getVideoFrameRate(osTargetPath))) {
                throw new ValidationException("Video Validator: Video frame rate validation failed");
            }
            if (!checkVideoDimensions(VideoUtils.getVideoDimensions(osTargetPath))) {
                throw new ValidationException("Video Validator: Video dimensions validation failed");
            }
        } catch (EncoderException | IOException e) {
            throw new ValidationException("Failed to detect bitrate");
        }
        if (!checkVideoCodecWhiteList(format, VideoUtils.getCodec(osTargetPath, "video"))) {
            throw new ValidationException("Video Validator: Video codec validation failed");
        }
        if (!checkAudioCodecWhiteListForVideo(format, VideoUtils.getCodec(osTargetPath, "audio"))) {
            throw new ValidationException("Video Validator: Audio codec validation failed");
        }
        if (!validateVideoDuration(osTargetPath)) {
            throw new ValidationException("Video Validator: Video duration validation failed");
        }
        if (!ensureSizeLimit(osTargetPath)) {
            throw new ValidationException("Video Validator: format size validation failed");
        }
        if (!validateFileSize(osTargetPath)) {
            throw new ValidationException("Video Validator: Video file size validation failed");
        }
        return true;
    }
}
