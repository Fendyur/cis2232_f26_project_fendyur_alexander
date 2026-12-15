package ca.hccis.squash.bo;

import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import jakarta.validation.Validator;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Business validation for a booking. These are the rules that the Bean
 * Validation annotations on the Booking entity can not express:
 * <ul>
 *     <li>the booking date must be a real calendar date (e.g. not 2027-02-30)</li>
 *     <li>a new booking (add) must be for today or later; an edited booking can
 *     have any real date because past bookings can be corrected</li>
 *     <li>the end time must be after the start time</li>
 *     <li>(sprint 5) operating hours: the booking must start at or after 08:00
 *     and end at or before 22:00</li>
 *     <li>(sprint 5) no double booking: the same room can not be booked for
 *     overlapping times on the same date (back to back bookings such as
 *     10:00-12:00 and 12:00-14:00 are allowed, and an edited booking is not
 *     compared with itself)</li>
 * </ul>
 * Errors are added to the Spring Errors/BindingResult so they are shown next to
 * the field on the form like the annotation errors.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 19/11/2026
 * @modifiedby Claude (AI) 2026-12-09 Added validateAll and getFieldErrorMap so the
 * REST service and the GraphQL controller (sprint 4) use the same annotation and
 * business rules as the MVC form.
 * @modifiedby Claude (AI) 2026-12-15 Added the operating hours and no double booking
 * rules (sprint 5). validateBooking and validateAll now take the booking repository so
 * the MVC form, the REST service and GraphQL all check for double bookings.
 */
public class BookingValidationBO {

    //Claude (AI) 2026-12-09 Object name used for the binding result of the web services
    public static final String OBJECT_NAME_BOOKING = "booking";

    //Claude (AI) 2026-12-09 Separator used when one field has more than one error
    public static final String FIELD_ERROR_SEPARATOR = "; ";

    public static final String FIELD_BOOKING_DATE = "bookingDate";
    public static final String FIELD_END_TIME = "endTime";
    //Claude (AI) 2026-12-15 Fields used by the sprint 5 rules
    public static final String FIELD_START_TIME = "startTime";
    public static final String FIELD_ROOM_TYPE = "roomType";

    public static final String ERROR_CODE_BOOKING_DATE = "invalid.booking.bookingDate";
    public static final String ERROR_CODE_END_TIME = "invalid.booking.endTime";
    //Claude (AI) 2026-12-15 Error codes for the sprint 5 rules
    public static final String ERROR_CODE_OPERATING_HOURS = "invalid.booking.operatingHours";
    public static final String ERROR_CODE_DOUBLE_BOOKING = "invalid.booking.doubleBooking";

    //Claude (AI) 2026-12-15 Operating hours of the facility (sprint 5): bookings must be inside these times
    public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    public static final LocalTime CLOSING_TIME = LocalTime.of(22, 0);

    public static final String MESSAGE_DATE_NOT_REAL = "Booking date must be a real date (yyyy-mm-dd)";
    public static final String MESSAGE_DATE_IN_PAST = "Booking date can not be in the past for a new booking";
    public static final String MESSAGE_TIME_NOT_REAL = "Start and end times must be valid times (hh:mm)";
    public static final String MESSAGE_END_NOT_AFTER_START = "End time must be after the start time";
    //Claude (AI) 2026-12-15 Message for the operating hours rule (sprint 5), e.g. "Bookings must be between 08:00 and 22:00"
    public static final String MESSAGE_OUTSIDE_OPERATING_HOURS = "Bookings must be between " + OPENING_TIME
            + " and " + CLOSING_TIME;
    //Claude (AI) 2026-12-15 Message for the no double booking rule (sprint 5), filled in by String.format:
    //room, existing start time, existing end time, date, existing booking id
    public static final String MESSAGE_DOUBLE_BOOKING_FORMAT = "%s is already booked from %s to %s on %s (booking #%d)";

