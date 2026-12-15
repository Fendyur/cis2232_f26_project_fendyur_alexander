package ca.hccis.squash.bo;

import ca.hccis.squash.jpa.entity.Booking;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for the booking price calculation. Expected values are the same
 * as the sample bookings in db/mysql/createDatabase.sql. No database is needed.
 * <p>
 * Sprint 5 required unit tests (two for the calculation) are in this class:
 * calculatePricesMatchesSampleRowJaneDoe (1 of 4) and
 * calculatePricesRoomOnlyMatchesSampleRowBookClub (2 of 4). The two REST API
 * tests (3 and 4 of 4) are in BookingRestServiceTest. The other tests are
 * extra.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 19/11/2026
 * @modifiedby Claude (AI) 2026-12-15 Labelled the sprint 5 required calculation tests (1 and 2
 * of 4) and added the room only test.
 * @modifiedby Claude (AI) 2026-12-16 Added the tests for countBookingsByRoomType (home page
 * bookings by room type chart and table).
 */
class BookingBOTest {

    private static final double DELTA = 0.0001;

    /**
     * Build a booking with the values that affect the price.
     *
     * @param roomType        Room type
     * @param birthday        Birthday add-on
     * @param equipmentNeeded Equipment add-on
     * @return Booking to calculate
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    private Booking buildBooking(String roomType, boolean birthday, boolean equipmentNeeded) {
        Booking booking = new Booking();
        booking.setRoomType(roomType);
        booking.setBirthday(birthday);
        booking.setEquipmentNeeded(equipmentNeeded);
        return booking;
    }

    /**
     * Every room x birthday x equipment combination (12 variations) gives the
     * expected base price, birthday cost, tax and total.
     *
     * @param roomType        Room type
     * @param birthday        Birthday add-on
     * @param equipmentNeeded Equipment add-on
     * @param basePrice       Expected base price
     * @param birthdayCost    Expected birthday cost
     * @param tax             Expected tax
     * @param totalPrice      Expected total price
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @ParameterizedTest(name = "{0} birthday={1} equipment={2} -> total {6}")
    @CsvSource({
            "Party Room,     false, false, 150.00,  0.00, 22.50, 172.50",
            "Party Room,     false, true,  150.00,  0.00, 22.50, 172.50",
            "Party Room,     true,  false, 150.00, 75.00, 33.75, 258.75",
            "Party Room,     true,  true,  150.00, 75.00, 33.75, 258.75",
            "Gym,            false, false, 200.00,  0.00, 30.00, 230.00",
            "Gym,            false, true,  200.00,  0.00, 30.00, 230.00",
            "Gym,            true,  false, 200.00, 75.00, 41.25, 316.25",
            "Gym,            true,  true,  200.00, 75.00, 41.25, 316.25",
            "Small Rec Room, false, false,  60.00,  0.00,  9.00,  69.00",
            "Small Rec Room, false, true,   60.00,  0.00,  9.00,  69.00",
            "Small Rec Room, true,  false,  60.00, 75.00, 20.25, 155.25",
            "Small Rec Room, true,  true,   60.00, 75.00, 20.25, 155.25"
    })
    void calculatePricesForEachVariation(String roomType, boolean birthday, boolean equipmentNeeded,
                                         double basePrice, double birthdayCost, double tax, double totalPrice) {
        Booking booking = BookingBO.calculatePrices(buildBooking(roomType, birthday, equipmentNeeded));
        assertEquals(basePrice, booking.getBasePrice(), DELTA);
        assertEquals(birthdayCost, booking.getBirthdayCost(), DELTA);
        assertEquals(tax, booking.getTax(), DELTA);
        assertEquals(totalPrice, booking.getTotalPrice(), DELTA);
    }

    /**
     * Sprint 5 required unit test 1 of 4 (calculation): a Party Room with the
     * birthday add-on is priced 150.00 room + 75.00 birthday + 33.75 tax (15%
     * of 225.00) = 258.75 total. Same as sample row 1 (Jane Doe, Party Room,
     * birthday, no equipment).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     * @modifiedby Claude (AI) 2026-12-15 Labelled as sprint 5 required unit test 1 of 4.
     */
    //Claude (AI) 2026-12-15 Sprint 5 required test 1/4
    @Test
    @DisplayName("Sprint 5 required test 1/4 (calculation): Party Room + birthday = 150 + 75 + 33.75 tax = 258.75")
    void calculatePricesMatchesSampleRowJaneDoe() {
        Booking booking = BookingBO.calculatePrices(buildBooking("Party Room", true, false));
        assertEquals(150.00, booking.getBasePrice(), DELTA);
        assertEquals(75.00, booking.getBirthdayCost(), DELTA);
        assertEquals(33.75, booking.getTax(), DELTA);
        assertEquals(258.75, booking.getTotalPrice(), DELTA);
    }

