package ca.hccis.squash.rest;

import ca.hccis.squash.bo.BookingBO;
import ca.hccis.squash.bo.BookingValidationBO;
import ca.hccis.squash.exception.BookingNotFoundException;
import ca.hccis.squash.exception.BookingValidationException;
import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * REST service for the bookings (sprint 4). Gives JSON access to the booking
 * crud at /api/BookingService/v1/bookings:
 * <ul>
 *     <li>GET    /           all bookings (200, or 204 if there are none)</li>
 *     <li>GET    /{id}       one booking (200, or 404)</li>
 *     <li>POST   /           add a booking (201 with a Location header, or 400)</li>
 *     <li>PUT    /{id}       update a booking (200, 400 or 404); POST /{id} does the same</li>
 *     <li>DELETE /{id}       delete a booking (204, or 404)</li>
 * </ul>
 * A booking sent to the service is checked with the same annotation and
 * business rules as the MVC form (BookingValidationBO) and the prices are
 * always calculated by BookingBO, so any id or prices sent by the client are
 * ignored. Errors are turned into JSON responses by BookingRestExceptionHandler.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 * @modifiedby Claude (AI) 2026-12-15 Add and update also check the sprint 5 operating hours and
 * no double booking rules (400 with the error on startTime/endTime).
 */
@RestController
@RequestMapping(BookingRestService.BASE_PATH)
@Tag(name = "Bookings", description = "Booking crud for Sport and Rec Rentals (public, no token needed)")
public class BookingRestService {

    public static final String BASE_PATH = "/api/BookingService/v1/bookings";

    private static final Logger logger = LoggerFactory.getLogger(BookingRestService.class);

    //Example request body shown in Swagger UI (id and prices are calculated so they are not sent)
    private static final String EXAMPLE_BOOKING_JSON = "{\"bookingName\":\"Jane Doe\",\"roomType\":\"Party Room\","
            + "\"bookingDate\":\"2026-12-20\",\"startTime\":\"13:00\",\"endTime\":\"16:00\",\"groupNum\":12,"
            + "\"equipmentNeeded\":false,\"birthday\":true,\"phone\":\"902-555-1234\",\"email\":\"jane@example.com\"}";

    private final BookingRepository bookingRepository;
    private final Validator validator;

