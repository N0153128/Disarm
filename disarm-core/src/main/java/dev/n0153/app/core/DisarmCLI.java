package dev.n0153.app.core;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Root PicoCLI command for Disarm. Holds the list of input paths and the global options:
 * output path, handling of the original file, skipping of failed or unsupported files, reports,
 * logging, output naming, text detection thresholds, watchdog mode and benchmarking. Each
 * option that is set overrides the matching value in the shared {@link GlobalConfig}.
 * <p>
 * {@link Main} adds the CLI of every loaded plugin to this command as a mixin, so the options of
 * all plugins are available whatever the input file types are. The plugin that processes a file
 * is always chosen from the file's detected type and can't be set by the user.
 * <p>
 * Numeric options apply only when greater than {@code 0}, and boolean options
 * only when passed, so options that aren't given leave the config defaults unchanged.
 * @since 0.2
 */
@Command(name = "disarm", description = "Sanitize media files", mixinStandardHelpOptions = true, version = "disarm v0.1")
public class DisarmCLI implements Runnable{
    private static final Logger logger = LogManager.getLogger(DisarmCLI.class);
    private final PluginRegistry registry;
    private final GlobalConfig globalConfig;

    /**
     * Creates the root Disarm command, which the CLI is built around.
     * Plugin CLIs are attached later as mixins and subcommands by Main.buildCli().
     * @param registry Plugin registry holding the registered plugins, their configs and CLI runners.
     * @param globalConfig Global configuration instance that the parsed global options are applied to.
     * @since 0.2
     */
    public DisarmCLI(PluginRegistry registry, GlobalConfig globalConfig) {
        this.globalConfig = globalConfig;
        this.registry = registry;
    }

    /**
     * Collects the CLI instances of all registered plugins, so they can be added as subcommands.
     * The returned list is a copy, so changing it doesn't affect the registry.
     * @return List of plugin CLI objects, one per registered file type.
     * @since 0.2
     */
    List<Object> discoverCommands() {
        return new ArrayList<>(this.registry.listCLI());
    }

    @CommandLine.Parameters(arity = "0..*", description =
            "Input file. Multiple files can be specified in a row, without a comma. Example: test.png test.jpeg")
    public Path[] inputPath;

    @CommandLine.Option(names = {"-o", "--output"}, description =
            "Output file path, where disarmed file will be saved. Example: path/to/folder")
    private Path outputPath;

    @CommandLine.Option(names = {"-do", "--delete-original"}, negatable = true, description =
            "Delete the original input file after disarming")
    private boolean deleteOriginal;

    @CommandLine.Option(names = {"-su", "--skip-unsupported"}, description =
            "If specified file is not supported by either of the installed plugins," +
                    " the file will be skipped with an appropriate warning message.")
    private boolean skipUnsupported;

    @CommandLine.Option(names = {"-sc", "--skip-crashed"}, description =
            "If specified file's processing failed, the file will be skipped with" +
                    " an appropriate warning message")
    private boolean skipCrashed;

    @CommandLine.Option(names = {"-ve", "--verbose-errors"}, description =
            "If execution fails, Disarm will throw a detailed report" +
                    " with all vital information, config snapshots and execution timing." +
                    " \nAccepted values: \n" +
                    "OFF - default value, feature disabled,\n" +
                    "CONSOLE - error report is printed in the console,\n" +
                    "FILE - error report is saved in the default error reports output path located at resources/output/reports,\n" +
                    "BOTH - error report is saved in the default error reports output path and is printed in the console.\n" +
                    "Example: -ve BOTH")
    private GlobalConfig.VerboseErrors verboseErrors;

    @CommandLine.Option(names = {"-tt", "--track-time"}, description =
            "Track when the program was booted, used for error reports, enabled by default, " +
                    "specifying this param will disable boot time tracking.")
    private boolean trackTime;

    @CommandLine.Option(names = {"-aifr", "--allow-input-from-root"}, description =
            "SECURITY SENSITIVE: Lifts a limitation, which prevents users from " +
                    "passing files from anywhere on the disk. Disabled by default " +
                    "due to security concerns, so that remote users cannot access files outside of " +
                    "the default input root")
    private boolean allowInputFromRoot;

    @CommandLine.Option(names = {"-dm", "--detect-mime"}, description =
            "DEBUG: Prints detected mime type for specified file. " +
                    "This mode does not perform any disarming and is used for debug purposes." +
                    " Disabled by default.")
    private boolean detectMime;

