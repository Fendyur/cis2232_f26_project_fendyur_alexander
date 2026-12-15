package ca.hccis.squash.graphql;

import ca.hccis.squash.bo.BookingBO;
import ca.hccis.squash.bo.BookingValidationBO;
import ca.hccis.squash.exception.BookingValidationException;
import ca.hccis.squash.jpa.entity.Booking;
import ca.hccis.squash.repositories.BookingRepository;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * GraphQL controller for the bookings (sprint 4). The schema is in
 * resources/graphql/booking.graphqls and can be tried in GraphiQL at /graphiql.
 * <ul>
 *     <li>query bookings: all bookings</li>
 *     <li>query booking(id): one booking (null if not found)</li>
 *     <li>mutation addBooking(input): validates, calculates the prices and saves a booking</li>
 * </ul>
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
@Controller
public class BookingGraphQLController {

    private static final Logger logger = LoggerFactory.getLogger(BookingGraphQLController.class);

    public static final String EXTENSION_FIELD_ERRORS = "fieldErrors";

    private final BookingRepository bookingRepository;
    private final Validator validator;

    /**
     * Create the controller with the booking repository and the Bean
     * Validation validator.
     *
     * @param bookingRepository Repository for the booking table
     * @param validator         Jakarta Bean Validation validator
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    public BookingGraphQLController(BookingRepository bookingRepository, Validator validator) {
        this.bookingRepository = bookingRepository;
        this.validator = validator;
    }

    /**
     * Get all of the bookings sorted by date and start time.
     *
     * @return All bookings (empty list if there are none)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @QueryMapping
    public List<Booking> bookings() {
        return bookingRepository.findAllByOrderByBookingDateAscStartTimeAscIdAsc();
    }

    /**
     * Get one booking by id.
     *
     * @param id ID of the booking
     * @return The booking, or null if there is no booking with the id
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @QueryMapping
    public Booking booking(@Argument Integer id) {
        return bookingRepository.findById(id).orElse(null);
    }

    /**
     * Add a booking: validate it with the same rules as the Add form, calculate
     * the prices and save it.
     *
     * @param input Values entered for the booking
     * @return The saved booking with its id and calculated prices
     * @throws BookingValidationException if the booking is not valid (returned as a GraphQL error)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     * @modifiedby Claude (AI) 2026-12-15 Passes the repository so the sprint 5 operating hours and
     * no double booking rules are checked like on the Add form.
     */
    @MutationMapping
    public Booking addBooking(@Argument BookingInput input) {
        Booking booking = input.toEntity();

        //Same annotation and business rules as the Add form (date today or later)
        //Claude (AI) 2026-12-15 The repository is used for the no double booking rule (sprint 5)
        BindingResult bindingResult = BookingValidationBO.validateAll(booking, true, LocalDate.now(), validator,
                bookingRepository);
        if (bindingResult.hasErrors()) {
            throw new BookingValidationException(BookingValidationBO.getFieldErrorMap(bindingResult));
        }

        //Calculate the prices and save
        BookingBO.calculatePrices(booking);
        Booking savedBooking = bookingRepository.save(booking);
        logger.info("GraphQL booking added: {}", savedBooking.getId());
        return savedBooking;
    }

    /**
     * Turn a booking validation exception into a GraphQL error (BAD_REQUEST)
     * whose message lists every field error. The field errors are also in the
     * error's extensions as fieldErrors.
     *
     * @param exception   Validation exception with the field errors
     * @param environment Data fetching environment (for the path and location of the error)
     * @return GraphQL error for the response
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @GraphQlExceptionHandler
    public GraphQLError handleValidation(BookingValidationException exception, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment)
                .errorType(ErrorType.BAD_REQUEST)
                .message(exception.getMessage())
                .extensions(Map.of(EXTENSION_FIELD_ERRORS, exception.getFieldErrors()))
                .build();
    }
}