    /**
     * Sprint 5 required unit test 2 of 4 (calculation): a room only booking
     * (no birthday, no equipment) is the room price plus 15% tax: Small Rec
     * Room 60.00 + 0.00 birthday + 9.00 tax = 69.00 total. Same as sample row 3
     * (Book Club).
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 15/12/2026
     */
    //Claude (AI) 2026-12-15 Sprint 5 required test 2/4
    @Test
    @DisplayName("Sprint 5 required test 2/4 (calculation): Small Rec Room only = 60 + 9 tax = 69.00")
    void calculatePricesRoomOnlyMatchesSampleRowBookClub() {
        Booking booking = BookingBO.calculatePrices(buildBooking("Small Rec Room", false, false));
        assertEquals(60.00, booking.getBasePrice(), DELTA);
        assertEquals(0.00, booking.getBirthdayCost(), DELTA);
        assertEquals(9.00, booking.getTax(), DELTA);
        assertEquals(69.00, booking.getTotalPrice(), DELTA);
    }

    /**
     * Sample row 4 (Sam Lee, Gym, birthday and equipment):
     * 200.00 / 75.00 / 41.25 / 316.25.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void calculatePricesMatchesSampleRowSamLee() {
        Booking booking = BookingBO.calculatePrices(buildBooking("Gym", true, true));
        assertEquals(200.00, booking.getBasePrice(), DELTA);
        assertEquals(75.00, booking.getBirthdayCost(), DELTA);
        assertEquals(41.25, booking.getTax(), DELTA);
        assertEquals(316.25, booking.getTotalPrice(), DELTA);
    }

    /**
     * Recalculating after the room is changed (edit) replaces the old prices.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void calculatePricesRecalculatesAfterRoomChange() {
        Booking booking = BookingBO.calculatePrices(buildBooking("Gym", false, true));
        assertEquals(230.00, booking.getTotalPrice(), DELTA);
        booking.setRoomType("Small Rec Room");
        Booking recalculated = BookingBO.calculatePrices(booking);
        assertSame(booking, recalculated);
        assertEquals(60.00, booking.getBasePrice(), DELTA);
        assertEquals(9.00, booking.getTax(), DELTA);
        assertEquals(69.00, booking.getTotalPrice(), DELTA);
    }

    /**
     * An unknown or missing room type can not be priced.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void getBasePriceRejectsUnknownRoom() {
        assertThrows(IllegalArgumentException.class, () -> BookingBO.getBasePrice("Pool"));
        assertThrows(IllegalArgumentException.class, () -> BookingBO.getBasePrice(null));
    }

    /**
     * Amounts are rounded half up to the cent.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 19/11/2026
     */
    @Test
    void roundToCentsRoundsHalfUp() {
        assertEquals(33.75, BookingBO.roundToCents(33.749999999), DELTA);
        assertEquals(0.13, BookingBO.roundToCents(0.125), DELTA);
        assertEquals(10.12, BookingBO.roundToCents(10.124), DELTA);
    }

    //Claude (AI) 2026-12-16 Tests for the home page count of bookings by room type

    /**
     * Each booking is counted once for its room type and the rooms are in the
     * same order as the room type list.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    void countBookingsByRoomTypeCountsEachRoom() {
        List<Booking> bookings = Arrays.asList(
                buildBooking(BookingBO.ROOM_TYPE_GYM, false, true),
                buildBooking(BookingBO.ROOM_TYPE_PARTY_ROOM, true, false),
                buildBooking(BookingBO.ROOM_TYPE_GYM, false, false),
                buildBooking(BookingBO.ROOM_TYPE_SMALL_REC_ROOM, false, false),
                buildBooking(BookingBO.ROOM_TYPE_GYM, true, true));

        Map<String, Integer> bookingCounts = BookingBO.countBookingsByRoomType(bookings);

        assertEquals(1, bookingCounts.get(BookingBO.ROOM_TYPE_PARTY_ROOM));
        assertEquals(3, bookingCounts.get(BookingBO.ROOM_TYPE_GYM));
        assertEquals(1, bookingCounts.get(BookingBO.ROOM_TYPE_SMALL_REC_ROOM));
        assertEquals(BookingBO.ROOM_TYPES, new ArrayList<>(bookingCounts.keySet()));
    }

    /**
     * With no bookings (empty list or null) every room type is still shown
     * with a count of 0.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    void countBookingsByRoomTypeShowsZeroForEveryRoomWhenNoBookings() {
        Map<String, Integer> emptyCounts = BookingBO.countBookingsByRoomType(new ArrayList<>());
        Map<String, Integer> nullCounts = BookingBO.countBookingsByRoomType(null);

        assertEquals(BookingBO.ROOM_TYPES, new ArrayList<>(emptyCounts.keySet()));
        assertTrue(emptyCounts.values().stream().allMatch(count -> count == 0));
        assertEquals(emptyCounts, nullCounts);
    }

    /**
     * A booking with a missing or unknown room type (or a null booking) is not
     * counted and does not add a new room to the result.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    void countBookingsByRoomTypeIgnoresUnknownRooms() {
        List<Booking> bookings = Arrays.asList(
                buildBooking("Pool", false, false),
                buildBooking(null, false, false),
                null,
                buildBooking(BookingBO.ROOM_TYPE_PARTY_ROOM, false, false));

        Map<String, Integer> bookingCounts = BookingBO.countBookingsByRoomType(bookings);

        assertEquals(3, bookingCounts.size());
        assertEquals(1, bookingCounts.get(BookingBO.ROOM_TYPE_PARTY_ROOM));
        assertEquals(0, bookingCounts.get(BookingBO.ROOM_TYPE_GYM));
        assertEquals(0, bookingCounts.get(BookingBO.ROOM_TYPE_SMALL_REC_ROOM));
    }
}
