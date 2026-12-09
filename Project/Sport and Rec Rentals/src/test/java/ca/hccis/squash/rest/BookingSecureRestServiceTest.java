package ca.hccis.squash.rest;

import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import ca.hccis.squash.security.SecurityHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the OAuth secured booking get all service. The token check
 * (401) is done by Spring Security before the method is called, so these tests
 * call the service directly with a verified token and check the email rule in
 * SecurityHelper that @PreAuthorize uses (403 when it returns false).
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
@ExtendWith(MockitoExtension.class)
class BookingSecureRestServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private BookingSecureRestService bookingSecureRestService;

    /**
     * Build a token like the one Spring Security creates from a Google ID token.
     *
     * @param email Email claim of the token
     * @return Token with the email claim
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    private Jwt buildJwt(String email) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .issuer("https://accounts.google.com")
                .claim("email", email)
                .build();
    }

    /**
     * An authenticated caller gets 200 with the bookings.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void getAll_authenticated_returns200WithBookings() {
        Booking booking = new Booking();
        booking.setId(1);
        when(bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc()).thenReturn(List.of(booking));

        ResponseEntity<List<Booking>> response = bookingSecureRestService.getAll(buildJwt("student@gmail.com"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    /**
     * The @PreAuthorize rule allows gmail.com emails and rejects others (403).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void securityHelper_allowsGmailAndRejectsOtherEmails() {
        SecurityHelper securityHelper = new SecurityHelper();

        assertTrue(securityHelper.hasAllowedEmail(buildJwt("student@gmail.com")));
        assertFalse(securityHelper.hasAllowedEmail(buildJwt("someone@example.com")));
    }
}
