package dev.n0153.app.plugins.VideoPlugin;

import dev.n0153.app.core.*;
import dev.n0153.app.core.exceptions.DisarmException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Entry point for the Video plugin. It registers the plugin, its {@link VideoCLI} and its
 * {@link VideoConfig} with the core {@link PluginRegistry}, and supplies the
 * {@link VideoProcessor} and {@link VideoValidator} for each video file.
 * <p>
 * Video is re-encoded with JAVE/FFmpeg. There is no native fallback. One {@link VideoContext}
 * is shared by the processors that this plugin hands out, and is also bound to its validator.
 * @since 0.2
 */
public class VideoPlugin implements MediaPlugin {
    private VideoConfig config = new VideoConfig();
    private final VideoContext context = new VideoContext();
    private final VideoValidator validator = new VideoValidator();
    private GlobalConfig globalConfig;
    private static final Logger logger = LogManager.getLogger(VideoPlugin.class);

    /**
     * Returns the global config this plugin was given.
     * @return the global config supplied via {@link #registerGlobalConfig(GlobalConfig)},
     *         or {@code null} if none has been supplied yet
     * @since 0.2
     */
    @Override
    public GlobalConfig getGlobalConfig() {
        return globalConfig;
    }

    /**
     * Returns a processor that re-encodes video files. A new {@link VideoProcessor} is created on
     * each call, bound to the given config, this plugin's shared {@link VideoContext} and the
     * global config.
     * @param config the Video plugin's config; must be a {@link VideoConfig}
     * @return a new video processor
     * @throws IllegalStateException if no global config has been supplied
     * @throws ClassCastException if {@code config} is not a {@link VideoConfig}
     * @since 0.2
     */
    @Override
    public MediaProcessor<?> getProcessor(MediaConfig config) {
        ensureGlobalConfig();
        return new VideoProcessor((VideoConfig) config, context, globalConfig);
    }

    /**
     * Returns the validator that checks video files before processing. Binds the given config and
     * this plugin's shared {@link VideoContext} to the plugin's single {@link VideoValidator}
     * instance first.
     * @param config the Video plugin's config; must be a {@link VideoConfig}
     * @return this plugin's video validator, ready to use
     * @throws ClassCastException if {@code config} is not a {@link VideoConfig}
     * @since 0.2
     */
    @Override
    public MediaValidator getValidator(MediaConfig config) {
        validator.createMeta((VideoConfig) config, context);
        return validator;
    }

    /**
     * Returns the config held by this plugin. In CLI runs, files are processed with the config
     * that {@link VideoCLI} puts in the registry, which is a separate instance.
     * @return this plugin's {@link VideoConfig}: the one passed to
     *         {@link #register(PluginRegistry, MediaConfig)} once registered, otherwise a default instance
     * @since 0.2
     */
    @Override
    public MediaConfig getConfig() {
        return config;
    }

    /**
     * Registers this plugin with the core. Stores the given config, then registers this plugin,
     * a new {@link VideoCLI} and the config under the {@code "video"} file type, for every MIME
     * type returned by {@link MediaConfig#supports()}.
     * <p>
     * Unlike the Audio plugin, this doesn't unpack the bundled FFmpeg binary.
     * @param registry the registry to register against
     * @param config the Video plugin's config; must be a {@link VideoConfig}
     * @throws IllegalStateException if no global config has been supplied
     * @throws ClassCastException if {@code config} is not a {@link VideoConfig}
     * @since 0.2
     */
    @Override
    public void register(PluginRegistry registry, MediaConfig config) throws DisarmException {
        if (ensureGlobalConfig()) {
            this.config =  (VideoConfig) config;
            registry.register(
                    config.supports(),
                    this,
                    new VideoCLI(registry),
                    "video",
                    this.config
            );
        }
        logger.debug("VIDEO PLUGIN OBJECTS WERE CREATED AND REGISTERED");
    }

    /**
     * Supplies the global config this plugin uses for the output path and title mode.
     * Must be called before {@link #register(PluginRegistry, MediaConfig)} and
     * {@link #getProcessor(MediaConfig)}.
     * @param globalConfig the shared global config
     * @since 0.2
     */
    @Override
    public void registerGlobalConfig(GlobalConfig globalConfig) {
        this.globalConfig = globalConfig;
    }

    /**
     * Returns the short name of this plugin, used in log and error messages.
     * @return the plugin name, {@code "Video"}
     * @since 0.2
     */
    @Override
    public String echo() {
        return "Video";
    }
}
