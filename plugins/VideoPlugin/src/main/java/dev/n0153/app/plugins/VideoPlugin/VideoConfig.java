package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.MediaConfig;

import java.util.*;

/**
 * Configuration for the Video plugin. Every setting is stored in an internal
 * key/value map. Typed getters fall back to a hardcoded default when nothing has
 * been stored, and typed setters validate input before storing it.
 * <p>
 * The config has two groups of settings:
 * <ul>
 *   <li><b>Validation ceilings</b> used by {@link VideoValidator}: duration (300,000 ms),
 *       dimensions (1920×1080), frame rate (60), and file size (5 MB each), video bitrate,
 *       audio bitrate and audio sampling rate (48,000 Hz) per format, plus allowlists of
 *       video and audio codecs per format. File size has two separate ceilings per format,
 *       and both are enforced.</li>
 *   <li><b>Output settings</b> used by {@link VideoProcessor}: video and audio codec and
 *       output format ({@code "default"} keeps the input's), video and audio bitrate, frame
 *       rate, audio sampling rate and channels ({@code 0} keeps the input's value), the codec
 *       that replaces AV1 (VP8), a fallback bitrate for Vorbis audio (256,000), and a mode
 *       that deletes the result, for benchmarking.</li>
 * </ul>
 * The MIME-to-format map and the codec allowlists are fixed and have no setters.
 * <p>
 * Supported formats: MP4, Matroska (MKV), WebM and MOV. Per-format settings use the names
 * {@code "mp4"}, {@code "matroska"}, {@code "webm"} and {@code "mov"}.
 * @since 0.2
 */
public class VideoConfig implements MediaConfig {

    private final int maxVideoDuration = 300_000;
    private final Map<String, Integer> maxFileSize = new HashMap<>() {{
        put("mp4", 5_000_000);
        put("matroska", 5_000_000);
        put("webm", 5_000_000);
        put("mov", 5_000_000);

    }};
    private final Map<String, Integer> maxVideoBitrates = new HashMap<>() {{
        put("mp4", 15_000_000);
        put("matroska", 20_000_000);
        put("webm", 12_000_000);
        put("mov", 15_000_000);
    }};
    private final Map<String, Integer> maxAudioBitrates = new HashMap<>() {{
        put("mp4", 512_000);
        put("matroska", 1_536_000);
        put("webm", 512_000);
        put("mov", 1_536_000);
    }};
    private final Map<String, Integer> maxSampleRates = new HashMap<>() {{
        put("mp4", 48_000);
        put("matroska", 48_000);
        put("webm", 48_000);
        put("mov", 48_000);
    }};

    private static final List<String> MP4_CODECS = List.of(
            "h.264", "hevc", "av1",
            "mpeg-4", "vp9", "h.265",
            "h264");
    private static final List<String> MATROSKA_CODECS = List.of(
            "h.264", "hevc", "vp8",
            "vp9", "av1", "mpeg-4",
            "theora", "ffv1", "mpeg-2",
            "vc-1", "h.265", "h264");
    private static final List<String> WEBM_CODECS = List.of(
            "vp8", "vp9", "av1"
    );
    private static final List<String> MOV_CODECS = List.of(
            "h.264", "hevc", "prores",
            "av1", "mjpeg", "mpeg-4",
            "dnxhd", "h.265", "h264"
    );

    private final Map<String, List<String>> allowedVideoCodecs = new HashMap<>() {{
        put("mp4", MP4_CODECS);
        put("matroska", MATROSKA_CODECS);
        put("webm", WEBM_CODECS);
        put("mov", MOV_CODECS);
    }};

    private static final List<String> MP4_AUDIO_CODECS = List.of(
            "aac", "mp3", "ac3",
            "e-ac3", "flac", "opus",
            "alac"
    );
    private static final List<String> MATROSKA_AUDIO_CODECS = List.of(
            "aac", "mp3", "flac",
            "opus", "vorbis", "ac3",
            "dts", "pcm", "truehd",
            "eac3"
    );
    private static final List<String> WEBM_AUDIO_CODECS = List.of(
            "vorbis", "opus", "libvorbis"
    );
    private static final List<String> MOV_AUDIO_CODECS = List.of(
            "aac", "mp3", "pcm",
            "alac", "ac3"
    );

    private final Map<String, List<String>> allowedAudioCodecs = new HashMap<>() {{
        put("mp4", MP4_AUDIO_CODECS);
        put("matroska", MATROSKA_AUDIO_CODECS);
        put("webm", WEBM_AUDIO_CODECS);
        put("mov", MOV_AUDIO_CODECS);
    }};
    private final Map<String, String> mimeToFormat = new HashMap<>() {{
        //mp4
        put("mp4", "mp4");
        put("mpeg-4", "mp4");
        put("x-m4v", "mp4");
        //matroska
        put("x-matroska", "matroska");
        put("mkv", "matroska");
        put("matroska", "matroska");
        //webm
        put("webm", "webm");
        //mov
        put("quicktime", "mov");
        put("mov", "mov");
    }};
    private final int maxVideoWidth = 1920;
    private final int maxVideoHeight = 1080;
    private final int maxVideoFrameRate = 60;
    private final String outputVideoCodec = "default";
    private final String outputAudioCodec = "default";
    private final int outputVideoBitrate = 0;
    private final int outputAudioBitrate = 0;
    private final int outputSampleRate = 0;
    private final int outputChannels = 0;
    private final int outputFrameRate = 0;
    private final String defaultOutputTo = "default";
    private final String swapAV1 = "vp8";
    private final Boolean dontSaveVideo = false;
    private final int mp4SizeLimit = 5_000_000; //5MB
    private final int matroskaSizeLimit = 5_000_000; //5MB
    private final int webmSizeLimit = 5_000_000; //5MB
    private final int movSizeLimit = 5_000_000; //5MB
    private final int vorbisFallbackBitrate = 256_000;
    private final boolean videoDummyDebugTriggered = false;

