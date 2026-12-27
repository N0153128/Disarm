package dev.n0153.app.plugins.TextPlugin;

import dev.n0153.app.core.*;
import dev.n0153.app.core.exceptions.DisarmException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Entry point for the Text plugin. It registers the plugin, its {@link TextCLI} and its
 * {@link TextConfig} with the core {@link PluginRegistry}, and supplies the
 * {@link TextProcessor} and {@link TextValidator} for each text file.
 * <p>
 * Text is sanitized in memory with the standard Java library: it is normalized, stripped of
 * unwanted patterns and characters, and HTML-escaped. One {@link TextContext} is shared by
 * the processors and the validator that this plugin hands out.
 * @since 0.2
 */
public class TextPlugin implements MediaPlugin {
    private TextConfig config = new TextConfig();
    private final TextContext context = new TextContext();
    private final TextValidator validator = new TextValidator();
    private GlobalConfig globalConfig;
    private static final Logger logger = LogManager.getLogger(TextPlugin.class);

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
     * Returns a processor that sanitizes text files. A new {@link TextProcessor} is created on
     * each call, bound to the given config, this plugin's shared {@link TextContext} and the
     * global config.
     * @param config the Text plugin's config; must be a {@link TextConfig}
     * @return a new text processor
     * @throws IllegalStateException if no global config has been supplied
     * @throws ClassCastException if {@code config} is not a {@link TextConfig}
     * @since 0.2
     */
    @Override
    public MediaProcessor<?> getProcessor(MediaConfig config) {
        ensureGlobalConfig();
        return new TextProcessor((TextConfig) config, context, globalConfig);
    }

    /**
     * Returns the validator that checks text files before processing. Binds the given config and
     * this plugin's shared {@link TextContext} to the plugin's single {@link TextValidator}
     * instance first.
     * @param config the Text plugin's config; must be a {@link TextConfig}
     * @return this plugin's text validator, ready to use
     * @throws ClassCastException if {@code config} is not a {@link TextConfig}
     * @since 0.2
     */
    @Override
    public MediaValidator getValidator(MediaConfig config) {
        validator.createMeta((TextConfig) config, context);
        return validator;
    }

    /**
     * Returns the config held by this plugin. In CLI runs, files are processed with the config
     * that {@link TextCLI} puts in the registry, which is a separate instance.
     * @return this plugin's {@link TextConfig}: the one passed to
     *         {@link #register(PluginRegistry, MediaConfig)} once registered, otherwise a default instance
     * @since 0.2
     */
    @Override
    public MediaConfig getConfig() {
        return config;
    }

    /**
     * Registers this plugin with the core. Stores the given config, then registers this plugin,
     * a new {@link TextCLI} and the config under the {@code "text"} file type, for every format
     * returned by {@link MediaConfig#supports()}.
     * @param registry the registry to register against
     * @param config the Text plugin's config; must be a {@link TextConfig}
     * @throws IllegalStateException if no global config has been supplied
     * @throws ClassCastException if {@code config} is not a {@link TextConfig}
     * @since 0.2
     */
    @Override
    public void register(PluginRegistry registry, MediaConfig config) throws DisarmException {
        if (ensureGlobalConfig()) {
            this.config = (TextConfig) config;
            registry.register(
                    config.supports(),
                    this,
                    new TextCLI(registry),
                    "text",
                    this.config
            );
        }
        logger.debug("TEXT PLUGIN OBJECTS WERE CREATED AND REGISTERED");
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
     * @return the plugin name, {@code "Text"}
     * @since 0.2
     */
    @Override
    public String echo() {
        return "Text";
    }
}
