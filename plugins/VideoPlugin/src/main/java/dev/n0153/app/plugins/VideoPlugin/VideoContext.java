package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.MediaContext;
import ws.schild.jave.info.VideoSize;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-file runtime state for the Video plugin: the details detected in the input video
 * (MIME subtype, codecs, bitrates, frame rate, dimensions, audio sampling rate and channels)
 * and the title of the output file. {@link VideoProcessor} fills these in before encoding, then
 * uses them for every output setting that isn't set in {@link VideoConfig}.
 * <p>
 * Values are stored in a key/value map, and every value starts as {@code null}.
 * Typed setters validate input before storing it. The numeric getters return primitives,
 * so they throw a {@link NullPointerException} if the value hasn't been set yet.
 * <p>
 * Not thread-safe. Intended for one file processed sequentially. {@link VideoPlugin}
 * reuses one instance for every file, so a value stays in place until it is overwritten.
 * @since 0.2
 */
public class VideoContext implements MediaContext {
    private final String KEY_VIDEO_TITLE = "videoTitle";
    private final String KEY_VIDEO_CODEC = "videoCodec";
    private final String KEY_AUDIO_CODEC = "audioCodec";
    private final String KEY_VIDEO_BITRATE = "videoBitrate";
    private final String KEY_AUDIO_BITRATE = "audioBitrate";
    private final String KEY_VIDEO_FRAME_RATE = "videoFrameRate";
    private final String KEY_AUDIO_SAMPLING_RATE = "audioSamplingRate";
    private final String KEY_AUDIO_CHANNELS = "audioChannels";
    private final String KEY_VIDEO_SIZE = "videoSize";
    private final String KEY_DETECTED_MIME = "detectedMime";

    private final Map<String, Object> contextStorage = new HashMap<>() {{
        put(KEY_VIDEO_TITLE, null);
        put(KEY_VIDEO_CODEC, null);
        put(KEY_AUDIO_CODEC, null);
        put(KEY_VIDEO_BITRATE, null);
        put(KEY_AUDIO_BITRATE, null);
        put(KEY_VIDEO_FRAME_RATE, null);
        put(KEY_AUDIO_SAMPLING_RATE, null);
        put(KEY_AUDIO_CHANNELS, null);
        put(KEY_VIDEO_SIZE, null);
        put(KEY_DETECTED_MIME, null);
    }};

    /**
     * Stores a raw value under a context key, replacing the current value. Only the keys
     * predefined by this class are stored; any other key is silently ignored. Unlike the
     * typed setters, this method doesn't validate the value.
     * @param key the context key to update
     * @param value the new value
     * @since 0.2
     */
    @Override
    public void put(String key, Object value) {
        contextStorage.replace(key, value);
    }

    /**
     * Reads the raw value stored under a context key, cast to the requested type.
     * @param key the context key to read
     * @param type the expected type of the value
     * @return the value stored under {@code key}, or {@code null} if the key is unset or unknown
     * @throws ClassCastException if the stored value is not an instance of {@code type}
     * @since 0.2
     */
    @Override
    public <ValueType> ValueType get(String key, Class<ValueType> type) {
        return type.cast(contextStorage.get(key));
    }

    /**
     * Clears every stored value and key. Afterwards the object getters return {@code null},
     * the numeric getters throw a {@link NullPointerException}, and new values are silently
     * ignored, so the context can't be reused.
     * @since 0.2
     */
    @Override
    public void release() {
        contextStorage.clear();
    }

    /**
     * Releases this context's resources so it can be used in a try-with-resources block.
     * Same as {@link #release()}.
     * @since 0.2
     */
    @Override
    public void close() throws Exception {
        release();
    }

    /**
     * Returns the file name the processed video is saved under. Same as {@link #getVideoTitle()}.
     * @return the output file name, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    @Override
    public String getOutputTitle() {
        return getVideoTitle();
    }

    //getters
    /**
     * Returns the file name the processed video is saved under.
     * @return the output file name, including the extension, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getVideoTitle() {
        return get(KEY_VIDEO_TITLE, String.class);
    }

    /**
     * Returns the video codec used for the output when none is configured. This is the input's
     * codec, except that AV1 is replaced with {@link VideoConfig#getSwapAV1()}.
     * @return the video codec name, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getVideoCodec() {
        return get(KEY_VIDEO_CODEC, String.class);
    }

    /**
     * Returns the audio codec used for the output when none is configured. This is the input's
     * codec, except that Vorbis is stored as {@code "libvorbis"}, the name of its encoder.
     * @return the audio codec name, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getAudioCodec() {
        return get(KEY_AUDIO_CODEC, String.class);
    }

    /**
     * Returns the video bitrate of the input. If the file doesn't report one, this is an
     * estimate based on file size and duration.
     * @return the video bitrate, in bits per second
     * @throws NullPointerException if the bitrate hasn't been set yet
     * @since 0.2
     */
    public int getVideoBitrate() {
        return get(KEY_VIDEO_BITRATE, Integer.class);
    }

