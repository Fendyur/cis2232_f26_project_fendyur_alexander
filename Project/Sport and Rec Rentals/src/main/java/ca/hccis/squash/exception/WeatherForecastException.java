package ca.hccis.squash.exception;

/**
 * Thrown when the Open-Meteo weather forecast can not be loaded: the API can
 * not be reached, it returns an HTTP status other than 200, it returns an error
 * ("error": true with a "reason") or the JSON can not be read. The message is
 * a friendly message that can be shown on the Weather page (no stack trace);
 * the technical cause is kept for the log.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class WeatherForecastException extends Exception {

    /**
     * Create the exception with a friendly message.
     *
     * @param message Message that can be shown to the user
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public WeatherForecastException(String message) {
        super(message);
    }

    /**
     * Create the exception with a friendly message and the technical cause.
     *
     * @param message Message that can be shown to the user
     * @param cause   Exception that caused the problem (for the log)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public WeatherForecastException(String message, Throwable cause) {
        super(message, cause);
    }
}