    private final String KEY_MAX_VIDEO_DURATION = "maxVideoDuration";
    private final String KEY_MAX_FILE_SIZE = "maxFileSize";
    private final String KEY_MAX_VIDEO_BITRATE = "maxVideoBitrates";
    private final String KEY_MAX_AUDIO_BITRATE = "maxAudioBitrates";
    private final String KEY_MAX_SAMPLE_RATE = "maxSampleRates";
    private final String KEY_ALLOWED_VIDEO_CODECS = "allowedVideoCodecs";
    private final String KEY_ALLOWED_AUDIO_CODECS = "allowedAudioCodecs";
    private final String KEY_MIME_TO_FORMAT = "mimeToFormat";
    private final String KEY_MAX_VIDEO_WIDTH = "maxVideoWidth";
    private final String KEY_MAX_VIDEO_HEIGHT = "maxVideoHeight";
    private final String KEY_MAX_VIDEO_FRAME_RATE = "maxVideoFrameRate";
    private final String KEY_OUTPUT_VIDEO_CODEC = "outputVideoCodec";
    private final String KEY_OUTPUT_AUDIO_CODEC = "outputAudioCodec";
    private final String KEY_OUTPUT_VIDEO_BITRATE = "outputVideoBitrate";
    private final String KEY_OUTPUT_AUDIO_BITRATE = "outputAudioBitrate";
    private final String KEY_OUTPUT_SAMPLING_RATE = "outputSampleRate";
    private final String KEY_OUTPUT_CHANNELS = "outputChannels";
    private final String KEY_OUTPUT_FRAME_RATE = "outputFrameRate";
    private final String KEY_DEFAULT_OUTPUT_TO = "defaultOutputTo";
    private final String KEY_SWAP_AV1 = "swapAV1";
    private final String KEY_DONT_SAVE_VIDEO= "dontSaveVideo";
    private final String KEY_MP4_SIZE_LIMIT = "mp4SizeLimit";
    private final String KEY_MATROSKA_SIZE_LIMIT = "matroskaSizeLimit";
    private final String KEY_WEBM_SIZE_LIMIT = "webmSizeLimit";
    private final String KEY_MOV_SIZE_LIMIT = "movSizeLimit";
    private final String KEY_VORBIS_FALLBACK_BITRATE = "vorbisFallbackBitrate";
    private final String KEY_VIDEO_DUMMY_DEBUG_TRIGGERED = "videoDummyDebugTriggered";

    private final Map<String, Object> configStorage = new HashMap<>() {{
        put(KEY_MAX_VIDEO_DURATION, maxVideoDuration);
        put(KEY_MAX_FILE_SIZE, maxFileSize);
        put(KEY_MAX_VIDEO_BITRATE, maxVideoBitrates);
        put(KEY_MAX_AUDIO_BITRATE, maxAudioBitrates);
        put(KEY_MAX_SAMPLE_RATE, maxSampleRates);
        put(KEY_ALLOWED_VIDEO_CODECS, allowedVideoCodecs);
        put(KEY_ALLOWED_AUDIO_CODECS, allowedAudioCodecs);
        put(KEY_MIME_TO_FORMAT, mimeToFormat);
        put(KEY_MAX_VIDEO_WIDTH, maxVideoWidth);
        put(KEY_MAX_VIDEO_HEIGHT, maxVideoHeight);
        put(KEY_MAX_VIDEO_FRAME_RATE, maxVideoFrameRate);
        put(KEY_OUTPUT_VIDEO_CODEC, outputVideoCodec);
        put(KEY_OUTPUT_AUDIO_CODEC, outputAudioCodec);
        put(KEY_OUTPUT_VIDEO_BITRATE, outputVideoBitrate);
        put(KEY_OUTPUT_AUDIO_BITRATE, outputAudioBitrate);
        put(KEY_OUTPUT_SAMPLING_RATE, outputSampleRate);
        put(KEY_OUTPUT_CHANNELS, outputChannels);
        put(KEY_OUTPUT_FRAME_RATE, outputFrameRate);
        put(KEY_DEFAULT_OUTPUT_TO, defaultOutputTo);
        put(KEY_SWAP_AV1, swapAV1);
        put(KEY_DONT_SAVE_VIDEO, dontSaveVideo);
        put(KEY_MP4_SIZE_LIMIT, mp4SizeLimit);
        put(KEY_MATROSKA_SIZE_LIMIT, matroskaSizeLimit);
        put(KEY_WEBM_SIZE_LIMIT, webmSizeLimit);
        put(KEY_MOV_SIZE_LIMIT, movSizeLimit);
        put(KEY_VORBIS_FALLBACK_BITRATE, vorbisFallbackBitrate);
        put(KEY_VIDEO_DUMMY_DEBUG_TRIGGERED, videoDummyDebugTriggered);
    }};

