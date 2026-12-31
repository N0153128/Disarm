package dev.n0153.app.core.exceptions;

/**
 * Signals that a media duration is invalid. Carries the detected duration as text, which is
 * also added to the message. Not currently thrown anywhere.
 * @since 0.2
 */
public class InvalidDurationException extends DisarmException {

    private final String detectedString;

    /**
     * Creates an exception for the given duration.
     * @param message what went wrong
     * @param string the detected duration, as text
     * @since 0.2
     */
    public InvalidDurationException(String message, String string) {
        super(message);
        this.detectedString = string;
    }

    /**
     * Creates an exception for the given duration, keeping the original cause.
     * @param message what went wrong
     * @param string the detected duration, as text
     * @param cause the exception that caused the failure
     * @since 0.2
     */
    public InvalidDurationException(String message, String string, Throwable cause) {
        super(message, cause);
        this.detectedString = string;
    }

    /**
     * Returns the detected duration that was invalid.
     * @return the detected duration, as text
     * @since 0.2
     */
    public String getDetectedString() {
        return detectedString;
    }

    /**
     * Returns the message followed by the detected duration, as
     * {@code message[detectedString: duration]}.
     * @return the message, including the detected duration
     * @since 0.2
     */
    @Override
    public String getMessage() {
        return super.getMessage() + "[detectedString: " + detectedString + "]";
    }
}
