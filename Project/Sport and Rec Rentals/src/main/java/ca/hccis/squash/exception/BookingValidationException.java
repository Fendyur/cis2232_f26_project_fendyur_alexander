package ca.hccis.squash.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Thrown by the booking web services (REST and GraphQL) when a booking does
 * not pass the annotation or business validation. It holds the message for
 * each field so it can be returned to the client (400 Bad Request for REST, a
 * GraphQL error for GraphQL). Nothing is saved when it is thrown.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
public class BookingValidationException extends RuntimeException {

    public static final String MESSAGE_VALIDATION_FAILED = "Validation failed";

    private final Map<String, String> fieldErrors;

    /**
     * Create the exception with the field errors.
     *
     * @param fieldErrors Map of field name to error message
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    public BookingValidationException(Map<String, String> fieldErrors) {
        super(buildMessage(fieldErrors));
        this.fieldErrors = new LinkedHashMap<>(fieldErrors);
    }

    /**
     * Build a one line message listing every field error, e.g.
     * "Validation failed: email - Email is required; groupNum - Group size is required".
     *
     * @param fieldErrors Map of field name to error message
     * @return Message for the exception
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    private static String buildMessage(Map<String, String> fieldErrors) {
        String fieldMessages = fieldErrors.entrySet().stream()
                .map(entry -> entry.getKey() + " - " + entry.getValue())
                .collect(Collectors.joining("; "));
        return MESSAGE_VALIDATION_FAILED + (fieldMessages.isEmpty() ? "" : ": " + fieldMessages);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
