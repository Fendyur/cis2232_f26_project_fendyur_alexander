package ca.hccis.squash.bo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for the WMO weather code to text conversion (WeatherCode).
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
class WeatherCodeTest {

    /**
     * Every code in the WMO table gives its text.
     *
     * @param code        WMO code
     * @param description Expected text
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @ParameterizedTest(name = "code {0} = {1}")
    @CsvSource({
            "0, Clear sky", "1, Mainly clear", "2, Partly cloudy", "3, Overcast",
            "45, Fog", "48, Depositing rime fog",
            "51, Light drizzle", "53, Moderate drizzle", "55, Dense drizzle",
            "56, Light freezing drizzle", "57, Dense freezing drizzle",
            "61, Slight rain", "63, Moderate rain", "65, Heavy rain",
            "66, Light freezing rain", "67, Heavy freezing rain",
            "71, Slight snow fall", "73, Moderate snow fall", "75, Heavy snow fall", "77, Snow grains",
            "80, Slight rain showers", "81, Moderate rain showers", "82, Violent rain showers",
            "85, Slight snow showers", "86, Heavy snow showers",
            "95, Thunderstorm", "96, Thunderstorm with slight hail", "99, Thunderstorm with heavy hail"
    })
    @DisplayName("WMO weather code to text")
    void describeKnownCode(int code, String description) {
        assertEquals(description, WeatherCode.describe(code));
    }

    /**
     * The table has the 28 WMO codes, each only once.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("All 28 WMO codes are in the table once")
    void tableHasEveryCodeOnce() {
        assertEquals(28, WeatherCode.values().length);
        assertEquals(28, Arrays.stream(WeatherCode.values()).mapToInt(WeatherCode::getCode).distinct().count());
    }

    /**
     * A null code is "Not available" and a code that is not in the table is "Unknown".
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Null code is 'Not available', a code not in the table is 'Unknown'")
    void describeNullAndUnknownCode() {
        assertEquals("Not available", WeatherCode.describe(null));
        assertEquals("Unknown weather (code 4)", WeatherCode.describe(4));
        assertNull(WeatherCode.findByCode(4));
        assertNull(WeatherCode.findByCode(null));
        assertEquals(WeatherCode.OVERCAST, WeatherCode.findByCode(3));
    }
}
