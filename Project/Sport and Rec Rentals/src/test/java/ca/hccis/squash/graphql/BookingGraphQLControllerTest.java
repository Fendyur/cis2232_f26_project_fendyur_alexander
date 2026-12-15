package ca.hccis.squash.graphql;

import ca.hccis.squash.exception.BookingValidationException;
import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the booking GraphQL controller with a mocked repository
 * (Mockito, like the template's REST test) and the real Bean Validation
 * validator. No Spring context or database is needed.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 * @modifiedby Claude (AI) 2026-12-15 Added a test for the sprint 5 no double booking rule in the
 * addBooking mutation.
 */
@ExtendWith(MockitoExtension.class)
class BookingGraphQLControllerTest {

    @Mock
    private BookingRepository bookingRepository;

    private ValidatorFactory validatorFactory;
    private BookingGraphQLController bookingGraphQLController;

    /**
     * Create the controller with the mocked repository before each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @BeforeEach
    void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        bookingGraphQLController = new BookingGraphQLController(bookingRepository, validatorFactory.getValidator());
    }

    /**
     * Close the validator factory after each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    /**
     * Build a valid booking input for a week from today.
     *
     * @return Valid input (Small Rec Room with a birthday)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    private BookingInput buildValidInput() {
        BookingInput input = new BookingInput();
        input.setBookingName("Sam Smith");
        input.setRoomType("Small Rec Room");
        input.setBookingDate(LocalDate.now().plusDays(7).toString());
        input.setStartTime("10:00");
        input.setEndTime("12:00");
        input.setGroupNum(8);
        input.setBirthday(true);
        input.setPhone("(902) 555-1234");
        input.setEmail("sam@example.com");
        return input;
    }

    /**
     * addBooking calculates the prices before saving (Small Rec Room 60 +
     * birthday 75 = 135, tax 20.25, total 155.25).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void addBooking_valid_calculatesPricesAndSaves() {
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking savedBooking = invocation.getArgument(0);
            savedBooking.setId(10);
            return savedBooking;
        });

        Booking savedBooking = bookingGraphQLController.addBooking(buildValidInput());

        assertEquals(10, savedBooking.getId());
        assertEquals(60.00, savedBooking.getBasePrice());
        assertEquals(75.00, savedBooking.getBirthdayCost());
        assertEquals(20.25, savedBooking.getTax());
        assertEquals(155.25, savedBooking.getTotalPrice());
        assertEquals(false, savedBooking.isEquipmentNeeded());
    }

    /**
     * addBooking with invalid values throws a validation exception listing the
     * fields and does not save.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void addBooking_invalid_throwsValidationExceptionAndDoesNotSave() {
        BookingInput input = buildValidInput();
        input.setEmail("");
        input.setBookingDate(LocalDate.now().minusDays(1).toString());

        BookingValidationException exception = assertThrows(BookingValidationException.class,
                () -> bookingGraphQLController.addBooking(input));

        assertEquals("Email is required", exception.getFieldErrors().get("email"));
        assertEquals("Booking date can not be in the past for a new booking",
                exception.getFieldErrors().get("bookingDate"));
        assertTrue(exception.getMessage().startsWith("Validation failed: "));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * The bookings query returns the bookings from the repository and the
     * booking query returns null for an id that does not exist.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void bookingQueries_returnListAndNullWhenMissing() {
        Booking booking = new Booking();
        booking.setId(1);
        when(bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc()).thenReturn(List.of(booking));
        when(bookingRepository.findById(999)).thenReturn(Optional.empty());

        assertEquals(1, bookingGraphQLController.bookings().size());
        assertNull(bookingGraphQLController.booking(999));
    }

    /**
     * addBooking for a room that is already booked at an overlapping time on
     * the date throws a validation exception with the double booking message
     * on startTime and does not save.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    //Claude (AI) 2026-12-15 Sprint 5 no double booking through GraphQL
    @Test
    void addBooking_overlapping_throwsValidationExceptionAndDoesNotSave() {
        BookingInput input = buildValidInput();
        Booking existing = new Booking();
        existing.setId(3);
        existing.setRoomType("Small Rec Room");
        existing.setBookingDate(input.getBookingDate());
        existing.setStartTime("11:00");
        existing.setEndTime("13:00");
        when(bookingRepository.findByRoomTypeAndBookingDate("Small Rec Room", input.getBookingDate()))
                .thenReturn(List.of(existing));

        BookingValidationException exception = assertThrows(BookingValidationException.class,
                () -> bookingGraphQLController.addBooking(input));

        assertEquals("Small Rec Room is already booked from 11:00 to 13:00 on " + input.getBookingDate()
                + " (booking #3)", exception.getFieldErrors().get("startTime"));
        verify(bookingRepository, never()).save(any(Booking.class));
    }
}