    //uuuu (not yyyy) so the STRICT resolver rejects dates like 2027-02-30
    private static final DateTimeFormatter BOOKING_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter BOOKING_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    /**
     * Validate the booking date: it must be a real calendar date and, for a new
     * booking, today or later.
     *
     * @param bookingDate Booking date entered (yyyy-mm-dd)
     * @param newBooking  true when adding a booking, false when editing one
     * @param today       Today's date (passed in so the rule can be tested)
     * @return Error message, or null if the date is valid
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    public static String validateBookingDate(String bookingDate, boolean newBooking, LocalDate today) {
        LocalDate localBookingDate;
        try {
            localBookingDate = LocalDate.parse(bookingDate, BOOKING_DATE_FORMATTER);
        } catch (DateTimeParseException | NullPointerException e) {
            return MESSAGE_DATE_NOT_REAL;
        }

        //Only new bookings have to be in the future; past bookings can be edited
        if (newBooking && localBookingDate.isBefore(today)) {
            return MESSAGE_DATE_IN_PAST;
        }
        return null;
    }

    /**
     * Validate that the end time is after the start time.
     *
     * @param startTime Start time entered (hh:mm, 24 hour)
     * @param endTime   End time entered (hh:mm, 24 hour)
     * @return Error message, or null if the end time is after the start time
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    public static String validateEndTime(String startTime, String endTime) {
        LocalTime localStartTime;
        LocalTime localEndTime;
        try {
            localStartTime = LocalTime.parse(startTime, BOOKING_TIME_FORMATTER);
            localEndTime = LocalTime.parse(endTime, BOOKING_TIME_FORMATTER);
        } catch (DateTimeParseException | NullPointerException e) {
            return MESSAGE_TIME_NOT_REAL;
        }

        if (!localEndTime.isAfter(localStartTime)) {
            return MESSAGE_END_NOT_AFTER_START;
        }
        return null;
    }

    /**
     * Parse a booking time (hh:mm, 24 hour).
     *
     * @param time Time entered
     * @return The time, or null if it is missing or not a valid time
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    private static LocalTime parseTime(String time) {
        try {
            return LocalTime.parse(time, BOOKING_TIME_FORMATTER);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /**
     * Sprint 5 rule: check that a start or end time is inside the operating
     * hours of the facility (08:00 to 22:00, both included). A booking can
     * start at 08:00 and end at 22:00 but can not start before 08:00 or end
     * after 22:00.
     *
     * @param time Start or end time entered (hh:mm, 24 hour)
     * @return Error message, or null if the time is inside the operating hours
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    public static String validateOperatingHours(String time) {
        LocalTime localTime = parseTime(time);
        if (localTime == null) {
            return MESSAGE_TIME_NOT_REAL;
        }

        //Inclusive: 08:00 and 22:00 are allowed
        if (localTime.isBefore(OPENING_TIME) || localTime.isAfter(CLOSING_TIME)) {
            return MESSAGE_OUTSIDE_OPERATING_HOURS;
        }
        return null;
    }

    /**
     * Sprint 5 rule: find an existing booking that the booking would overlap
     * with (same room, same date, times overlapping). Two bookings overlap when
     * newStart &lt; existingEnd and newEnd &gt; existingStart, so back to back
     * bookings (one ends at 12:00 and the next starts at 12:00) do not overlap.
     * The booking itself (same id, when it is being edited) is ignored. No
     * database is used so the rule can be unit tested; the caller passes the
     * bookings for the room and date.
     *
     * @param booking          Booking being added or edited (times must be valid)
     * @param existingBookings Bookings already saved (normally the same room and date)
     * @return The first booking it overlaps with, or null if there is no overlap
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    public static Booking findOverlappingBooking(Booking booking, List<Booking> existingBookings) {
        LocalTime newStart = parseTime(booking.getStartTime());
        LocalTime newEnd = parseTime(booking.getEndTime());
        if (newStart == null || newEnd == null || existingBookings == null) {
            return null;
        }

        for (Booking existingBooking : existingBookings) {
            //An edited booking is not a double booking of itself
            if (booking.getId() != null && booking.getId().equals(existingBooking.getId())) {
                continue;
            }
            //Only the same room on the same date can be double booked
            if (!Objects.equals(booking.getRoomType(), existingBooking.getRoomType())
                    || !Objects.equals(booking.getBookingDate(), existingBooking.getBookingDate())) {
                continue;
            }
            LocalTime existingStart = parseTime(existingBooking.getStartTime());
            LocalTime existingEnd = parseTime(existingBooking.getEndTime());
            if (existingStart == null || existingEnd == null) {
                continue;
            }

            //Overlap: new start before existing end AND new end after existing start
            if (newStart.isBefore(existingEnd) && newEnd.isAfter(existingStart)) {
                return existingBooking;
            }
        }
        return null;
    }

    /**
     * Sprint 5 rule: check that the booking does not overlap a booking that is
     * already saved for the same room on the same date.
     *
     * @param booking          Booking being added or edited
     * @param existingBookings Bookings already saved (normally the same room and date)
     * @return Error message naming the booking it overlaps, e.g. "Gym is already
     * booked from 18:00 to 20:00 on 2026-10-05 (booking #2)", or null if there is no overlap
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    public static String validateNoDoubleBooking(Booking booking, List<Booking> existingBookings) {
        Booking overlappingBooking = findOverlappingBooking(booking, existingBookings);
        if (overlappingBooking == null) {
            return null;
        }
        return String.format(MESSAGE_DOUBLE_BOOKING_FORMAT, overlappingBooking.getRoomType(),
                overlappingBooking.getStartTime(), overlappingBooking.getEndTime(),
                overlappingBooking.getBookingDate(), overlappingBooking.getId());
    }

    /**
     * Run the business validation for a booking and add any errors to the
     * binding result. A rule is only checked when the fields it uses passed
     * the annotation validation (and the earlier rules), so the user does not
     * see two messages for the same problem. The repository is only used for
     * the no double booking rule, when the room, date and times are valid.
     *
     * @param booking           Booking entered on the form
     * @param newBooking        true when adding a booking, false when editing one
     * @param today             Today's date
     * @param bookingRepository Repository used to find the bookings for the same room and date
     * @param errors            Binding result to add the errors to
     * @return Number of business validation errors added
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     * @modifiedby Claude (AI) 2026-12-15 Added the operating hours and no double booking rules
     * (sprint 5) and the booking repository parameter for the double booking lookup.
     */
    public static int validateBooking(Booking booking, boolean newBooking, LocalDate today,
                                      BookingRepository bookingRepository, Errors errors) {
        int errorCount = 0;

        //Booking date rules
        if (!errors.hasFieldErrors(FIELD_BOOKING_DATE)) {
            String dateError = validateBookingDate(booking.getBookingDate(), newBooking, today);
            if (dateError != null) {
                errors.rejectValue(FIELD_BOOKING_DATE, ERROR_CODE_BOOKING_DATE, dateError);
                errorCount++;
            }
        }

        //End time after start time (shown on the end time field)
        if (!errors.hasFieldErrors(FIELD_START_TIME) && !errors.hasFieldErrors(FIELD_END_TIME)) {
            String timeError = validateEndTime(booking.getStartTime(), booking.getEndTime());
            if (timeError != null) {
                errors.rejectValue(FIELD_END_TIME, ERROR_CODE_END_TIME, timeError);
                errorCount++;
            }
        }

        //Claude (AI) 2026-12-15 Sprint 5 operating hours (08:00 to 22:00) on the start and end time fields
        if (!errors.hasFieldErrors(FIELD_START_TIME)) {
            String startHoursError = validateOperatingHours(booking.getStartTime());
            if (startHoursError != null) {
                errors.rejectValue(FIELD_START_TIME, ERROR_CODE_OPERATING_HOURS, startHoursError);
                errorCount++;
            }
        }
        if (!errors.hasFieldErrors(FIELD_END_TIME)) {
            String endHoursError = validateOperatingHours(booking.getEndTime());
            if (endHoursError != null) {
                errors.rejectValue(FIELD_END_TIME, ERROR_CODE_OPERATING_HOURS, endHoursError);
                errorCount++;
            }
        }

        //Claude (AI) 2026-12-15 Sprint 5 no double booking (shown on the start time field). Only
        //checked when the room, date and times are valid so the database is not searched for nothing.
        if (!errors.hasFieldErrors(FIELD_ROOM_TYPE) && !errors.hasFieldErrors(FIELD_BOOKING_DATE)
                && !errors.hasFieldErrors(FIELD_START_TIME) && !errors.hasFieldErrors(FIELD_END_TIME)) {
            List<Booking> sameRoomAndDateBookings = bookingRepository.findByRoomTypeAndBookingDate(
                    booking.getRoomType(), booking.getBookingDate());
            String doubleBookingError = validateNoDoubleBooking(booking, sameRoomAndDateBookings);
            if (doubleBookingError != null) {
                errors.rejectValue(FIELD_START_TIME, ERROR_CODE_DOUBLE_BOOKING, doubleBookingError);
                errorCount++;
            }
        }
        return errorCount;
    }