    /**
     * Returns the audio bitrate of the input.
     * @return the audio bitrate in bits per second, or {@code -1} if it is unknown
     * @throws NullPointerException if the bitrate hasn't been set yet
     * @since 0.2
     */
    public int getAudioBitrate() {
        return get(KEY_AUDIO_BITRATE, Integer.class);
    }

    /**
     * Returns the frame rate of the input, with any fraction dropped (29.97 becomes 29).
     * @return the frame rate, in frames per second
     * @throws NullPointerException if the frame rate hasn't been set yet
     * @since 0.2
     */
    public int getVideoFrameRate() {
        return get(KEY_VIDEO_FRAME_RATE, Integer.class);
    }

    /**
     * Returns the audio sampling rate of the input.
     * @return the sampling rate, in Hz
     * @throws NullPointerException if the sampling rate hasn't been set yet
     * @since 0.2
     */
    public int getAudioSamplingRate() {
        return get(KEY_AUDIO_SAMPLING_RATE, Integer.class);
    }

    /**
     * Returns the number of audio channels in the input.
     * @return the number of channels
     * @throws NullPointerException if the number of channels hasn't been set yet
     * @since 0.2
     */
    public int getAudioChannels() {
        return get(KEY_AUDIO_CHANNELS, Integer.class);
    }

    /**
     * Returns the dimensions of the input video. The output is encoded at the same size.
     * @return the width and height in pixels, or {@code null} if they haven't been set yet
     * @since 0.2
     */
    public VideoSize getVideoSize() {
        return get(KEY_VIDEO_SIZE, VideoSize.class);
    }

    /**
     * Returns the MIME subtype detected from the input's signature. This can differ from the
     * format name used by the per-format settings (e.g. {@code "x-matroska"} rather than
     * {@code "matroska"}); convert it with {@link VideoConfig#getFormatFromMime(String)}.
     * @return the MIME subtype, or {@code null} if it hasn't been set yet
     * @since 0.2
     */
    public String getDetectedMime() {
        return get(KEY_DETECTED_MIME, String.class);
    }

    //setters
    /**
     * Sets the file name the processed video is saved under.
     * @param newVideoTitle the new output file name, including the extension
     * @throws IllegalArgumentException if {@code newVideoTitle} is {@code null} or empty
     * @since 0.2
     */
    public void setVideoTitle(String newVideoTitle) {
        if (newVideoTitle == null) {
            throw new IllegalArgumentException("Video title cannot be null");
        }
        if (newVideoTitle.isEmpty()) {
            throw new IllegalArgumentException("Video title cannot be empty");
        }
        put(KEY_VIDEO_TITLE, newVideoTitle);
    }

    /**
     * Sets the video codec used for the output when none is configured. The name is not
     * checked against the codec allowlist.
     * @param newVideoCodec the video codec name
     * @throws IllegalArgumentException if {@code newVideoCodec} is {@code null} or empty
     * @since 0.2
     */
    public void setVideoCodec(String newVideoCodec) {
        if (newVideoCodec == null) {
            throw new IllegalArgumentException("Video codec cannot be null");
        }
        if (newVideoCodec.isEmpty()) {
            throw new IllegalArgumentException("Video codec cannot be empty");
        }
        put(KEY_VIDEO_CODEC, newVideoCodec);
    }

    /**
     * Sets the audio codec used for the output when none is configured. The name is not
     * checked against the codec allowlist.
     * @param newAudioCodec the audio codec name
     * @throws IllegalArgumentException if {@code newAudioCodec} is {@code null} or empty
     * @since 0.2
     */
    public void setAudioCodec(String newAudioCodec) {
        if (newAudioCodec == null) {
            throw new IllegalArgumentException("Audio codec cannot be null");
        }
        if (newAudioCodec.isEmpty()) {
            throw new IllegalArgumentException("Audio codec cannot be empty");
        }
        put(KEY_AUDIO_CODEC, newAudioCodec);
    }

    /**
     * Sets the video bitrate of the input.
     * @param newVideoBitrate the video bitrate, in bits per second
     * @throws IllegalArgumentException if {@code newVideoBitrate} is zero or negative
     * @since 0.2
     */
    public void setVideoBitrate(int newVideoBitrate) {
        if (newVideoBitrate < 0) {
            throw new IllegalArgumentException("Video bitrate cannot be less than zero");
        }
        if (newVideoBitrate == 0) {
            throw new IllegalArgumentException("Video bitrate cannot be zero");
        }
        put(KEY_VIDEO_BITRATE, newVideoBitrate);
    }

