package ca.hccis.squash.rest;

import ca.hccis.squash.exception.BookingNotFoundException;
import ca.hccis.squash.exception.BookingValidationException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns the errors of the booking REST services into JSON responses with the
 * right HTTP status code (400 Bad Request for invalid data or malformed JSON,
 * 404 Not Found for a missing booking). It only applies to the booking REST
 * services so the squash template services keep their behaviour.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
@RestControllerAdvice(assignableTypes = {BookingRestService.class, BookingSecureRestService.class})
public class BookingRestExceptionHandler {

    public static final String ERROR_MALFORMED_JSON = "Malformed JSON request";
    public static final String ERROR_INVALID_PARAMETER = "Invalid parameter";

    private static final Logger logger = LoggerFactory.getLogger(BookingRestExceptionHandler.class);

    /**
     * A booking failed validation: 400 with the message for each field.
     *
     * @param exception Validation exception with the field errors
     * @param request   Current request (for the path)
     * @return 400 Bad Request with the field errors
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @ExceptionHandler(BookingValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(BookingValidationException exception,
                                                             HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, BookingValidationException.MESSAGE_VALIDATION_FAILED,
                exception.getMessage(), request, exception.getFieldErrors());
    }

    /**
     * There is no booking with the requested id: 404.
     *
     * @param exception Not found exception
     * @param request   Current request (for the path)
     * @return 404 Not Found
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @ExceptionHandler(BookingNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(BookingNotFoundException exception,
                                                           HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, HttpStatus.NOT_FOUND.getReasonPhrase(),
                exception.getMessage(), request, null);
    }

    /**
     * The request body could not be read (malformed JSON, or a value of the
     * wrong type such as "groupNum":"abc"): 400. When the field can be found the
     * error is also listed under fieldErrors.
     *
     * @param exception Exception from the JSON message converter
     * @param request   Current request (for the path)
     * @return 400 Bad Request
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleNotReadable(HttpMessageNotReadableException exception,
                                                              HttpServletRequest request) {
        logger.info("Booking REST request body could not be read: {}", exception.getMessage());
        Map<String, String> fieldErrors = null;

        //Find the field name from the Jackson exception (e.g. groupNum) if there is one
        if (exception.getCause() instanceof JacksonException jacksonException
                && !jacksonException.getPath().isEmpty()) {
            String fieldName = jacksonException.getPath().stream()
                    .map(reference -> reference.getPropertyName() != null
                            ? reference.getPropertyName() : String.valueOf(reference.getIndex()))
                    .collect(Collectors.joining("."));
            fieldErrors = new LinkedHashMap<>();
            fieldErrors.put(fieldName, "Value is not the right type for " + fieldName);
        }
        return buildResponse(HttpStatus.BAD_REQUEST, ERROR_MALFORMED_JSON,
                "The request body is missing or is not valid JSON for a booking", request, fieldErrors);
    }

    /**
     * A path variable is the wrong type (e.g. /bookings/abc): 400.
     *
     * @param exception Type mismatch exception
     * @param request   Current request (for the path)
     * @return 400 Bad Request
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
                                                               HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ERROR_INVALID_PARAMETER,
                "'" + exception.getValue() + "' is not a valid value for " + exception.getName(), request, null);
    }

    /**
     * Build the JSON error response.
     *
     * @param status      HTTP status to return
     * @param error       Short description of the error
     * @param message     Details of the error
     * @param request     Current request (for the path)
     * @param fieldErrors Field errors, or null
     * @return Response with the status and the error body
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    private ResponseEntity<ApiErrorResponse> buildResponse(HttpStatus status, String error, String message,
                                                           HttpServletRequest request,
                                                           Map<String, String> fieldErrors) {
        ApiErrorResponse body = new ApiErrorResponse(status.value(), error, message, request.getRequestURI(),
                fieldErrors);
        return ResponseEntity.status(status).body(body);
    }
}