    /**
     * Create the service with the booking repository and the Bean Validation
     * validator.
     *
     * @param bookingRepository Repository for the booking table
     * @param validator         Jakarta Bean Validation validator (from Spring Boot)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Autowired
    public BookingRestService(BookingRepository bookingRepository, Validator validator) {
        this.bookingRepository = bookingRepository;
        this.validator = validator;
    }

    /**
     * Get all of the bookings sorted by date and start time.
     *
     * @return 200 with the bookings, or 204 No Content if there are no bookings
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get all bookings", description = "Returns every booking sorted by date and start time.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of bookings",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Booking.class)))),
            @ApiResponse(responseCode = "204", description = "There are no bookings", content = @Content)
    })
    public ResponseEntity<List<Booking>> getAll() {
        List<Booking> bookings = bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc();
        logger.info("REST get all bookings: {}", bookings.size());

        //Output: 204 when there is nothing to return (same as the template service)
        if (bookings.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(bookings);
    }

    /**
     * Get one booking by its id.
     *
     * @param id ID of the booking
     * @return 200 with the booking
     * @throws BookingNotFoundException if there is no booking with the id (404)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get one booking", description = "Returns the booking with the given id.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The booking",
                    content = @Content(schema = @Schema(implementation = Booking.class))),
            @ApiResponse(responseCode = "400", description = "The id is not a number",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No booking with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Booking> getById(@Parameter(description = "Booking id", example = "1")
                                           @PathVariable Integer id) {
        Booking booking = bookingRepository.findById(id).orElseThrow(() -> new BookingNotFoundException(id));
        return ResponseEntity.ok(booking);
    }

    /**
     * Add a booking. The booking is validated (annotations and business rules,
     * the date must be today or later), the prices are calculated and it is
     * saved. Any id or prices sent by the client are ignored.
     *
     * @param booking Booking to add (JSON request body)
     * @return 201 Created with the saved booking and a Location header with its url
     * @throws BookingValidationException if the booking is not valid (400, nothing is saved)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Add a booking",
            description = "Validates the booking (same rules as the Add form: the date must be today or later, "
                    + "the end time after the start time, the times between 08:00 and 22:00 and the room not "
                    + "already booked at an overlapping time on the date), calculates the prices and saves it. "
                    + "Any id or prices in the request are ignored.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = Booking.class),
                            examples = @ExampleObject(name = "Birthday party", value = EXAMPLE_BOOKING_JSON))))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Booking added (Location header has its url)",
                    content = @Content(schema = @Schema(implementation = Booking.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or the JSON is malformed",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Booking> create(@RequestBody Booking booking) {

        //Input: a new booking never has an id (the database generates it)
        booking.setId(null);
        validateOrThrow(booking, true);

        //Prices are always calculated here, not taken from the client
        BookingBO.calculatePrices(booking);
        Booking savedBooking = bookingRepository.save(booking);
        logger.info("REST booking added: {}", savedBooking.getId());

        //Output: 201 with the url of the new booking in the Location header
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(BASE_PATH + "/{id}").buildAndExpand(savedBooking.getId()).toUri();
        return ResponseEntity.created(location).body(savedBooking);
    }

    /**
     * Update a booking. The booking must exist; it is validated with the edit
     * rules (any real date, so past bookings can be corrected), the prices are
     * recalculated and it is saved.
     *
     * @param id      ID of the booking to update (the id in the body is ignored)
     * @param booking New values for the booking (JSON request body)
     * @return 200 with the saved booking
     * @throws BookingNotFoundException   if there is no booking with the id (404)
     * @throws BookingValidationException if the booking is not valid (400, nothing is saved)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update a booking",
            description = "Validates the booking (same rules as the Edit form: any real date, times between "
                    + "08:00 and 22:00 and no overlap with another booking of the room), recalculates the "
                    + "prices and saves it. The id in the path is used; prices in the request are ignored.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = Booking.class),
                            examples = @ExampleObject(name = "Birthday party", value = EXAMPLE_BOOKING_JSON))))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booking updated",
                    content = @Content(schema = @Schema(implementation = Booking.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or the JSON is malformed",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No booking with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Booking> update(@Parameter(description = "Booking id", example = "1")
                                          @PathVariable Integer id,
                                          @RequestBody Booking booking) {

        //Input: the booking to update must already exist
        if (!bookingRepository.existsById(id)) {
            throw new BookingNotFoundException(id);
        }
        booking.setId(id);
        validateOrThrow(booking, false);

        //Recalculate the prices and save
        BookingBO.calculatePrices(booking);
        Booking savedBooking = bookingRepository.save(booking);
        logger.info("REST booking updated: {}", savedBooking.getId());
        return ResponseEntity.ok(savedBooking);
    }

    /**
     * Update a booking using POST (for clients that can only send GET and POST).
     * Does exactly the same as the PUT update.
     *
     * @param id      ID of the booking to update
     * @param booking New values for the booking (JSON request body)
     * @return 200 with the saved booking
     * @throws BookingNotFoundException   if there is no booking with the id (404)
     * @throws BookingValidationException if the booking is not valid (400, nothing is saved)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @PostMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update a booking (POST)", description = "Same as PUT /{id}, for clients that only use POST.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booking updated",
                    content = @Content(schema = @Schema(implementation = Booking.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or the JSON is malformed",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No booking with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Booking> updateWithPost(@Parameter(description = "Booking id", example = "1")
                                                  @PathVariable Integer id,
                                                  @RequestBody Booking booking) {
        return update(id, booking);
    }

    /**
     * Delete a booking.
     *
     * @param id ID of the booking to delete
     * @return 204 No Content when the booking was deleted
     * @throws BookingNotFoundException if there is no booking with the id (404)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a booking", description = "Deletes the booking with the given id.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Booking deleted", content = @Content),
            @ApiResponse(responseCode = "400", description = "The id is not a number",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No booking with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> delete(@Parameter(description = "Booking id", example = "1")
                                       @PathVariable Integer id) {
        if (!bookingRepository.existsById(id)) {
            throw new BookingNotFoundException(id);
        }
        bookingRepository.deleteById(id);
        logger.info("REST booking deleted: {}", id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Validate a booking with the annotation and business rules and throw an
     * exception with the field errors if it is not valid.
     *
     * @param booking    Booking to validate
     * @param newBooking true when adding (date must be today or later), false when updating
     * @throws BookingValidationException if there are any errors
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     * @modifiedby Claude (AI) 2026-12-15 Passes the repository so the sprint 5 no double booking
     * rule is checked (operating hours are checked by the business validation too).
     */
    private void validateOrThrow(Booking booking, boolean newBooking) {
        //Claude (AI) 2026-12-15 The repository is used for the no double booking rule (sprint 5)
        BindingResult bindingResult = BookingValidationBO.validateAll(booking, newBooking, LocalDate.now(), validator,
                bookingRepository);
        if (bindingResult.hasErrors()) {
            logger.info("REST booking validation errors: {}", bindingResult.getErrorCount());
            throw new BookingValidationException(BookingValidationBO.getFieldErrorMap(bindingResult));
        }
    }
}