    @CommandLine.Option(names = {"-dr", "--delete-result"}, description =
            "Executes an entire file disarming cycle for benchmarking purposes." +
                    " Resulting file is deleted from the disk once execution finishes.")
    private boolean deleteResult;


    @CommandLine.Option(names = {"-ro", "--reports-output"}, description =
            "Error reports output path used to save verbose error (-ve) reports." +
                    " Defaults to resources/output/reports.")
    private Path reportsPath;

    @CommandLine.Option(names = {"-b", "--benchmark"}, description =
            "Enable benchmarking to see how much time file" +
            " processing took")
    private boolean benchmark;

    @CommandLine.Option(names = {"-tfl", "--target-file-length"}, description =
            "Changes input file's maximum acceptable length. Defaults to 150," +
                    " accepts an amount of characters as integer." +
                    " !WARNING! this is a sensitive value and is involved in validation process." +
                    " Example: -tfl 200")
    private int targetFileLength;

    @CommandLine.Option(names = {"-idl", "--id-length"}, description =
            "Changes acceptable length of plugin IDs. Defaults to 150 characters," +
                    " accepts an amount of characters as integer. " +
                    "!WARNING! this is a sensitive value and is involved in validation process." +
                    "Example: -idl 10")
    private int idLength;

    @CommandLine.Option(names = {"-mll", "--mime-length-limit"}, description =
            "Changes acceptable length for mime types to eliminate suspicious types. " +
                    "Defaults to 10 characters. Accepts an amount of characters as integer. " +
                    "!WARNING! this is a sensitive value and is involved in validation process." +
                    " Example: -mll 20")
    private int mimeLength;

    @CommandLine.Option(names = {"-ll", "--log-level"}, description =
            "Changes log level from default to any Log4j supported level, " +
                    "affect the amount of information shown during execution. \n" +
                    "Defaults to DEBUG. Accepted values: \n" +
                    "OFF - no logging output at all.\n" +
                    "FATAL - only unrecoverable errors that stop execution.\n" +
                    "ERROR - failures in a specific operation that don't necessarily halt the program.\n" +
                    "WARN - potential problems and degraded behaviour that isn't fatal.\n" +
                    "INFO - high-level lifecycle events (file processed, plugin resolved, config applied).\n" +
                    "DEBUG - default level. Detailed internal state, useful for diagnosing incorrect behaviour.\n" +
                    "TRACE - maximum verbosity, includes low-level step-by-step execution detail.\n" +
                    "ALL - everything, including third party internals.\n" +
                    "Example: -ll OFF")
    private GlobalConfig.LoggingLevels logLevel;

    @CommandLine.Option(names = {"-rct", "--random-characters-tile"}, description =
            "Changes output file title from a timestamp-based to a string of random characters. " +
                    "Defaults to false, making an output file title use the following format: File_Type_Timestamp. " +
                    "Using this flag will make an output file look like: IHbvDVoVijIB71094hb. " +
                    "Example: -rct")
    private boolean randomCharactersTitle;

    @CommandLine.Option(names = {"-ss", "--sample-size"}, description =
            "Changes number of bytes read from the start of a file for text/encoding detection. " +
                    "Defaults to 8192 bytes. " +
                    "Accepts bytes as integer. " +
                    "Example: -ss 16384")
    private int sampleSize;

    @CommandLine.Option(names = {"-mccr", "--max-control-character-ratio"}, description =
            "Changes maximum share of control characters allowed before a file is treated as binary. " +
                    "Defaults to 0.02. " +
                    "Accepts decimal value. " +
                    "Example: -mccr 0.01")
    private double maxControlCharacterRatio;

    @CommandLine.Option(names = {"-mutf16nr", "--min-utf16-nul-ratio"}, description =
            "Changes minimum share of NUL bytes required to guess UTF-16 with no BOM. " +
                    "Defaults to 0.3. " +
                    "Accepts decimal value. " +
                    "Example: -mutf16nr 0.2")
    private double minUtf16NulRatio;

    @CommandLine.Option(names = {"-mutf32bpr", "--min-utf-32-basic-plane-ratio"}, description =
            "Changes minimum share of basic-plane characters required to guess UTF-32 with no BOM." +
                    "Defaults to 0.5. " +
                    "Accepts decimal value. " +
                    "Example: -mutf32bpr 0.4")
    private double minUtf32BasicPlaneRatio;