    /**
     * {@inheritDoc}
     * Only the predefined config keys are accepted; this method skips the typed setters'
     * validation. The codec allowlists and the MIME-to-format map can't be changed this way,
     * since their getters don't read the stored value.
     * @throws IllegalArgumentException if the key is not a predefined config key
     * @since 0.2
     */
    @Override
    public void put(String key, Object value) {
        if (!configStorage.containsKey(key)) {
            throw new IllegalArgumentException("Specified key doesn't exist");
        }
        configStorage.replace(key, value);
    }

    /**
     * {@inheritDoc}
     * @return the stored value cast to {@code type}, or {@code null} if the key is unset or unknown
     * @throws ClassCastException if the stored value is not an instance of {@code type}
     * @since 0.2
     */
    @Override
    public <$ValueType> $ValueType get(String key, Class<$ValueType> type) {
        return type.cast(configStorage.get(key));
    }

    /**
     * {@inheritDoc}
     * After this call, the typed getters return their defaults and {@link #put(String, Object)}
     * rejects every key. Per-format ceilings that were changed before the call keep their
     * changed values.
     * @since 0.2
     */
    @Override
    public void release() {
        configStorage.clear();
    }

    /**
     * Returns the name of the plugin this config belongs to.
     * @return the plugin name, {@code "Video"}
     * @since 0.2
     */
    @Override
    public String getName() {
        return "Video";
    }

