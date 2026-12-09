package ca.hccis.squash.rest;

import ca.hccis.squash.config.OpenApiConfig;
import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * OAuth 2 secured copy of the booking get all service (sprint 4). It is under
 * /apisecure/** so SecurityConfig requires a valid Google ID token (JWT) sent
 * as "Authorization: Bearer &lt;token&gt;" (401 without one or with an invalid
 * one), and @PreAuthorize uses SecurityHelper to check the email in the token
 * (403 if the email is not allowed). This follows TestSecureRestController.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
@RestController
@RequestMapping(BookingSecureRestService.BASE_PATH)
@Tag(name = "Bookings (secured)", description = "Booking services that need a Google ID token (OAuth 2 bearer JWT)")
public class BookingSecureRestService {

    public static final String BASE_PATH = "/apisecure/BookingService/v1/bookings";

    private static final Logger logger = LoggerFactory.getLogger(BookingSecureRestService.class);

    private final BookingRepository bookingRepository;

    /**
     * Create the service with the booking repository.
     *
     * @param bookingRepository Repository for the booking table
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Autowired
    public BookingSecureRestService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    /**
     * Get all of the bookings for an authenticated user with an allowed email.
     *
     * @param jwt Verified Google ID token of the caller
     * @return 200 with the bookings, or 204 No Content if there are no bookings
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@securityHelper.hasAllowedEmail(authentication.principal)")
    @Operation(summary = "Get all bookings (OAuth secured)",
            description = "Same as GET /api/BookingService/v1/bookings but needs a Google ID token in the "
                    + "Authorization header (Bearer). Use the Authorize button to paste the token.",
            security = @SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME_BEARER))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of bookings",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Booking.class)))),
            @ApiResponse(responseCode = "204", description = "There are no bookings", content = @Content),
            @ApiResponse(responseCode = "401", description = "No token, or the token is not a valid Google ID token",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "The email in the token is not allowed",
                    content = @Content)
    })
    public ResponseEntity<List<Booking>> getAll(@AuthenticationPrincipal Jwt jwt) {
        List<Booking> bookings = bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc();

        //Log who called the secured service (the token was verified by Spring Security)
        logger.info("Secured get all bookings by {}: {}", jwt != null ? jwt.getClaimAsString("email") : null,
                bookings.size());
        if (bookings.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(bookings);
    }
}
