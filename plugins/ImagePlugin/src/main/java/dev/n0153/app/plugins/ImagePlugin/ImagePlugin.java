package dev.n0153.app.plugins.ImagePlugin;

import dev.n0153.app.core.*;
import dev.n0153.app.core.exceptions.DisarmException;
import dev.n0153.app.core.exceptions.ValidationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Entry point for the Image plugin. It registers the plugin, its {@link ImageCLI} and its
 * {@link ImageConfig} with the core {@link PluginRegistry}, and supplies the {@link ImageProcessor}
 * and {@link ImageValidator} for each image.
 * <p>
 * Images are decoded and re-encoded with OpenCV, which drops all metadata. One {@link ImageContext}
 * is shared by the processors and the validator that this plugin hands out.
 * @since 0.2
 */
public class ImagePlugin implements MediaPlugin {
    private ImageConfig config = new ImageConfig();
    private final ImageContext context = new ImageContext();;
    private final ImageValidator validator = new ImageValidator();
    private GlobalConfig globalConfig;
    private static final Logger logger = LogManager.getLogger(ImagePlugin.class);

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
     * Returns the validator that checks images before processing. Binds the given config and this
     * plugin's shared {@link ImageContext} to the plugin's single {@link ImageValidator} instance first.
     * @param config the Image plugin's config; must be an {@link ImageConfig}
     * @return this plugin's image validator, ready to use
     * @throws ClassCastException if {@code config} is not an {@link ImageConfig}
     * @since 0.2
     */
    @Override
    public MediaValidator getValidator(MediaConfig config) {
        validator.createMeta((ImageConfig) config, context);
        return validator;
    }

    /**
     * Returns a processor that re-encodes images. A new {@link ImageProcessor} is created on each call,
     * bound to the given config, this plugin's shared {@link ImageContext} and the global config.
     * @param config the Image plugin's config; must be an {@link ImageConfig}
     * @return a new image processor
     * @throws IllegalStateException if no global config has been supplied
     * @throws ClassCastException if {@code config} is not an {@link ImageConfig}
     * @since 0.2
     */
    @Override
    public MediaProcessor<?> getProcessor(MediaConfig config) {
        ensureGlobalConfig();
        return new ImageProcessor((ImageConfig) config, context, globalConfig);
    }

    /**
     * Registers this plugin with the core. Stores the given config, then registers this plugin,
     * a new {@link ImageCLI} and the config under the {@code "image"} file type, for every format
     * returned by {@link MediaConfig#supports()}.
     * @param registry the registry to register against
     * @param config the Image plugin's config; must be an {@link ImageConfig}
     * @throws IllegalStateException if no global config has been supplied
     * @throws ClassCastException if {@code config} is not an {@link ImageConfig}
     * @since 0.2
     */
    @Override
    public void register(PluginRegistry registry, MediaConfig config) throws DisarmException {
        if (ensureGlobalConfig()) {
            this.config = (ImageConfig) config;
            registry.register(
                    config.supports(),
                    this,
                    new ImageCLI(registry, context),
                    "image",
                    this.config);
        } else {
            throw new ValidationException("Global config must be provided");
        }
        logger.debug("IMAGE PLUGIN OBJECTS WERE CREATED AND REGISTERED");
    }

    /**
     * Returns the config this plugin processes images with.
     * @return this plugin's {@link ImageConfig}: the one passed to
     *         {@link #register(PluginRegistry, MediaConfig)} once registered, otherwise a default instance
     * @since 0.2
     */
    @Override
    public MediaConfig getConfig() {
        return config;
    }

    /**
     * Returns the short name of this plugin, used in log and error messages.
     * @return the plugin name, {@code "Image"}
     * @since 0.2
     */
    @Override
    public String echo() {
        return "Image";
    }
}
