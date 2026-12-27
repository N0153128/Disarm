package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.exceptions.CodecDetectionException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.MultimediaInfo;
import ws.schild.jave.info.VideoSize;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Static video helpers for the Video plugin: reading media details through JAVE/FFmpeg
 * (dimensions, frame rate, duration, codecs, bitrates, audio sampling rate and channels).
 * <p>
 * Every call opens the file again and runs FFmpeg to read its details. The audio methods
 * require an audio track.
 * @since 0.2
 */
public class VideoUtils {
    private static final Logger logger = LogManager.getLogger(VideoUtils.class);

    /**
     * Returns the dimensions of a video file.
     * @param osTargetPath path to the input file
     * @return the width and height, in pixels
     * @throws EncoderException if the file's details can't be read
     * @throws NullPointerException if the file has no video track
     * @since 0.1
     */
    public static VideoSize getVideoDimensions(Path osTargetPath) throws EncoderException {
        MultimediaObject source = new MultimediaObject(osTargetPath.toFile());
        return source.getInfo().getVideo().getSize();
    }

    /**
     * Returns the frame rate of a video file, with any fraction dropped (29.97 becomes 29).
     * @param osTargetPath path to the input file
     * @return the frame rate, in frames per second
     * @throws EncoderException if the file's details can't be read
     * @throws NullPointerException if the file has no video track
     * @since 0.1
     */
    public static int getVideoFrameRate(Path osTargetPath) throws EncoderException {
        MultimediaObject source = new MultimediaObject(osTargetPath.toFile());
        return (int) source.getInfo().getVideo().getFrameRate();
    }

    /**
     * Returns the codec to encode a video with: the input's own codec, or a replacement if the
     * input is AV1. Only the first word of the name FFmpeg reports is used. A warning is
     * logged if AV1 is kept.
     * @param osTargetPath path to the input file
     * @param swapAV1 the codec to use in place of AV1, or {@code "av1"} to keep it
     * @return the video codec name
     * @throws CodecDetectionException if the file's details can't be read
     * @throws NullPointerException if the file has no video track
     * @since 0.2
     */
    public static String getVideoCodec(Path osTargetPath, String swapAV1) throws CodecDetectionException {
        try {
            MultimediaObject media = new MultimediaObject(osTargetPath.toFile());
            MultimediaInfo mediaInfo = media.getInfo();
            String codec = "";
            codec = mediaInfo.getVideo().getDecoder();
            if (codec.contains(" ")) {
                codec = codec.split(" ")[0];
            }
            if ("av1".equals(codec)) {
                codec = swapAV1;
                if ("av1".equals(swapAV1)) {
                    logger.warn("Using AV1 as default output codec");
                }
            }
            return codec;
        } catch (EncoderException e) {
            throw new CodecDetectionException("Failed to detect codec", osTargetPath, e);
        }
    }

    /**
     * Returns the duration of a media file.
     * @param osTargetPath path to the input file
     * @return the duration, in milliseconds
     * @throws CodecDetectionException if the file's details can't be read
     * @since 0.1
     */
    public static long getTrackLength(Path osTargetPath) {
        try {
            File file = osTargetPath.toFile();
            MultimediaObject media = new MultimediaObject(file);
            MultimediaInfo mediaInfo = media.getInfo();
            return mediaInfo.getDuration();

        } catch (EncoderException e) {
            throw new CodecDetectionException("Incorrect input format for track length", osTargetPath);
        }
    }

    /**
     * Returns the bitrate of a video file's audio or video track. If the video bitrate isn't
     * reported, it is estimated with {@link #calcVideoBitRate(Path)}.
     * @param osTargetPath path to the input file
     * @param mediaType the track to read: {@code "audio"} or {@code "video"}
     * @return the bitrate in bits per second, or {@code -1} if the audio bitrate is unknown or
     *         {@code mediaType} is any other value
     * @throws EncoderException if the file's details can't be read
     * @throws IOException if the video bitrate has to be estimated and that fails
     * @throws NullPointerException if the file has no track of the requested type
     * @since 0.1
     */
    public static int getBitrate(Path osTargetPath, String mediaType) throws EncoderException, IOException {
        MultimediaObject input = new MultimediaObject(osTargetPath.toFile());
        int bitrate = -1;
        if (Objects.equals(mediaType, "audio")) {
            bitrate = input.getInfo().getAudio().getBitRate();
        } else if (Objects.equals(mediaType, "video")) {
            bitrate = input.getInfo().getVideo().getBitRate();
            if (bitrate <= 0) {
                bitrate = calcVideoBitRate(osTargetPath);
            }
        }
        return bitrate;
    }