    /**
     * Builds a readable snapshot of every stored config key and its current value,
     * for debugging and logging.
     * @return the snapshot, under a {@code VIDEO PLUGIN CONFIG} header
     * @since 0.2
     */
    @Override
    public String toDebugString() {
        StringBuilder output = new StringBuilder("\n\n=== VIDEO PLUGIN CONFIG === \n");
        for (Map.Entry<String, Object> entry : configStorage.entrySet()) {
            output.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        output.append("\n=== END OF SNAPSHOT ===\n");
        return output.toString();
    }

    /**
     * Returns the version of the plugin this config belongs to.
     * @return the plugin version, currently {@code 1}
     * @since 0.2
     */
    @Override
    public double getVersion() {
        return 1;
    }

    /**
     * Returns the MIME subtypes and format names this plugin can process. Each one maps to a
     * format through {@link #getFormatFromMime(String)}.
     * @return the supported names: {@code "mp4"}, {@code "mpeg-4"}, {@code "x-m4v"},
     *         {@code "x-matroska"}, {@code "mkv"}, {@code "matroska"}, {@code "webm"},
     *         {@code "quicktime"} and {@code "mov"}
     * @since 0.2
     */
    @Override
    public Set<String> supports() {
        return mimeToFormat.keySet();
    }

    /**
     * Returns the file size ceiling set by the per-format size limits, such as
     * {@link #getMp4SizeLimit()}. This is separate from {@link #getMaxFileSize(String)}.
     * @param mime a supported format name or MIME subtype, except {@code "quicktime"}
     * @return the maximum allowed file size for that format, in bytes
     * @throws IllegalArgumentException if {@code mime} is not recognized
     * @since 0.2
     */
    @Override
    public int maxFileSizeInBytes(String mime) {
        return switch(mime) {
            case "mp4", "mpeg-4", "x-m4v" -> getMp4SizeLimit();
            case "matroska", "x-matroska", "mkv" -> getMatroskaSizeLimit();
            case "webm" -> getWebmSizeLimit();
            case "mov" -> getMovSizeLimit();
            default -> throw new IllegalArgumentException("Unsupported mime: " + mime);
        };
    }

    // getters

    /**
     * Returns whether the debug dummy option was passed. Used only to check that
     * plugin CLI options reach the config.
     * @return {@code true} if the debug dummy flag is set; defaults to {@code false}
     * @since 0.2
     */
    public boolean getVideoDummyDebugTriggered() {
        return Objects.requireNonNullElse(
                get(KEY_VIDEO_DUMMY_DEBUG_TRIGGERED, Boolean.class),
                videoDummyDebugTriggered
        );
    }

    /**
     * Returns the audio bitrate used for Vorbis audio when the input's bitrate is unknown and
     * no output audio bitrate is set.
     * @return the fallback bitrate in bits per second; defaults to 256,000
     * @since 0.2
     */
    public int getVorbisFallbackBitrate() {
        return Objects.requireNonNullElse(
                get(KEY_VORBIS_FALLBACK_BITRATE, Integer.class),
                vorbisFallbackBitrate);
    }

    /**
     * Returns the maximum file size allowed for MP4 input.
     * @return the MP4 file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getMp4SizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_MP4_SIZE_LIMIT, Integer.class),
                mp4SizeLimit);
    }

    /**
     * Returns the maximum file size allowed for Matroska input.
     * @return the Matroska file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getMatroskaSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_MATROSKA_SIZE_LIMIT, Integer.class),
                matroskaSizeLimit);
    }

    /**
     * Returns the maximum file size allowed for WebM input.
     * @return the WebM file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getWebmSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_WEBM_SIZE_LIMIT, Integer.class),
                webmSizeLimit);
    }

    /**
     * Returns the maximum file size allowed for MOV input.
     * @return the MOV file size ceiling in bytes; defaults to 5,000,000
     * @since 0.2
     */
    public int getMovSizeLimit() {
        return Objects.requireNonNullElse(
                get(KEY_MOV_SIZE_LIMIT, Integer.class),
                movSizeLimit);
    }

    /**
     * Returns whether the result is deleted right after encoding. The full processing cycle
     * still runs, for benchmarking.
     * @return {@code true} if output is deleted; defaults to {@code false}
     * @since 0.2
     */
    public boolean getDontSaveVideo() {
        return Objects.requireNonNullElse(
                get(KEY_DONT_SAVE_VIDEO, Boolean.class),
                dontSaveVideo);
    }

    /**
     * Returns the codec used in place of AV1 when the input video is AV1 and no output video
     * codec is set.
     * @return {@code "vp8"}, {@code "vp9"}, or {@code "av1"} to keep AV1; defaults to {@code "vp8"}
     * @since 0.2
     */
    public String getSwapAV1() {
        return Objects.requireNonNullElse(
                get(KEY_SWAP_AV1, String.class),
                swapAV1);
    }

    /**
     * Returns the output format. {@link VideoProcessor} currently uses it only for the file
     * extension; the container stays the input's.
     * @return the output format name, or {@code "default"} to keep the input file's
     *         format; defaults to {@code "default"}
     * @since 0.2
     */
    public String getDefaultOutputTo() {
        return Objects.requireNonNullElse(
                get(KEY_DEFAULT_OUTPUT_TO, String.class),
                defaultOutputTo);
    }

    /**
     * Returns the maximum duration allowed for input video.
     * @return the duration limit in milliseconds; defaults to 300,000 (5 minutes)
     * @since 0.2
     */
    public int getMaxVideoDuration() {
        return Objects.requireNonNullElse(
                get(KEY_MAX_VIDEO_DURATION, Integer.class),
                maxVideoDuration);
    }

    /**
     * Returns the file size ceiling set for a format with {@link #setMaxFileSize(String, int)}.
     * This is separate from the per-format size limits, such as {@link #getMp4SizeLimit()}.
     * @param format the format name
     * @return the file size ceiling in bytes; defaults to 5,000,000 for every format
     * @throws IllegalArgumentException if {@code format} is not one of the four supported formats
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public int getMaxFileSize(String format) {
        Map<String, Integer> rates = get(KEY_MAX_FILE_SIZE, Map.class);
        if (rates == null) {
            rates = maxFileSize;
        }
        Integer rate = rates.get(format);
        return rate != null ? rate : maxFileSize.getOrDefault(format, maxFileSizeInBytes(""));
    }

    /**
     * Returns the maximum video bitrate allowed for a format.
     * @param format the format name
     * @return the ceiling in bits per second, or {@code 0} if the format is unknown; defaults to
     *         15,000,000 for MP4 and MOV, 20,000,000 for Matroska and 12,000,000 for WebM
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public int getMaxVideoBitrate(String format) {
        Map<String, Integer> rates = get(KEY_MAX_VIDEO_BITRATE, Map.class);
        if (rates == null) {
            rates = maxVideoBitrates;
        }
        Integer rate = rates.get(format);
        return rate != null ? rate : maxVideoBitrates.getOrDefault(format, 0);
    }

    /**
     * Returns the maximum audio bitrate allowed for a format.
     * @param format the format name
     * @return the ceiling in bits per second, or {@code 0} if the format is unknown; defaults to
     *         512,000 for MP4 and WebM, and 1,536,000 for Matroska and MOV
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public int getMaxAudioBitrate(String format) {
        Map<String, Integer> rates = get(KEY_MAX_AUDIO_BITRATE, Map.class);
        if (rates == null) {
            rates = maxAudioBitrates;
        }
        Integer rate = rates.get(format);
        return rate != null ? rate : maxAudioBitrates.getOrDefault(format, 0);
    }

    /**
     * Returns the maximum audio sampling rate allowed for a format.
     * @param format the format name
     * @return the ceiling in Hz, or {@code 0} if the format is unknown; defaults to 48,000
     *         for every format
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public int getMaxSampleRate(String format) {
        Map<String, Integer> rates = get(KEY_MAX_SAMPLE_RATE, Map.class);
        if (rates == null) {
            rates = maxSampleRates;
        }
        Integer rate = rates.get(format);
        return rate != null ? rate : maxSampleRates.getOrDefault(format, 0);
    }

    /**
     * Checks whether a video codec is on the allowlist for a format. The match is case-sensitive.
     * @param format the format name
     * @param codec the video codec name
     * @return {@code true} if the codec is allowed; {@code false} if not, or if the format is unknown
     * @since 0.2
     */
    public boolean isVideoCodecAllowedFor(String format, String codec) {
        List<String> codecs = allowedVideoCodecs.getOrDefault(format, List.of());
        return codecs.contains(codec);
    }

    /**
     * Checks whether an audio codec is on the allowlist for a format. The match is case-sensitive.
     * @param format the format name
     * @param codec the audio codec name
     * @return {@code true} if the codec is allowed; {@code false} if not, or if the format is unknown
     * @since 0.2
     */
    public boolean isAudioCodecAllowedFor(String format, String codec) {
        List<String> codecs = allowedAudioCodecs.getOrDefault(format, List.of());
        return codecs.contains(codec);
    }

    /**
     * Converts a MIME subtype to the format name used by the per-format settings,
     * e.g. {@code "x-matroska"} to {@code "matroska"}.
     * @param mime the MIME subtype or format name, one of the values in {@link #supports()}
     * @return the format name, or {@code null} if {@code mime} is not supported
     * @since 0.2
     */
    public String getFormatFromMime(String mime) {
        return mimeToFormat.get(mime);
    }

    /**
     * Returns the maximum width allowed for input video. Wider video is rejected, not scaled.
     * @return the maximum video width in pixels; defaults to 1920
     * @since 0.2
     */
    public int getMaxVideoWidth() {
        return Objects.requireNonNullElse(
                get(KEY_MAX_VIDEO_WIDTH, Integer.class),
                maxVideoWidth);
    }

    /**
     * Returns the maximum height allowed for input video. Taller video is rejected, not scaled.
     * @return the maximum video height in pixels; defaults to 1080
     * @since 0.2
     */
    public int getMaxVideoHeight() {
        return Objects.requireNonNullElse(
                get(KEY_MAX_VIDEO_HEIGHT, Integer.class),
                maxVideoHeight);
    }

    /**
     * Returns the maximum frame rate allowed for input video.
     * @return the frame rate ceiling in frames per second; defaults to 60
     * @since 0.2
     */
    public int getMaxVideoFrameRate() {
        return Objects.requireNonNullElse(
                get(KEY_MAX_VIDEO_FRAME_RATE, Integer.class),
                maxVideoFrameRate);
    }

    /**
     * Returns the codec output video is encoded with.
     * @return the video codec name, or {@code "default"} to keep the input's codec;
     *         defaults to {@code "default"}
     * @since 0.2
     */
    public String getOutputVideoCodec() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_VIDEO_CODEC, String.class),
                outputVideoCodec);
    }

    /**
     * Returns the codec output audio is encoded with.
     * @return the audio codec name, or {@code "default"} to keep the input's codec;
     *         defaults to {@code "default"}
     * @since 0.2
     */
    public String getOutputAudioCodec() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_AUDIO_CODEC, String.class),
                outputAudioCodec);
    }

    /**
     * Returns the bitrate output video is encoded with.
     * @return the video bitrate in bits per second, or {@code 0} to keep the input's;
     *         defaults to {@code 0}
     * @since 0.2
     */
    public int getOutputVideoBitrate() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_VIDEO_BITRATE, Integer.class),
                outputVideoBitrate);
    }

    /**
     * Returns the bitrate output audio is encoded with.
     * @return the audio bitrate in bits per second, or {@code 0} to keep the input's;
     *         defaults to {@code 0}
     * @since 0.2
     */
    public int getOutputAudioBitrate() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_AUDIO_BITRATE, Integer.class),
                outputAudioBitrate);
    }

    /**
     * Returns the sampling rate output audio is encoded with.
     * @return the sampling rate in Hz, or {@code 0} to keep the input's; defaults to {@code 0}
     * @since 0.2
     */
    public int getOutputSampleRate() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_SAMPLING_RATE, Integer.class),
                outputSampleRate);
    }

    /**
     * Returns the number of channels output audio is encoded with.
     * @return the number of channels, or {@code 0} to keep the input's; defaults to {@code 0}
     * @since 0.2
     */
    public int getOutputChannels() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_CHANNELS, Integer.class),
                outputChannels);
    }

    /**
     * Returns the frame rate output video is encoded with.
     * @return the frame rate in frames per second, or {@code 0} to keep the input's;
     *         defaults to {@code 0}
     * @since 0.2
     */
    public int getOutputFrameRate() {
        return Objects.requireNonNullElse(
                get(KEY_OUTPUT_FRAME_RATE, Integer.class),
                outputFrameRate);
    }

    //setters

    /**
     * Sets the debug dummy flag. Used only to check that plugin CLI options reach the config.
     * @param newVideoDummyDebugTriggered {@code true} to mark the debug option as passed
     * @since 0.2
     */
    public void setVideoDummyDebugTriggered(boolean newVideoDummyDebugTriggered) {
        put(KEY_VIDEO_DUMMY_DEBUG_TRIGGERED, newVideoDummyDebugTriggered);
    }

    /**
     * Sets the audio bitrate used for Vorbis audio when the input's bitrate is unknown and
     * no output audio bitrate is set.
     * @param newVorbisFallbackBitrate the new fallback bitrate, in bits per second
     * @throws IllegalArgumentException if {@code newVorbisFallbackBitrate} is zero, negative,
     *         or above 500,000
     * @since 0.2
     */
    public void setVorbisFallbackBitrate(int newVorbisFallbackBitrate) {
        if (newVorbisFallbackBitrate == 0) {
            throw new IllegalArgumentException("Vorbis fallback bitrate cannot be zero");
        }
        if (newVorbisFallbackBitrate < 0) {
            throw new IllegalArgumentException("Vorbis fallback bitrate cannot be less than zero");
        }
        if (newVorbisFallbackBitrate > 500_000) {
            throw new IllegalArgumentException("Vorbis fallback bitrate value is too high");
        }
        put(KEY_VORBIS_FALLBACK_BITRATE, newVorbisFallbackBitrate);
    }

    /**
     * Sets the maximum file size allowed for MP4 input.
     * @param newMp4SizeLimit the new MP4 file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newMp4SizeLimit} is zero or negative
     * @since 0.2
     */
    public void setMp4SizeLimit(int newMp4SizeLimit) {
        if (newMp4SizeLimit == 0) {
            throw new IllegalArgumentException("Mp4size limit cannot be zero");
        }
        if (newMp4SizeLimit < 0) {
            throw new IllegalArgumentException("Mp4 size limit cannot be less than zero");
        }
        put(KEY_MP4_SIZE_LIMIT, newMp4SizeLimit);
    }

    /**
     * Sets the maximum file size allowed for Matroska input.
     * @param newMatroskaSizeLimit the new Matroska file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newMatroskaSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setMatroskaSizeLimit(int newMatroskaSizeLimit) {
        if (newMatroskaSizeLimit == 0) {
            throw new IllegalArgumentException("Matroska size limit cannot be zero");
        }
        if (newMatroskaSizeLimit < 0) {
            throw new IllegalArgumentException("Matroska size limit cannot be less than zero");
        }
        put(KEY_MATROSKA_SIZE_LIMIT, newMatroskaSizeLimit);
    }

    /**
     * Sets the maximum file size allowed for WebM input.
     * @param newWebmSizeLimit the new WebM file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newWebmSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setWebmSizeLimit(int newWebmSizeLimit) {
        if (newWebmSizeLimit == 0) {
            throw new IllegalArgumentException("Webm size limit cannot be zero");
        }
        if (newWebmSizeLimit < 0) {
            throw new IllegalArgumentException("Webm size limit cannot be less than zero");
        }
        put(KEY_WEBM_SIZE_LIMIT, newWebmSizeLimit);
    }

    /**
     * Sets the maximum file size allowed for MOV input.
     * @param newMovSizeLimit the new MOV file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newMovSizeLimit} is zero or negative
     * @since 0.2
     */
    public void setMovSizeLimit(int newMovSizeLimit) {
        if (newMovSizeLimit == 0) {
            throw new IllegalArgumentException("Mov size limit cannot be zero");
        }
        if (newMovSizeLimit < 0) {
            throw new IllegalArgumentException("Mov size limit cannot be less than zero");
        }
        put(KEY_MOV_SIZE_LIMIT, newMovSizeLimit);
    }

    /**
     * Sets whether the result is deleted right after encoding. The full processing cycle
     * still runs, for benchmarking.
     * @param newDontSaveVideo {@code true} to delete the output, {@code false} to keep it
     * @since 0.2
     */
    public void setDontSaveVideo(boolean newDontSaveVideo) {
        put(KEY_DONT_SAVE_VIDEO, newDontSaveVideo);
    }

    /**
     * Sets the codec used in place of AV1 when the input video is AV1 and no output video
     * codec is set.
     * @param newSwapAV1 {@code "vp8"}, {@code "vp9"}, or {@code "av1"} to keep AV1
     * @throws IllegalArgumentException if {@code newSwapAV1} is any other value
     * @throws NullPointerException if {@code newSwapAV1} is {@code null}
     * @since 0.2
     */
    public void setSwapAV1(String newSwapAV1) {
        List<String> allowedCodecs = List.of("av1", "vp8", "vp9");
        if (allowedCodecs.contains(newSwapAV1)) {
            put(KEY_SWAP_AV1, newSwapAV1);
        } else {
            throw new IllegalArgumentException("Unsupported codec provided:" + newSwapAV1);
        }
    }

    /**
     * Sets the output format. {@link VideoProcessor} currently uses it only for the file
     * extension; the container stays the input's.
     * @param newDefaultOutputTo {@code "mp4"}, {@code "matroska"}, {@code "webm"}, {@code "mov"},
     *        or {@code "default"} to keep the input file's format
     * @throws IllegalArgumentException if {@code newDefaultOutputTo} is any other value
     * @throws NullPointerException if {@code newDefaultOutputTo} is {@code null}
     * @since 0.2
     */
    public void setDefaultOutputTo(String newDefaultOutputTo) {
        List<String> allowedValues = List.of(
                "default", "mp4", "webm", "matroska", "mov");
        if (!allowedValues.contains(newDefaultOutputTo)) {
            throw new IllegalArgumentException("Video Config: unsupported format");
        } else {
            put(KEY_DEFAULT_OUTPUT_TO, newDefaultOutputTo);
        }
    }

    /**
     * Sets the maximum duration allowed for input video.
     * @param newMaxVideoDuration the new duration limit, in milliseconds
     * @throws IllegalArgumentException if {@code newMaxVideoDuration} is zero or negative
     * @since 0.2
     */
    public void setMaxVideoDuration(int newMaxVideoDuration) {
        if (newMaxVideoDuration < 0) {
            throw new IllegalArgumentException("Max video duration cannot be less than zero");
        }
        if (newMaxVideoDuration == 0) {
            throw new IllegalArgumentException("Max video duration cannot be zero");
        }
        put(KEY_MAX_VIDEO_DURATION, newMaxVideoDuration);
    }

    /**
     * Sets the file size ceiling for one format. The per-format size limits, such as
     * {@link #setMp4SizeLimit(int)}, are separate and also enforced, so the lower value applies.
     * @param format the format name; an unknown format is ignored without an error
     * @param newMaxFileSize the new file size ceiling, in bytes
     * @throws IllegalArgumentException if {@code newMaxFileSize} is zero or negative, or
     *         {@code format} is {@code null} or empty
     * @since 0.2
     */
    @SuppressWarnings("unchecked")
    public void setMaxFileSize(String format, int newMaxFileSize) {
        if (newMaxFileSize < 0) {
            throw new IllegalArgumentException("Max file size cannot be less than zero");
        }
        if (newMaxFileSize == 0) {
            throw new IllegalArgumentException("Max file size cannot be zero");
        }
        if (format == null) {
            throw new IllegalArgumentException("Format cannot be null");
        }
        if (format.isEmpty()) {
            throw new IllegalArgumentException("Format cannot be empty");
        }
        Map<String, Integer> rates = get(KEY_MAX_FILE_SIZE, Map.class);
        if (rates == null) {
            rates = new HashMap<>(maxFileSize);
        }
        rates.replace(format, newMaxFileSize);
        put(KEY_MAX_FILE_SIZE, rates);
    }

    /**
     * Sets the maximum video bitrate allowed for one format.
     * @param format the format name; an unknown format is ignored without an error
     * @param newMaxVideoBitrate the new ceiling, in bits per second
     * @throws IllegalArgumentException if {@code newMaxVideoBitrate} is zero or negative, or
     *         {@code format} is {@code null} or empty
     * @since 0.2
     */
    public void setMaxVideoBitrate(String format, int newMaxVideoBitrate) {
        if (newMaxVideoBitrate < 0) {
            throw new IllegalArgumentException("Max video bitrate cannot be less than zero");
        }
        if (newMaxVideoBitrate == 0) {
            throw new IllegalArgumentException("Max video bitrate cannot be zero");
        }
        if (format == null) {
            throw new IllegalArgumentException("Format cannot be null");
        }
        if (format.isEmpty()) {
            throw new IllegalArgumentException("Format cannot be empty");
        }
        Map<String, Integer> rates = get(KEY_MAX_VIDEO_BITRATE, Map.class);
        if (rates == null) {
            rates = new HashMap<>(maxVideoBitrates);
        }
        rates.replace(format, newMaxVideoBitrate);
        put(KEY_MAX_VIDEO_BITRATE, rates);
    }

    /**
     * Sets the maximum audio bitrate allowed for one format.
     * @param format the format name; an unknown format is ignored without an error
     * @param newMaxAudioBitrate the new ceiling, in bits per second
     * @throws IllegalArgumentException if {@code newMaxAudioBitrate} is zero or negative, or
     *         {@code format} is {@code null} or empty
     * @since 0.2
     */
    public void setMaxAudioBitrate(String format, int newMaxAudioBitrate) {
        if (newMaxAudioBitrate < 0) {
            throw new IllegalArgumentException("Max audio bitrate cannot be less than zero");
        }
        if (newMaxAudioBitrate == 0) {
            throw new IllegalArgumentException("Max audio bitrate cannot be zero");
        }
        if (format == null) {
            throw new IllegalArgumentException("Format cannot be null");
        }
        if (format.isEmpty()) {
            throw new IllegalArgumentException("Format cannot be empty");
        }
        Map<String, Integer> rates = get(KEY_MAX_AUDIO_BITRATE, Map.class);
        if (rates == null) {
            rates = new HashMap<>(maxAudioBitrates);
        }
        rates.replace(format, newMaxAudioBitrate);
        put(KEY_MAX_AUDIO_BITRATE, rates);
    }

    /**
     * Sets the maximum audio sampling rate allowed for one format.
     * @param format the format name; an unknown format is ignored without an error
     * @param newMaxSampleRate the new ceiling, in Hz
     * @throws IllegalArgumentException if {@code newMaxSampleRate} is zero or negative, or
     *         {@code format} is {@code null} or empty
     * @since 0.2
     */
    public void setMaxSampleRate(String format, int newMaxSampleRate) {
        if (newMaxSampleRate < 0) {
            throw new IllegalArgumentException("Max audio sampling rate cannot be less than zero");
        }
        if (newMaxSampleRate == 0) {
            throw new IllegalArgumentException("Max audio sampling rate cannot be zero");
        }
        if (format == null) {
            throw new IllegalArgumentException("Format cannot be null");
        }
        if (format.isEmpty()) {
            throw new IllegalArgumentException("Format cannot be empty");
        }
        Map<String, Integer> rates = get(KEY_MAX_SAMPLE_RATE, Map.class);
        if (rates == null) {
            rates = new HashMap<>(maxSampleRates);
        }
        rates.replace(format, newMaxSampleRate);
        put(KEY_MAX_SAMPLE_RATE, rates);
    }

    /**
     * Sets the maximum width allowed for input video. Wider video is rejected, not scaled.
     * @param newMaxVideoWidth the new maximum video width, in pixels
     * @throws IllegalArgumentException if {@code newMaxVideoWidth} is zero or negative
     * @since 0.2
     */
    public void setMaxVideoWidth(int newMaxVideoWidth) {
        if (newMaxVideoWidth < 0) {
            throw new IllegalArgumentException("Max video width cannot be less than zero");
        }
        if (newMaxVideoWidth == 0) {
            throw new IllegalArgumentException("Max video width cannot be zero");
        }
        put(KEY_MAX_VIDEO_WIDTH, newMaxVideoWidth);
    }

    /**
     * Sets the maximum height allowed for input video. Taller video is rejected, not scaled.
     * @param newMaxVideoHeight the new maximum video height, in pixels
     * @throws IllegalArgumentException if {@code newMaxVideoHeight} is zero or negative
     * @since 0.2
     */
    public void setMaxVideoHeight(int newMaxVideoHeight) {
        if (newMaxVideoHeight < 0) {
            throw new IllegalArgumentException("Max video height cannot be less than zero");
        }
        if (newMaxVideoHeight == 0) {
            throw new IllegalArgumentException("Max video height cannot be zero");
        }
        put(KEY_MAX_VIDEO_HEIGHT, newMaxVideoHeight);
    }

    /**
     * Sets the maximum frame rate allowed for input video.
     * @param newMaxVideoFrameRate the new frame rate ceiling, in frames per second
     * @throws IllegalArgumentException if {@code newMaxVideoFrameRate} is zero or negative
     * @since 0.2
     */
    public void setMaxVideoFrameRate(int newMaxVideoFrameRate) {
        if (newMaxVideoFrameRate < 0) {
            throw new IllegalArgumentException("Max video frame rate cannot be less than zero");
        }
        if (newMaxVideoFrameRate == 0) {
            throw new IllegalArgumentException("Max video frame rate cannot be zero");
        }
        put(KEY_MAX_VIDEO_FRAME_RATE, newMaxVideoFrameRate);
    }

    /**
     * Sets the codec output video is encoded with. The name is not checked here, so an
     * unsupported codec only fails during encoding.
     * @param newOutputVideoCodec the video codec name, or {@code "default"} to keep the input's codec
     * @throws IllegalArgumentException if {@code newOutputVideoCodec} is {@code null} or empty
     * @since 0.2
     */
    public void setOutputVideoCodec(String newOutputVideoCodec) {
        if (newOutputVideoCodec == null) {
            throw new IllegalArgumentException("Output video codec cannot be null");
        }
        if (newOutputVideoCodec.isEmpty()) {
            throw new IllegalArgumentException("Output video codec cannot be empty");
        }
        put(KEY_OUTPUT_VIDEO_CODEC, newOutputVideoCodec);
    }

    /**
     * Sets the codec output audio is encoded with. The name is not checked here, so an
     * unsupported codec only fails during encoding.
     * @param newOutputAudioCodec the audio codec name, or {@code "default"} to keep the input's codec
     * @throws IllegalArgumentException if {@code newOutputAudioCodec} is {@code null} or empty
     * @since 0.2
     */
    public void setOutputAudioCodec(String newOutputAudioCodec) {
        if (newOutputAudioCodec == null) {
            throw new IllegalArgumentException("Output audio codec cannot be null");
        }
        if (newOutputAudioCodec.isEmpty()) {
            throw new IllegalArgumentException("Output audio codec cannot be empty");
        }
        put(KEY_OUTPUT_AUDIO_CODEC, newOutputAudioCodec);
    }

    /**
     * Sets the bitrate output video is encoded with. It is not checked against the format's ceiling.
     * @param newOutputVideoBitrate the new video bitrate, in bits per second
     * @throws IllegalArgumentException if {@code newOutputVideoBitrate} is zero or negative
     * @since 0.2
     */
    public void setOutputVideoBitrate(int newOutputVideoBitrate) {
        if (newOutputVideoBitrate < 0) {
            throw new IllegalArgumentException("Output video bitrate cannot be less than zero");
        }
        if (newOutputVideoBitrate == 0) {
            throw new IllegalArgumentException("Output video bitrate cannot be zero");
        }
        put(KEY_OUTPUT_VIDEO_BITRATE, newOutputVideoBitrate);
    }

    /**
     * Sets the bitrate output audio is encoded with. It is not checked against the format's ceiling.
     * @param newOutputAudioBitrate the new audio bitrate, in bits per second
     * @throws IllegalArgumentException if {@code newOutputAudioBitrate} is zero or negative
     * @since 0.2
     */
    public void setOutputAudioBitrate(int newOutputAudioBitrate) {
        if (newOutputAudioBitrate < 0) {
            throw new IllegalArgumentException("Output audio bitrate cannot be less than zero");
        }
        if (newOutputAudioBitrate == 0) {
            throw new IllegalArgumentException("Output audio bitrate cannot be zero");
        }
        put(KEY_OUTPUT_AUDIO_BITRATE, newOutputAudioBitrate);
    }

    /**
     * Sets the sampling rate output audio is encoded with. It is not checked against the
     * format's ceiling.
     * @param newOutputSampleRate the new sampling rate, in Hz
     * @throws IllegalArgumentException if {@code newOutputSampleRate} is zero or negative
     * @since 0.2
     */
    public void setOutputSampleRate(int newOutputSampleRate) {
        if (newOutputSampleRate < 0) {
            throw new IllegalArgumentException("Output audio sampling rate cannot be less than zero");
        }
        if (newOutputSampleRate == 0) {
            throw new IllegalArgumentException("Output audio sampling rate cannot be zero");
        }
        put(KEY_OUTPUT_SAMPLING_RATE, newOutputSampleRate);
    }

    /**
     * Sets the number of channels output audio is encoded with.
     * @param newOutputChannels the new number of channels
     * @throws IllegalArgumentException if {@code newOutputChannels} is zero or negative
     * @since 0.2
     */
    public void setOutputChannels(int newOutputChannels) {
        if (newOutputChannels < 0) {
            throw new IllegalArgumentException("Output audio channels cannot be less than zero");
        }
        if (newOutputChannels == 0) {
            throw new IllegalArgumentException("Output audio channels cannot be zero");
        }
        put(KEY_OUTPUT_CHANNELS, newOutputChannels);
    }

    /**
     * Sets the frame rate output video is encoded with. It is not checked against the
     * maximum frame rate.
     * @param newOutputFrameRate the new frame rate, in frames per second
     * @throws IllegalArgumentException if {@code newOutputFrameRate} is zero or negative
     * @since 0.2
     */
    public void setOutputFrameRate(int newOutputFrameRate) {
        if (newOutputFrameRate < 0) {
            throw new IllegalArgumentException("Output video frame rate cannot be less than zero");
        }
        if (newOutputFrameRate == 0) {
            throw new IllegalArgumentException("Output video frame rate cannot be zero");
        }
        put(KEY_OUTPUT_FRAME_RATE, newOutputFrameRate);
    }

}
