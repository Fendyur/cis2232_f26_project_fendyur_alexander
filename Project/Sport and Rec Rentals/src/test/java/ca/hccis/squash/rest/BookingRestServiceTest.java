package ca.hccis.squash.rest;

import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for the booking REST service. MockMvc is set up stand alone with
 * the service and its exception handler so the requests go through Spring MVC
 * (JSON conversion, status codes, error bodies) without starting the
 * application, the security filters or a database. The repository is a
 * Mockito mock and the real Bean Validation validator is used.
 * <p>
 * Sprint 5 required unit tests (two for the REST API) are in this class:
 * create_valid_returns201WithLocationAndCalculatedTotal (3 of 4) and
 * create_invalid_returns400WithFieldErrorsAndDoesNotSave (4 of 4). The two
 * calculation tests (1 and 2 of 4) are in BookingBOTest. The other tests are
 * extra.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 * @modifiedby Claude (AI) 2026-12-15 Added tests for the sprint 5 operating hours and no double
 * booking rules (the mocked repository returns the bookings for the room and date) and
 * labelled the sprint 5 required REST API tests (3 and 4 of 4).
 */
class BookingRestServiceTest {

    private static final String BASE_PATH = BookingRestService.BASE_PATH;

    private ValidatorFactory validatorFactory;
    private BookingRepository bookingRepository;
    private MockMvc mockMvc;