    @CommandLine.Option(names = {"-wd", "--watchdog"}, description =
            """
                    Enables watchdog mode - specified input directory will be monitored for new files. New files will be
                    automatically disarmed and placed in default output path, unless specific output path is specified.
                    Disabled by default.
                    Example: -wd
                    """)
    private boolean watchdog;

    @CommandLine.Option(names = {"-wdpi", "--watchdog-poll-interval"}, description =
            """
                    Changes how long the program pauses between file size checks, used in watchdog mode to define when
                    an input file was fully created and is ready for processing.
                    Defaults to 500ms.
                    Accepts milliseconds as long.
                    Example: -wdpi 1_000
                    """)
    private long watchdogPollIntervalMs;

    @CommandLine.Option(names = {"-wdsc", "--watchdog-stable-checks"}, description =
            """
                    Changes how many consecutive unchanged size readings are required before a file counts as finished.
                    Defaults to 3.
                    Accepts an integer.
                    Example: -wdsc 2
                    """)
    private int watchdogRequiredStableChecks;

    @CommandLine.Option(names = {"-wdto", "--watchdog-timeout"}, description =
            """
                    Changes how long the program waits on a single file before giving up on it.
                    Defaults to 600000 (10 minutes).
                    Accepts milliseconds as long.
                    Example for 20 minutes: -wdto 1200000
                    """)
    private long watchdogTimeoutMs;

    @CommandLine.Option(names = {"-eocr", "--end-of-cycle-report"}, description =
            """
                    Enables end of processing cycle reporting. After each processed file, a detailed report will be
                    printed to the console, saved as text file or both.
                    Disabled by default.
                    Accepts the following values: CONSOLE, FILE, BOTH
                    Example: -eocr FILE
                    """)
    private GlobalConfig.EndOfCycleReporting endOfCycleReport;

    @CommandLine.Option(names = {"-mot", "--move-original-to"}, description =
            """
                    Moves original input file into specified directory. Such directory can be a trash/recycle bin
                    or any other directory within file system.
                    Disabled by default.
                    Accepts valid system-specific path.
                    Example for linux: -mot trash:///
                    Example for Windows: C:\\$Recycle.Bin
                    """)
    private Path moveOriginalTo;

    @CommandLine.Option(names = {"-sst", "--show-stack-trace"}, description =
            """
                    Shows full stack trace on errors. This is used to diagnose issues with the software.
                    Disabled by default.
                    Example: -sst
                    """)
    private boolean showStackTrace;

    @CommandLine.Spec
    CommandLine.Model.CommandSpec spec;

    /**
     * Resolves the subcommand name of a plugin CLI from its PicoCLI @Command annotation.
     * NOTE! The class of the specified object must be annotated with @Command.
     * @param cmd Plugin CLI instance.
     * @return Command name declared in the annotation, e.g. "image".
     * @throws NullPointerException If the object's class isn't annotated with @Command.
     * @since 0.2
     */
    static String getCommandName(Object cmd) {
        return cmd.getClass().getAnnotation(Command.class).name();
    }

