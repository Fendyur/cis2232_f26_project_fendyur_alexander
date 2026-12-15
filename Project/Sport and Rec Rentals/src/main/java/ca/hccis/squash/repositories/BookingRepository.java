package ca.hccis.squash.repositories;

import ca.hccis.squash.jpa.entity.Booking;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the booking table. The basic crud methods
 * (findAll, findById, save, deleteById, existsById) come from CrudRepository.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 19/11/2026
 * @modifiedby Claude (AI) 2026-12-15 Added the booking name search and the same room/date
 * lookup used by the no double booking rule (sprint 5).
 */
@Repository
public interface BookingRepository extends CrudRepository<Booking, Integer> {

    /**
     * Use Spring Data JPA query derivation to get all of the bookings sorted by
     * booking date, then start time, then id (dates and times are stored as
     * zero padded text so text order is the same as date/time order).
     *
     * @return All bookings in date and time order
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    List<Booking> findAllByOrderByBookingDateAscStartTimeAscIdAsc();

    //Claude (AI) 2026-12-15 Sprint 5 search by a field other than id (booking name)
    /**
     * Use Spring Data JPA query derivation to find the bookings whose booking
     * name contains the text entered (not case sensitive, e.g. "smith" finds
     * "Sam Smith"), sorted the same way as the full list. Used by the search
     * on the booking list page.
     *
     * @param bookingName Text to look for in the booking name
     * @return Matching bookings in date and time order (empty list if none match)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    List<Booking> findByBookingNameContainingIgnoreCaseOrderByBookingDateAscStartTimeAscIdAsc(String bookingName);

    //Claude (AI) 2026-12-15 Sprint 5 lookup for the no double booking business rule
    /**
     * Use Spring Data JPA query derivation to find the bookings for a room on
     * a date. BookingValidationBO compares their times with a new or edited
     * booking to stop the same room being booked twice at the same time.
     *
     * @param roomType    Room type (Party Room, Gym or Small Rec Room)
     * @param bookingDate Booking date (yyyy-mm-dd)
     * @return Bookings for the room on the date (empty list if there are none)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    List<Booking> findByRoomTypeAndBookingDate(String roomType, String bookingDate);
}
