package ca.hccis.squash.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * JSON body returned by the booking REST services when a request fails, e.g.
 * <pre>
 * {"status":400,"error":"Validation failed","message":"...","path":"/api/BookingService/v1/bookings",
 *  "fieldErrors":{"email":"Email is required"}}
 * </pre>
 * fieldErrors is only included for validation errors.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
@Schema(name = "ApiErrorResponse", description = "Error returned by the booking REST services")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiErrorResponse {

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Short description of the error", example = "Validation failed")
    private String error;

    @Schema(description = "Details of the error", example = "Validation failed: email - Email is required")
    private String message;

    @Schema(description = "Path of the request", example = "/api/BookingService/v1/bookings")
    private String path;

    @Schema(description = "Message for each field that failed validation (400 only)",
            example = "{\"email\":\"Email is required\",\"bookingDate\":\"Booking date can not be in the past for a new booking\"}")
    private Map<String, String> fieldErrors;

    /**
     * Create an empty error response (used by the JSON mapper).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    public ApiErrorResponse() {
    }

    /**
     * Create an error response.
     *
     * @param status      HTTP status code
     * @param error       Short description of the error
     * @param message     Details of the error
     * @param path        Path of the request
     * @param fieldErrors Field errors, or null if not a validation error
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    public ApiErrorResponse(int status, String error, String message, String path, Map<String, String> fieldErrors) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.fieldErrors = fieldErrors;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    public void setFieldErrors(Map<String, String> fieldErrors) {
        this.fieldErrors = fieldErrors;
    }
}