    /**
     * Sets the audio bitrate of the input. Unlike the other numeric setters, this one accepts
     * {@code -1}, which JAVE reports when it can't determine the bitrate.
     * @param newAudioBitrate the audio bitrate in bits per second, or {@code -1} if it is unknown
     * @throws IllegalArgumentException if {@code newAudioBitrate} is zero or less than {@code -1}
     * @since 0.2
     */
    public void setAudioBitrate(int newAudioBitrate) {
        if (newAudioBitrate < -1) {
            throw new IllegalArgumentException("Audio bitrate cannot be less than negative one");
        }
        if (newAudioBitrate == 0) {
            throw new IllegalArgumentException("Audio bitrate cannot be zero");
        }
        put(KEY_AUDIO_BITRATE, newAudioBitrate);
    }

    /**
     * Sets the frame rate of the input.
     * @param newVideoFrameRate the frame rate, in frames per second
     * @throws IllegalArgumentException if {@code newVideoFrameRate} is zero or negative
     * @since 0.2
     */
    public void setVideoFrameRate(int newVideoFrameRate) {
        if (newVideoFrameRate < 0) {
            throw new IllegalArgumentException("Video frame rate cannot be less than zero");
        }
        if (newVideoFrameRate == 0) {
            throw new IllegalArgumentException("Video frame rate cannot be zero");
        }
        put(KEY_VIDEO_FRAME_RATE, newVideoFrameRate);
    }

    /**
     * Sets the audio sampling rate of the input.
     * @param newAudioSamplingRate the sampling rate, in Hz
     * @throws IllegalArgumentException if {@code newAudioSamplingRate} is zero or negative
     * @since 0.2
     */
    public void setAudioSamplingRate(int newAudioSamplingRate) {
        if (newAudioSamplingRate < 0) {
            throw new IllegalArgumentException("Audio sampling rate cannot be less than zero");
        }
        if (newAudioSamplingRate == 0) {
            throw new IllegalArgumentException("Audio sampling rate cannot be zero");
        }
        put(KEY_AUDIO_SAMPLING_RATE, newAudioSamplingRate);
    }

    /**
     * Sets the number of audio channels in the input.
     * @param newAudioChannels the number of channels
     * @throws IllegalArgumentException if {@code newAudioChannels} is zero or negative
     * @since 0.2
     */
    public void setAudioChannels(int newAudioChannels) {
        if (newAudioChannels < 0) {
            throw new IllegalArgumentException("Audio channels cannot be less than zero");
        }
        if (newAudioChannels == 0) {
            throw new IllegalArgumentException("Audio channels cannot be zero");
        }
        put(KEY_AUDIO_CHANNELS, newAudioChannels);
    }

    /**
     * Sets the dimensions of the input video.
     * @param newVideoSize the width and height, in pixels
     * @throws IllegalArgumentException if {@code newVideoSize} is {@code null}, or its width or
     *         height is zero or negative
     * @since 0.2
     */
    public void setVideoSize(VideoSize newVideoSize) {
        if (newVideoSize == null) {
            throw new IllegalArgumentException("Video size cannot be null");
        }
        if (newVideoSize.getHeight() == 0) {
            throw new IllegalArgumentException("Video height cannot be zero");
        }
        if (newVideoSize.getHeight() < 0) {
            throw new IllegalArgumentException("Video height cannot be less than zero");
        }
        if (newVideoSize.getWidth() == 0) {
            throw new IllegalArgumentException("Video width cannot be zero");
        }
        if (newVideoSize.getWidth() < 0) {
            throw new IllegalArgumentException("Video width cannot be less than zero");
        }
        put(KEY_VIDEO_SIZE, newVideoSize);
    }

    /**
     * Sets the MIME subtype detected from the input's signature.
     * @param newDetectedMime the MIME subtype, e.g. {@code "mp4"} or {@code "x-matroska"}
     * @throws IllegalArgumentException if {@code newDetectedMime} is {@code null} or empty
     * @since 0.2
     */
    public void setDetectedMime(String newDetectedMime) {
        if (newDetectedMime == null) {
            throw new IllegalArgumentException("Mime type cannot be null");
        }
        if (newDetectedMime.isEmpty()) {
            throw new IllegalArgumentException("Mime type cannot be empty");
        }
        put(KEY_DETECTED_MIME, newDetectedMime);
    }
}
