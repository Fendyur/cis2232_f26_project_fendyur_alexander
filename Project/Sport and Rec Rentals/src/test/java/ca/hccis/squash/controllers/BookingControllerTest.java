package ca.hccis.squash.controllers;

import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the booking MVC controller (sprint 5). The controller methods
 * are called directly with a Mockito mock of the repository, so no Spring
 * context, view rendering or database is needed. These are extra tests, they
 * are not part of the four required sprint 5 unit tests.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 15/12/2026
 */
class BookingControllerTest {

    private static final String VIEW_LIST = "booking/list";
    private static final String VIEW_ADD = "booking/add";

    private BookingRepository bookingRepository;
    private BookingController bookingController;

    /**
     * Create the mocked repository and the controller before each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        bookingController = new BookingController(bookingRepository);
    }

    /**
     * Build a booking with an id and a booking name.
     *
     * @param id          ID of the booking
     * @param bookingName Booking name
     * @return Booking
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    private Booking buildBooking(int id, String bookingName) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setBookingName(bookingName);
        return booking;
    }

    /**
     * Searching for a booking name uses the repository search method with the
     * trimmed text, shows the matches and keeps the text for the search box.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void list_withSearchText_usesRepositorySearchMethod() {
        List<Booking> matches = List.of(buildBooking(14, "Ella Pineau"), buildBooking(17, "Ella Pineau"));
        when(bookingRepository.findByBookingNameContainingIgnoreCaseOrderByBookingDateAscStartTimeAscIdAsc("ella"))
                .thenReturn(matches);
        ExtendedModelMap model = new ExtendedModelMap();

        String view = bookingController.list("  ella ", model);

        assertEquals(VIEW_LIST, view);
        assertEquals(matches, model.getAttribute("bookings"));
        assertEquals("ella", model.getAttribute(BookingController.MODEL_SEARCH_BOOKING_NAME));
        assertEquals("2 bookings found for 'ella'", model.getAttribute(BookingController.MODEL_SEARCH_MESSAGE));
        verify(bookingRepository, never()).findAllByOrderByBookingDateAscStartTimeAscIdAsc();
    }

    /**
     * A search with no matches shows the "No bookings found" message.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void list_withSearchTextNoMatches_showsNoBookingsMessage() {
        when(bookingRepository.findByBookingNameContainingIgnoreCaseOrderByBookingDateAscStartTimeAscIdAsc("zzz"))
                .thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        bookingController.list("zzz", model);

        assertEquals(List.of(), model.getAttribute("bookings"));
        assertEquals("No bookings found for 'zzz'", model.getAttribute(BookingController.MODEL_SEARCH_MESSAGE));
    }

    /**
     * A blank (or missing) search shows all of the bookings and no search
     * message.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void list_blankSearch_showsAllBookings() {
        List<Booking> allBookings = List.of(buildBooking(1, "Jane Doe"));
        when(bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc()).thenReturn(allBookings);
        ExtendedModelMap model = new ExtendedModelMap();

        bookingController.list("   ", model);

        assertEquals(allBookings, model.getAttribute("bookings"));
        assertEquals("", model.getAttribute(BookingController.MODEL_SEARCH_BOOKING_NAME));
        assertFalse(model.containsAttribute(BookingController.MODEL_SEARCH_MESSAGE));
        verify(bookingRepository, never())
                .findByBookingNameContainingIgnoreCaseOrderByBookingDateAscStartTimeAscIdAsc(anyString());
    }

    /**
     * The search text is trimmed and cut to the longest booking name, and the
     * search message uses "booking" for one result.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void getSearchTextAndBuildSearchMessage() {
        assertNull(BookingController.getSearchText(null));
        assertNull(BookingController.getSearchText(" "));
        assertEquals("Doe", BookingController.getSearchText(" Doe "));
        assertEquals(BookingController.MAX_SEARCH_LENGTH,
                BookingController.getSearchText("x".repeat(150)).length());
        assertEquals("1 booking found for 'Jane'", BookingController.buildSearchMessage("Jane", 1));
    }

    /**
     * Build a valid Gym booking for a date and times (the annotation rules
     * pass, so only the business rules are tested).
     *
     * @param id          ID of the booking (null for a new booking)
     * @param bookingDate Booking date
     * @param startTime   Start time
     * @param endTime     End time
     * @return Booking
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    private Booking buildGymBooking(Integer id, String bookingDate, String startTime, String endTime) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setBookingName("Rovers Hockey");
        booking.setRoomType("Gym");
        booking.setBookingDate(bookingDate);
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setGroupNum(20);
        booking.setPhone("902-555-4321");
        booking.setEmail("coach@rovers.example");
        return booking;
    }

    /**
     * Submitting the add form for a room that is already booked at an
     * overlapping time shows the form again with the error on the start time
     * and nothing is saved.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void submit_overlappingBooking_showsFormWithErrorAndDoesNotSave() {
        String nextWeek = LocalDate.now().plusDays(7).toString();
        when(bookingRepository.findByRoomTypeAndBookingDate("Gym", nextWeek))
                .thenReturn(List.of(buildGymBooking(2, nextWeek, "18:00", "20:00")));
        Booking booking = buildGymBooking(null, nextWeek, "19:00", "21:00");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");

        String view = bookingController.submit(booking, bindingResult, new ExtendedModelMap(),
                new RedirectAttributesModelMap());

        assertEquals(VIEW_ADD, view);
        assertEquals("Gym is already booked from 18:00 to 20:00 on " + nextWeek + " (booking #2)",
                bindingResult.getFieldError("startTime").getDefaultMessage());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * Submitting the edit form for a sample booking without changing its times
     * saves it (the booking is not a double booking of itself).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void submit_editWithoutChangingTimes_saves() {
        when(bookingRepository.existsById(2)).thenReturn(true);
        when(bookingRepository.findByRoomTypeAndBookingDate("Gym", "2026-10-05"))
                .thenReturn(List.of(buildGymBooking(2, "2026-10-05", "18:00", "20:00")));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Booking booking = buildGymBooking(2, "2026-10-05", "18:00", "20:00");
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, "booking");

        String view = bookingController.submit(booking, bindingResult, new ExtendedModelMap(),
                new RedirectAttributesModelMap());

        assertEquals("redirect:/booking/details/2", view);
        assertFalse(bindingResult.hasErrors());
        assertTrue(booking.getTotalPrice() > 0);
        verify(bookingRepository).save(booking);
    }
}