    /**
     * Estimates a video's bitrate from its file size and duration, for files that don't report
     * one. The whole file is counted, including audio, and the duration is rounded down to
     * whole seconds, so the result is usually higher than the real video bitrate.
     * @param osTargetPath path to the input file
     * @return the estimated bitrate, in bits per second
     * @throws IOException if the video is shorter than one second, or its size can't be read
     * @throws EncoderException if the file's details can't be read
     * @throws ArithmeticException if the result doesn't fit in an {@code int}
     * @since 0.1
     */
    public static int calcVideoBitRate(Path osTargetPath) throws IOException, EncoderException {
        long fileSizeBytes = Files.size(osTargetPath);
        MultimediaObject source = new MultimediaObject(osTargetPath.toFile());
        long durationMs = source.getInfo().getDuration();
        if (durationMs < 1000) {
            throw new IOException("video is too short");
        }
        long durationSeconds = durationMs / 1000;
        return Math.toIntExact((fileSizeBytes * 8) / durationSeconds);
    }

    /**
     * Returns the sampling rate of a video file's audio track.
     * @param osTargetPath path to the input file
     * @return the sampling rate in Hz, as reported by JAVE
     * @throws EncoderException if the file's details can't be read
     * @throws NullPointerException if the file has no audio track
     * @since 0.1
     */
    public static int getSamplingRate(Path osTargetPath) throws EncoderException {
        MultimediaObject input = new MultimediaObject(osTargetPath.toFile());
        return input.getInfo().getAudio().getSamplingRate();
    }

    /**
     * Returns the codec of a video file's audio or video track. Only the first word of the name
     * FFmpeg reports is used. Two codecs are renamed: Vorbis is returned as
     * {@code "libvorbis"}, and AV1 as {@code "vp8"}. Use {@link #getVideoCodec(Path, String)}
     * to choose the AV1 replacement.
     * @param osTargetPath path to the input file
     * @param mediaType the track to read: {@code "audio"} or {@code "video"}
     * @return the codec name, or an empty string if {@code mediaType} is any other non-empty value
     * @throws CodecDetectionException if {@code mediaType} is empty, or the file's details can't be read
     * @throws NullPointerException if {@code mediaType} is {@code null}, or the file has no
     *         track of the requested type
     * @since 0.1
     */
    public static String getCodec(Path osTargetPath, String mediaType) throws CodecDetectionException {
        try {
            MultimediaObject media = new MultimediaObject(osTargetPath.toFile());
            MultimediaInfo mediaInfo = media.getInfo();
            String codec = "";
            if (mediaType.isEmpty()) {
                throw new CodecDetectionException("mediaType is empty", osTargetPath);
            }
            if (Objects.equals(mediaType, "audio")) {
                codec = mediaInfo.getAudio().getDecoder();
            } else if (Objects.equals(mediaType, "video")) {
                codec = mediaInfo.getVideo().getDecoder();
            }
            if (codec.contains(" ")) {
                codec = codec.split(" ")[0];
            }
            if ("vorbis".equals(codec)) {
                codec = "libvorbis";
            }
            if ("av1".equals(codec)) {
                codec = "vp8";
            }
            return codec;
        } catch (EncoderException e) {
            throw new CodecDetectionException("Failed to detect codec", osTargetPath, e);
        }
    }

    /**
     * Returns the number of channels in a video file's audio track.
     * @param osTargetPath path to the input file
     * @return the number of channels, as reported by JAVE
     * @throws EncoderException if the file's details can't be read
     * @throws NullPointerException if the file has no audio track
     * @since 0.1
     */
    public static int getAudioChannels(Path osTargetPath) throws EncoderException {
        MultimediaObject source = new MultimediaObject(osTargetPath.toFile());
        return source.getInfo().getAudio().getChannels();
    }

}
