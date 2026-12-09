package ca.hccis.squash.exception;

/**
 * Thrown by the booking web services when there is no booking with the
 * requested id. The REST exception handler turns it into a 404 Not Found.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
public class BookingNotFoundException extends RuntimeException {

    private final Integer bookingId;

    /**
     * Create the exception for a booking id that was not found.
     *
     * @param bookingId ID of the booking that was not found
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    public BookingNotFoundException(Integer bookingId) {
        super("Booking " + bookingId + " not found");
        this.bookingId = bookingId;
    }

    public Integer getBookingId() {
        return bookingId;
    }
}
