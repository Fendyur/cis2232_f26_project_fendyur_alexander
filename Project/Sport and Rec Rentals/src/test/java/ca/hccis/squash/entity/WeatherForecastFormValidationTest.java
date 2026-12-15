package ca.hccis.squash.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the Bean Validation annotations of the Weather page form
 * (number of days 1 to 16, required).
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
class WeatherForecastFormValidationTest {

    private ValidatorFactory validatorFactory;
    private Validator validator;

    /**
     * Create the validator before each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @BeforeEach
    void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    /**
     * Close the validator factory after each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    /**
     * Validate a form with a number of days.
     *
     * @param forecastDays Number of days (may be null)
     * @return Validation errors
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private Set<ConstraintViolation<WeatherForecastForm>> validateDays(Integer forecastDays) {
        WeatherForecastForm form = new WeatherForecastForm();
        form.setForecastDays(forecastDays);
        return validator.validate(form);
    }

    /**
     * The default (7), 1 and 16 are valid.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Days: default 7, 1 and 16 are valid")
    void validDays() {
        WeatherForecastForm defaultForm = new WeatherForecastForm();
        assertEquals(7, defaultForm.getForecastDays());
        assertTrue(validator.validate(defaultForm).isEmpty());
        assertTrue(validateDays(1).isEmpty());
        assertTrue(validateDays(16).isEmpty());
    }

    /**
     * 0 and 17 give the range message; null gives the required message.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Days: 0, 17 and empty are not valid")
    void invalidDays() {
        assertEquals("Number of days must be between 1 and 16", validateDays(0).iterator().next().getMessage());
        assertEquals("Number of days must be between 1 and 16", validateDays(17).iterator().next().getMessage());
        assertEquals("Number of days is required", validateDays(null).iterator().next().getMessage());
    }
}