    /**
     * Run all of the validation for a booking that was not entered on the MVC
     * form (REST service and GraphQL): the Jakarta Bean Validation annotations on
     * the entity and then the business rules in validateBooking. This gives the
     * web services exactly the same rules as the add/edit form.
     *
     * @param booking    Booking to validate
     * @param newBooking true when adding a booking (date must be today or later), false when updating
     * @param today      Today's date (passed in so the rules can be tested)
     * @param validator  Jakarta Bean Validation validator
     * @param bookingRepository Repository used to find the bookings for the same room and date
     * @return Binding result with any errors (hasErrors() is false when the booking is valid)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     * @modifiedby Claude (AI) 2026-12-15 Added the booking repository parameter so the web
     * services also check the sprint 5 no double booking rule.
     */
    public static BindingResult validateAll(Booking booking, boolean newBooking, LocalDate today,
                                            Validator validator, BookingRepository bookingRepository) {
        BindingResult bindingResult = new BeanPropertyBindingResult(booking, OBJECT_NAME_BOOKING);

        //Annotation rules first (required, formats, sizes) then the business rules
        new SpringValidatorAdapter(validator).validate(booking, bindingResult);
        //Claude (AI) 2026-12-15 Pass the repository for the no double booking rule (sprint 5)
        validateBooking(booking, newBooking, today, bookingRepository, bindingResult);
        return bindingResult;
    }

    /**
     * Convert the field errors in a binding result to a map of field name to
     * message for a JSON/GraphQL error response. If a field has more than one
     * error the messages are joined with "; ".
     *
     * @param errors Errors to convert
     * @return Map of field name to error message(s), in the order the errors were added
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    public static Map<String, String> getFieldErrorMap(Errors errors) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : errors.getFieldErrors()) {
            //Join the messages when a field has more than one error
            fieldErrors.merge(fieldError.getField(), String.valueOf(fieldError.getDefaultMessage()),
                    (oldMessage, newMessage) -> oldMessage + FIELD_ERROR_SEPARATOR + newMessage);
        }
        return fieldErrors;
    }
}