    /**
     * Create the mocked repository, the service and MockMvc before each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @BeforeEach
    void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        bookingRepository = mock(BookingRepository.class);
        BookingRestService bookingRestService = new BookingRestService(bookingRepository,
                validatorFactory.getValidator());
        mockMvc = MockMvcBuilders.standaloneSetup(bookingRestService)
                .setControllerAdvice(new BookingRestExceptionHandler())
                .build();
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
     * Build a saved booking for the mocked repository to return.
     *
     * @param id ID of the booking
     * @return Booking with the id
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    private Booking buildSavedBooking(int id) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setBookingName("Jane Doe");
        booking.setRoomType("Party Room");
        booking.setBookingDate("2026-10-03");
        booking.setStartTime("13:00");
        booking.setEndTime("16:00");
        booking.setGroupNum(12);
        booking.setBirthday(true);
        booking.setPhone("902-555-1234");
        booking.setEmail("jane@example.com");
        booking.setTotalPrice(258.75);
        return booking;
    }

    /**
     * Build the JSON for a valid booking a week from today. A client-sent id
     * and wrong prices are included to check that they are ignored.
     *
     * @return JSON request body
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    private String buildValidBookingJson() {
        String nextWeek = LocalDate.now().plusDays(7).toString();
        return "{\"id\":999,\"bookingName\":\"Jane Doe\",\"roomType\":\"Party Room\",\"bookingDate\":\""
                + nextWeek + "\",\"startTime\":\"13:00\",\"endTime\":\"16:00\",\"groupNum\":12,"
                + "\"equipmentNeeded\":false,\"birthday\":true,\"phone\":\"902-555-1234\","
                + "\"email\":\"jane@example.com\",\"totalPrice\":1.00}";
    }

    /**
     * Get all returns 200 with the list of bookings as JSON.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void getAll_withBookings_returns200AndList() throws Exception {
        when(bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc())
                .thenReturn(List.of(buildSavedBooking(1), buildSavedBooking(2)));

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].bookingName").value("Jane Doe"))
                .andExpect(jsonPath("$[0].birthday").value(true));
    }

    /**
     * Get all returns 204 No Content when there are no bookings.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void getAll_noBookings_returns204() throws Exception {
        when(bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc()).thenReturn(List.of());

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isNoContent());
    }

    /**
     * Get one returns 200 with the booking when it exists.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void getById_existing_returns200() throws Exception {
        when(bookingRepository.findById(5)).thenReturn(Optional.of(buildSavedBooking(5)));

        mockMvc.perform(get(BASE_PATH + "/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.totalPrice").value(258.75));
    }

    /**
     * Get one returns 404 with a JSON error when the booking does not exist.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void getById_missing_returns404() throws Exception {
        when(bookingRepository.findById(999)).thenReturn(Optional.empty());

        mockMvc.perform(get(BASE_PATH + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Booking 999 not found"));
    }

    /**
     * Get one with an id that is not a number returns 400.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void getById_notANumber_returns400() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    /**
     * Sprint 5 required unit test 3 of 4 (REST API): POSTing a valid booking
     * returns 201 Created with a Location header, ignores the client id and
     * prices, checks the room is free (no double booking) and saves the
     * calculated prices (Party Room 150 + birthday 75 = 225, tax 33.75, total
     * 258.75).
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     * @modifiedby Claude (AI) 2026-12-15 Labelled as sprint 5 required unit test 3 of 4 and checks
     * that the double booking lookup was done.
     */
    //Claude (AI) 2026-12-15 Sprint 5 required test 3/4
    @Test
    @DisplayName("Sprint 5 required test 3/4 (REST API): valid POST returns 201 with the calculated total 258.75")
    void create_valid_returns201WithLocationAndCalculatedTotal() throws Exception {
        //Remember the id and total the service passed to save (before the "database" sets the id)
        Integer[] idPassedToSave = new Integer[1];
        Double[] totalPassedToSave = new Double[1];
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking savedBooking = invocation.getArgument(0);
            idPassedToSave[0] = savedBooking.getId();
            totalPassedToSave[0] = savedBooking.getTotalPrice();
            savedBooking.setId(42);
            return savedBooking;
        });

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(buildValidBookingJson()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(BASE_PATH + "/42")))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.basePrice").value(150.0))
                .andExpect(jsonPath("$.birthdayCost").value(75.0))
                .andExpect(jsonPath("$.tax").value(33.75))
                .andExpect(jsonPath("$.totalPrice").value(258.75));

        //The client id was ignored and the prices were calculated before saving
        verify(bookingRepository).save(any(Booking.class));
        assertNull(idPassedToSave[0]);
        assertEquals(258.75, totalPassedToSave[0]);

        //Claude (AI) 2026-12-15 The sprint 5 no double booking rule looked up the room and date
        verify(bookingRepository).findByRoomTypeAndBookingDate("Party Room", LocalDate.now().plusDays(7).toString());
    }

    /**
     * Sprint 5 required unit test 4 of 4 (REST API): POSTing an invalid booking
     * returns 400 Bad Request with the field errors from the annotations and
     * the business rules, and nothing is saved.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     * @modifiedby Claude (AI) 2026-12-15 Labelled as sprint 5 required unit test 4 of 4.
     */
    //Claude (AI) 2026-12-15 Sprint 5 required test 4/4
    @Test
    @DisplayName("Sprint 5 required test 4/4 (REST API): invalid POST returns 400 with field errors and is not saved")
    void create_invalid_returns400WithFieldErrorsAndDoesNotSave() throws Exception {
        String yesterday = LocalDate.now().minusDays(1).toString();
        String invalidJson = "{\"bookingName\":\"\",\"roomType\":\"Ballroom\",\"bookingDate\":\"" + yesterday
                + "\",\"startTime\":\"16:00\",\"endTime\":\"13:00\",\"groupNum\":0,"
                + "\"phone\":\"123\",\"email\":\"not-an-email\"}";

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.bookingName").value("Booking name is required"))
                .andExpect(jsonPath("$.fieldErrors.roomType").exists())
                .andExpect(jsonPath("$.fieldErrors.groupNum").value("Group size must be at least 1"))
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.bookingDate")
                        .value("Booking date can not be in the past for a new booking"))
                .andExpect(jsonPath("$.fieldErrors.endTime").value("End time must be after the start time"));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * Malformed JSON returns 400 and nothing is saved.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void create_malformedJson_returns400() throws Exception {
        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content("{\"bookingName\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(BookingRestExceptionHandler.ERROR_MALFORMED_JSON));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * A value of the wrong type (group size "abc") returns 400 naming the field.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void create_wrongValueType_returns400WithField() throws Exception {
        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content("{\"groupNum\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.groupNum", containsString("groupNum")));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * Updating a booking that does not exist returns 404 and nothing is saved.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void update_missing_returns404() throws Exception {
        when(bookingRepository.existsById(999)).thenReturn(false);

        mockMvc.perform(put(BASE_PATH + "/999").contentType(MediaType.APPLICATION_JSON)
                        .content(buildValidBookingJson()))
                .andExpect(status().isNotFound());

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * Updating a booking with a past date is allowed (edit rules), uses the id
     * in the path and recalculates the prices (Gym 200, tax 30, total 230).
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void update_existingWithPastDate_returns200AndRecalculates() throws Exception {
        when(bookingRepository.existsById(7)).thenReturn(true);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        String pastGymJson = "{\"id\":1,\"bookingName\":\"Team Practice\",\"roomType\":\"Gym\","
                + "\"bookingDate\":\"2026-01-15\",\"startTime\":\"09:00\",\"endTime\":\"11:00\",\"groupNum\":20,"
                + "\"equipmentNeeded\":true,\"birthday\":false,\"phone\":\"9025551234\","
                + "\"email\":\"coach@example.com\",\"totalPrice\":0}";

        mockMvc.perform(put(BASE_PATH + "/7").contentType(MediaType.APPLICATION_JSON).content(pastGymJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.tax").value(30.0))
                .andExpect(jsonPath("$.totalPrice").value(230.0));
    }

    /**
     * Deleting a booking that exists returns 204 and deletes it.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void delete_existing_returns204() throws Exception {
        when(bookingRepository.existsById(3)).thenReturn(true);

        mockMvc.perform(delete(BASE_PATH + "/3"))
                .andExpect(status().isNoContent());

        verify(bookingRepository).deleteById(3);
    }

    /**
     * Deleting a booking that does not exist returns 404 and nothing is deleted.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Test
    void delete_missing_returns404() throws Exception {
        when(bookingRepository.existsById(999)).thenReturn(false);

        mockMvc.perform(delete(BASE_PATH + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verify(bookingRepository, never()).deleteById(anyInt());
    }

    //------------------------------------------------------------------------
    //Claude (AI) 2026-12-15 Sprint 5 business rules through the REST service
    //------------------------------------------------------------------------

    /**
     * Adding a booking that overlaps a booking of the same room on the same
     * date returns 400 with the double booking message on startTime and
     * nothing is saved.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void create_overlappingSameRoom_returns400WithDoubleBookingError() throws Exception {
        String nextWeek = LocalDate.now().plusDays(7).toString();
        Booking existing = buildSavedBooking(2);
        existing.setBookingDate(nextWeek);
        existing.setStartTime("12:00");
        existing.setEndTime("14:00");
        when(bookingRepository.findByRoomTypeAndBookingDate("Party Room", nextWeek)).thenReturn(List.of(existing));

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(buildValidBookingJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startTime")
                        .value("Party Room is already booked from 12:00 to 14:00 on " + nextWeek + " (booking #2)"));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * Adding a booking outside the operating hours (07:00 to 09:00) returns 400
     * with the message on startTime and nothing is saved.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void create_outsideOperatingHours_returns400() throws Exception {
        String earlyJson = buildValidBookingJson().replace("\"startTime\":\"13:00\"", "\"startTime\":\"07:00\"")
                .replace("\"endTime\":\"16:00\"", "\"endTime\":\"09:00\"");

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(earlyJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startTime").value("Bookings must be between 08:00 and 22:00"));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    /**
     * Updating a booking without changing its times is not blocked by the
     * saved copy of the same booking (the double booking rule skips the same id).
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    @Test
    void update_sameTimesAsSavedBooking_returns200() throws Exception {
        Booking saved = buildSavedBooking(7);
        when(bookingRepository.existsById(7)).thenReturn(true);
        when(bookingRepository.findByRoomTypeAndBookingDate("Party Room", "2026-10-03")).thenReturn(List.of(saved));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        String sameTimesJson = "{\"bookingName\":\"Jane Doe\",\"roomType\":\"Party Room\","
                + "\"bookingDate\":\"2026-10-03\",\"startTime\":\"13:00\",\"endTime\":\"16:00\",\"groupNum\":14,"
                + "\"equipmentNeeded\":false,\"birthday\":true,\"phone\":\"902-555-1234\","
                + "\"email\":\"jane@example.com\"}";

        mockMvc.perform(put(BASE_PATH + "/7").contentType(MediaType.APPLICATION_JSON).content(sameTimesJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.groupNum").value(14));

        verify(bookingRepository).save(any(Booking.class));
    }
}