    /**
     * Main CLI entry point, invoked by PicoCLI once the arguments are parsed.
     * First runs every registered plugin CLI, so that each plugin pushes its parsed options
     * into the plugin registry. Then, for each input path, applies the parsed global options
     * to {@link GlobalConfig} and disarms the file using a new {@link MediaApp} instance.
     * The global config is released once all inputs are processed.
     * <p>
     * In detect mime mode ({@code -dm}), the detected MIME type is logged and the file is not
     * processed. In watchdog mode ({@code -wd}), this method keeps watching the folder of the
     * first path and doesn't get to any later ones.
     * <p>
     * Global options are re-applied for every input, and the config is not reset between inputs.
     * @throws IllegalArgumentException if a config setter rejects an option value
     * @throws dev.n0153.app.core.exceptions.DisarmException if processing a file fails and the
     *         matching skip option ({@code -su} or {@code -sc}) isn't enabled
     * @throws NullPointerException if no input paths were given
     * @since 0.2
     */
    public void run() {
        // related plugin auto-detection
        Map<String, Runnable> cliRegistry = registry.getCliRegistry();
        for (Map.Entry<String, Runnable> entry : cliRegistry.entrySet()) {
            entry.getValue().run();
        }
        for (Path input : inputPath) {
            logger.info("Specified path: {}", input);
            if (outputPath != null) {
                globalConfig.setGeneralOutputPath(this.outputPath);
            }
            if (deleteOriginal) {
                globalConfig.setKeepOriginal(false);
            }
            if (benchmark) {
                globalConfig.setBenchmarking(true);
            }
            if (skipUnsupported) {
                globalConfig.setSkipUnsupported(true);
            }
            if (skipCrashed) {
                globalConfig.setSkipCrashed(true);
            }
            if (verboseErrors != null) {
                globalConfig.setVerboseErrors(verboseErrors);
            }
            if(trackTime) {
                globalConfig.setTrackTime(false);
            }
            if (reportsPath != null) {
                globalConfig.setReportsOutputPath(reportsPath);
            }
            if (detectMime) {
                logger.info(Utils.getMimeFromSignature(input));
                continue;
            }
            if(allowInputFromRoot) {
                globalConfig.setRestrictInputFromRoot(true);
            }
            if (deleteResult) {
                globalConfig.setDeleteResult(true);
            }
            if (targetFileLength > 0) {
                globalConfig.setTargetFileLength(targetFileLength);
            }
            if (idLength > 0) {
                globalConfig.setIDLength(idLength);
            }
            if (mimeLength > 0) {
                globalConfig.setMimeLength(mimeLength);
            }
            if (logLevel != null) {
                this.globalConfig.setLogLevel(logLevel);
                if (logLevel.equals(GlobalConfig.LoggingLevels.OFF)) {
                    Utils.setDisarmLogging(Level.OFF);
                    Utils.setJaveLogging(Level.OFF);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.FATAL)) {
                    Utils.setDisarmLogging(Level.FATAL);
                    Utils.setJaveLogging(Level.FATAL);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.ERROR)) {
                    Utils.setDisarmLogging(Level.ERROR);
                    Utils.setJaveLogging(Level.ERROR);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.WARN)) {
                    Utils.setDisarmLogging(Level.WARN);
                    Utils.setJaveLogging(Level.WARN);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.INFO)) {
                    Utils.setDisarmLogging(Level.INFO);
                    Utils.setJaveLogging(Level.INFO);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.DEBUG)) {
                    Utils.setDisarmLogging(Level.DEBUG);
                    Utils.setJaveLogging(Level.DEBUG);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.TRACE)) {
                    Utils.setDisarmLogging(Level.TRACE);
                    Utils.setJaveLogging(Level.TRACE);
                }
                if (logLevel.equals(GlobalConfig.LoggingLevels.ALL)) {
                    Utils.setDisarmLogging(Level.ALL);
                    Utils.setJaveLogging(Level.ALL);
                }
            }
            if (randomCharactersTitle) {
                this.globalConfig.setRandomCharactersTitle(true);
            }
            if (sampleSize > 0) {
                this.globalConfig.setSampleSizeInBytes(sampleSize);
            }
            if (maxControlCharacterRatio > 0) {
                this.globalConfig.setMaxControlCharacterRatio(maxControlCharacterRatio);
            }
            if (minUtf16NulRatio > 0) {
                this.globalConfig.setMinUtf16NulRatio(minUtf16NulRatio);
            }
            if (minUtf32BasicPlaneRatio > 0) {
                this.globalConfig.setMinUtf32BasicPlaneRatio(minUtf32BasicPlaneRatio);
            }
            if (watchdog) {
                this.globalConfig.setWatchdog(true);
            }
            if (watchdogPollIntervalMs > 0) {
                this.globalConfig.setWatchdogPollIntervalMs(watchdogPollIntervalMs);
            }
            if (watchdogRequiredStableChecks > 0) {
                this.globalConfig.setWatchdogRequiredStableChecks(watchdogRequiredStableChecks);
            }
            if (watchdogTimeoutMs > 0) {
                this.globalConfig.setWatchdogTimeoutMs(watchdogTimeoutMs);
            }
            if (endOfCycleReport != null) {
                this.globalConfig.setEndOfCycleReport(endOfCycleReport);
            }
            if (moveOriginalTo != null) {
                this.globalConfig.setMoveOriginalTo(moveOriginalTo);
            }
            if (showStackTrace) {
                Main.setShowStackTrace(true);
            }
            // finalise parameters
            MediaApp app = new MediaApp(registry, globalConfig);
            // runners
            app.fileDisarm(input);
        }
        globalConfig.release();
    }
}
