package ca.hccis.squash.bo;

import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the booking business validation (real calendar date, date
 * today or later on add / any date on edit, end time after start time). A fixed
 * "today" is used so the tests do not depend on the date they are run.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 19/11/2026
 * @modifiedby Claude (AI) 2026-12-15 Added tests for the sprint 5 operating hours and no double
 * booking rules; validateBooking now gets a mocked repository for the double booking lookup.
 * These are extra tests, not part of the four required sprint 5 unit tests.
 */
class BookingValidationBOTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 19);
    private static final boolean ADD = true;
    private static final boolean EDIT = false;

    //Claude (AI) 2026-12-15 Mocked repository for the no double booking lookup (no database needed)
    private BookingRepository bookingRepository;

    /**
     * Create the mocked repository before each test (it returns an empty list
     * of bookings unless a test says otherwise).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
    }

    /**
     * Build a valid booking for the given date and times.
     *
     * @param bookingDate Booking date
     * @param startTime   Start time
     * @param endTime     End time
     * @return Booking
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    private Booking buildBooking(String bookingDate, String startTime, String endTime) {
        Booking booking = new Booking();
        booking.setBookingDate(bookingDate);
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        return booking;
    }

    /**
     * On add, today and future dates are allowed.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void addAllowsTodayAndFutureDates() {
        assertNull(BookingValidationBO.validateBookingDate("2026-11-19", ADD, TODAY));
        assertNull(BookingValidationBO.validateBookingDate("2026-11-20", ADD, TODAY));
        assertNull(BookingValidationBO.validateBookingDate("2028-02-29", ADD, TODAY));
    }

    /**
     * On add, a past date is rejected.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void addRejectsPastDate() {
        assertEquals(BookingValidationBO.MESSAGE_DATE_IN_PAST,
                BookingValidationBO.validateBookingDate("2026-11-18", ADD, TODAY));
        assertEquals(BookingValidationBO.MESSAGE_DATE_IN_PAST,
                BookingValidationBO.validateBookingDate("2026-10-03", ADD, TODAY));
    }

    /**
     * On edit, any real date is allowed, including past dates (sample data).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void editAllowsPastDate() {
        assertNull(BookingValidationBO.validateBookingDate("2026-10-03", EDIT, TODAY));
        assertNull(BookingValidationBO.validateBookingDate("2020-01-01", EDIT, TODAY));
        assertNull(BookingValidationBO.validateBookingDate("2027-06-15", EDIT, TODAY));
    }

    /**
     * Dates that are not on the calendar are rejected on add and on edit.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void invalidCalendarDateRejected() {
        assertEquals(BookingValidationBO.MESSAGE_DATE_NOT_REAL,
                BookingValidationBO.validateBookingDate("2027-02-30", ADD, TODAY));
        assertEquals(BookingValidationBO.MESSAGE_DATE_NOT_REAL,
                BookingValidationBO.validateBookingDate("2027-02-30", EDIT, TODAY));
        assertEquals(BookingValidationBO.MESSAGE_DATE_NOT_REAL,
                BookingValidationBO.validateBookingDate("2027-02-29", ADD, TODAY)); //not a leap year
        assertEquals(BookingValidationBO.MESSAGE_DATE_NOT_REAL,
                BookingValidationBO.validateBookingDate("2027-13-01", EDIT, TODAY));
        assertEquals(BookingValidationBO.MESSAGE_DATE_NOT_REAL,
                BookingValidationBO.validateBookingDate(null, EDIT, TODAY));
    }

    /**
     * The end time must be after the start time.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void endTimeMustBeAfterStartTime() {
        assertNull(BookingValidationBO.validateEndTime("13:00", "16:00"));
        assertNull(BookingValidationBO.validateEndTime("09:59", "10:00"));
        assertEquals(BookingValidationBO.MESSAGE_END_NOT_AFTER_START,
                BookingValidationBO.validateEndTime("16:00", "13:00"));
        assertEquals(BookingValidationBO.MESSAGE_END_NOT_AFTER_START,
                BookingValidationBO.validateEndTime("13:00", "13:00"));
        assertEquals(BookingValidationBO.MESSAGE_TIME_NOT_REAL,
                BookingValidationBO.validateEndTime("25:00", "13:00"));
    }

    /**
     * validateBooking adds the errors to the binding result on the right fields.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void validateBookingAddsFieldErrors() {
        Booking booking = buildBooking("2026-11-01", "18:00", "17:00");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");

        int errorCount = BookingValidationBO.validateBooking(booking, ADD, TODAY, bookingRepository, bindingResult);

        assertEquals(2, errorCount);
        assertEquals(BookingValidationBO.MESSAGE_DATE_IN_PAST,
                bindingResult.getFieldError("bookingDate").getDefaultMessage());
        assertEquals(BookingValidationBO.MESSAGE_END_NOT_AFTER_START,
                bindingResult.getFieldError("endTime").getDefaultMessage());
    }

    /**
     * The same past booking is valid when it is edited.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void validateBookingEditOfPastBookingIsValid() {
        Booking booking = buildBooking("2026-10-03", "13:00", "16:00");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");

        int errorCount = BookingValidationBO.validateBooking(booking, EDIT, TODAY, bookingRepository, bindingResult);

        assertEquals(0, errorCount);
        assertFalse(bindingResult.hasErrors());
    }

    /**
     * A business rule is skipped when its field already has an annotation error,
     * so only one message is shown for the field.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void validateBookingSkipsFieldsWithExistingErrors() {
        Booking booking = buildBooking("bad", "18:00", "17:00");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");
        bindingResult.rejectValue("bookingDate", "Pattern", "Booking date must be in the format yyyy-mm-dd");

        int errorCount = BookingValidationBO.validateBooking(booking, ADD, TODAY, bookingRepository, bindingResult);

        assertEquals(1, errorCount); //only the end time error was added
        assertEquals(1, bindingResult.getFieldErrorCount("bookingDate"));
        assertTrue(bindingResult.hasFieldErrors("endTime"));
    }

    //------------------------------------------------------------------------
    //Claude (AI) 2026-12-15 Sprint 5 business rules: operating hours and no double booking
    //------------------------------------------------------------------------

    /**
     * Build a saved booking for a room, date and times.
     *
     * @param id          ID of the saved booking
     * @param roomType    Room type
     * @param bookingDate Booking date
     * @param startTime   Start time
     * @param endTime     End time
     * @return Booking
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    private Booking buildRoomBooking(Integer id, String roomType, String bookingDate, String startTime,
                                     String endTime) {
        Booking booking = buildBooking(bookingDate, startTime, endTime);
        booking.setId(id);
        booking.setRoomType(roomType);
        return booking;
    }

    /**
     * Times from 08:00 to 22:00 (both included) are inside the operating hours;
     * earlier or later times are rejected.
     *
     * @param time     Start or end time
     * @param expected Expected message ("" for no error)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @ParameterizedTest(name = "{0} -> ''{1}''")
    @CsvSource({
            "08:00, ''",
            "13:30, ''",
            "22:00, ''",
            "07:59, Bookings must be between 08:00 and 22:00",
            "07:00, Bookings must be between 08:00 and 22:00",
            "22:01, Bookings must be between 08:00 and 22:00",
            "23:00, Bookings must be between 08:00 and 22:00",
            "00:00, Bookings must be between 08:00 and 22:00"
    })
    void validateOperatingHours(String time, String expected) {
        String message = BookingValidationBO.validateOperatingHours(time);
        assertEquals(expected.isEmpty() ? null : expected, message);
    }

    /**
     * validateBooking puts the operating hours errors on the start and end
     * time fields.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void validateBookingOutsideOperatingHoursAddsStartAndEndErrors() {
        Booking booking = buildRoomBooking(null, "Gym", "2026-12-01", "07:00", "22:30");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");

        int errorCount = BookingValidationBO.validateBooking(booking, ADD, TODAY, bookingRepository, bindingResult);

        assertEquals(2, errorCount);
        assertEquals(BookingValidationBO.MESSAGE_OUTSIDE_OPERATING_HOURS,
                bindingResult.getFieldError("startTime").getDefaultMessage());
        assertEquals(BookingValidationBO.MESSAGE_OUTSIDE_OPERATING_HOURS,
                bindingResult.getFieldError("endTime").getDefaultMessage());
        //The double booking lookup is skipped when the times already have errors
        verify(bookingRepository, never()).findByRoomTypeAndBookingDate(any(), any());
    }

    /**
     * A booking that starts or ends inside another booking of the same room on
     * the same date, or covers it, overlaps; a different room or date does not.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void findOverlappingBookingDetectsOverlaps() {
        Booking existing = buildRoomBooking(2, "Gym", "2026-12-05", "18:00", "20:00");
        List<Booking> existingBookings = List.of(existing);

        assertSame(existing, BookingValidationBO.findOverlappingBooking(
                buildRoomBooking(null, "Gym", "2026-12-05", "19:00", "21:00"), existingBookings));
        assertSame(existing, BookingValidationBO.findOverlappingBooking(
                buildRoomBooking(null, "Gym", "2026-12-05", "17:00", "18:30"), existingBookings));
        assertSame(existing, BookingValidationBO.findOverlappingBooking(
                buildRoomBooking(null, "Gym", "2026-12-05", "17:00", "21:00"), existingBookings));
        assertSame(existing, BookingValidationBO.findOverlappingBooking(
                buildRoomBooking(null, "Gym", "2026-12-05", "18:00", "20:00"), existingBookings));
        assertNull(BookingValidationBO.findOverlappingBooking(
                buildRoomBooking(null, "Party Room", "2026-12-05", "18:00", "20:00"), existingBookings));
        assertNull(BookingValidationBO.findOverlappingBooking(
                buildRoomBooking(null, "Gym", "2026-12-06", "18:00", "20:00"), existingBookings));
    }

    /**
     * Back to back bookings (one ends when the next starts) are allowed.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void validateNoDoubleBookingAllowsBackToBack() {
        List<Booking> existingBookings = List.of(buildRoomBooking(3, "Small Rec Room", "2026-12-08", "10:00", "12:00"));

        assertNull(BookingValidationBO.validateNoDoubleBooking(
                buildRoomBooking(null, "Small Rec Room", "2026-12-08", "12:00", "14:00"), existingBookings));
        assertNull(BookingValidationBO.validateNoDoubleBooking(
                buildRoomBooking(null, "Small Rec Room", "2026-12-08", "08:00", "10:00"), existingBookings));
    }

    /**
     * When a booking is edited it is not compared with itself, but it is still
     * compared with the other bookings of the room.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void validateNoDoubleBookingEditExcludesSelf() {
        Booking saved = buildRoomBooking(2, "Gym", "2026-10-05", "18:00", "20:00");
        Booking other = buildRoomBooking(9, "Gym", "2026-10-05", "20:00", "21:00");

        //Edit booking #2 without changing the times: only overlaps with itself
        assertNull(BookingValidationBO.validateNoDoubleBooking(
                buildRoomBooking(2, "Gym", "2026-10-05", "18:00", "20:00"), List.of(saved, other)));

        //Edit booking #2 to end later: now overlaps booking #9
        assertEquals("Gym is already booked from 20:00 to 21:00 on 2026-10-05 (booking #9)",
                BookingValidationBO.validateNoDoubleBooking(
                        buildRoomBooking(2, "Gym", "2026-10-05", "18:00", "20:30"), List.of(saved, other)));
    }

    /**
     * validateBooking looks up the bookings for the room and date with the
     * repository and puts the double booking error on the start time field.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void validateBookingDoubleBookingAddsStartTimeError() {
        when(bookingRepository.findByRoomTypeAndBookingDate("Gym", "2026-12-05"))
                .thenReturn(List.of(buildRoomBooking(2, "Gym", "2026-12-05", "18:00", "20:00")));
        Booking booking = buildRoomBooking(null, "Gym", "2026-12-05", "19:00", "21:00");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");

        int errorCount = BookingValidationBO.validateBooking(booking, ADD, TODAY, bookingRepository, bindingResult);

        assertEquals(1, errorCount);
        assertEquals("Gym is already booked from 18:00 to 20:00 on 2026-12-05 (booking #2)",
                bindingResult.getFieldError("startTime").getDefaultMessage());
        verify(bookingRepository).findByRoomTypeAndBookingDate("Gym", "2026-12-05");
    }
}
