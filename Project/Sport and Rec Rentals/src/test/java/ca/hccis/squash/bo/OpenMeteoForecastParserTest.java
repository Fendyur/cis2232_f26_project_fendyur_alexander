package ca.hccis.squash.bo;

import ca.hccis.squash.entity.DailyForecast;
import ca.hccis.squash.entity.WeatherForecast;
import ca.hccis.squash.exception.WeatherForecastException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for OpenMeteoForecastParser (Open-Meteo API assignment). The
 * saved sample responses in src/test/resources/openmeteo are parsed, so no
 * network is needed.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
class OpenMeteoForecastParserTest {

    private static final double DELTA = 0.0001;

    /**
     * Parse the realistic 7 day sample.
     *
     * @return Parsed forecast
     * @throws WeatherForecastException if the sample can not be parsed (test fails)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private WeatherForecast parseSevenDaySample() throws WeatherForecastException {
        return OpenMeteoForecastParser.parseForecast(OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_7_DAYS));
    }

    /**
     * The 7 day sample gives 7 days in date order, one for each entry of daily.time.
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo sample: one day for each daily.time entry, in date order")
    void parseSampleHasSevenDaysInDateOrder() throws WeatherForecastException {
        List<DailyForecast> days = parseSevenDaySample().getDays();

        assertEquals(7, days.size());
        assertEquals(LocalDate.of(2026, 12, 16), days.get(0).getDate());
        assertEquals(LocalDate.of(2026, 12, 22), days.get(6).getDate());
    }

    /**
     * Index 3 of every daily array is the values of 2026-12-19.
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo sample: the parallel arrays are matched by index")
    void parseSampleMapsValuesByIndex() throws WeatherForecastException {
        DailyForecast day = parseSevenDaySample().getDays().get(3);

        assertEquals(LocalDate.of(2026, 12, 19), day.getDate());
        assertEquals(61, day.getWeatherCode());
        assertEquals(4.6, day.getMaxTemp(), DELTA);
        assertEquals(0.3, day.getMinTemp(), DELTA);
        assertEquals(85, day.getPrecipitationProbability());
        assertEquals(12.4, day.getPrecipitationSum(), DELTA);
        assertEquals(41.0, day.getWindSpeedMax(), DELTA);
        assertEquals(LocalTime.of(6, 59), day.getSunrise());
        assertEquals(LocalTime.of(15, 14), day.getSunset());
    }

    /**
     * The WMO weather codes are converted to text.
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo sample: weather codes are converted to text")
    void parseSampleConvertsWeatherCodesToText() throws WeatherForecastException {
        List<DailyForecast> days = parseSevenDaySample().getDays();

        assertEquals("Overcast", days.get(0).getWeatherDescription());
        assertEquals("Slight snow fall", days.get(1).getWeatherDescription());
        assertEquals("Moderate snow fall", days.get(2).getWeatherDescription());
        assertEquals("Slight rain", days.get(3).getWeatherDescription());
        assertEquals("Partly cloudy", days.get(4).getWeatherDescription());
        assertEquals("Clear sky", days.get(5).getWeatherDescription());
        assertEquals("Slight snow showers", days.get(6).getWeatherDescription());
    }

    /**
     * The date and the sunrise/sunset are formatted for the page.
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo sample: date as 'Wed Dec 16' and sunrise/sunset as '6:57 AM' / '3:13 PM'")
    void parseSampleFormatsDateSunriseAndSunset() throws WeatherForecastException {
        DailyForecast firstDay = parseSevenDaySample().getDays().get(0);

        assertEquals("Wed Dec 16", firstDay.getDateText());
        assertEquals("6:57 AM", firstDay.getSunriseText());
        assertEquals("3:13 PM", firstDay.getSunsetText());
    }

    /**
     * The units come from daily_units and the grid point and time zone from
     * the top level of the response.
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo sample: units from daily_units, grid point and time zone from the top level")
    void parseSampleReadsUnitsGridPointAndTimezone() throws WeatherForecastException {
        WeatherForecast forecast = parseSevenDaySample();

        assertEquals("°C", forecast.getTemperatureUnit());
        assertEquals("%", forecast.getPrecipitationProbabilityUnit());
        assertEquals("mm", forecast.getPrecipitationUnit());
        assertEquals("km/h", forecast.getWindSpeedUnit());
        assertEquals(46.395, forecast.getGridLatitude(), DELTA);
        assertEquals(-63.79, forecast.getGridLongitude(), DELTA);
        assertEquals(31.0, forecast.getElevation(), DELTA);
        assertEquals("America/New_York", forecast.getTimezone());
        assertEquals("EST", forecast.getTimezoneAbbreviation());
    }

    /**
     * JSON nulls, arrays shorter than daily.time, a missing array and values
     * that are not numbers/times give null values instead of an error, and the
     * units that are in daily_units are used (missing units use the defaults).
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo nulls: null, short, missing and bad values are null, the day is still shown")
    void parseNullsAndShortArraysGivesNullValues() throws WeatherForecastException {
        WeatherForecast forecast = OpenMeteoForecastParser.parseForecast(
                OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_WITH_NULLS));
        List<DailyForecast> days = forecast.getDays();

        //All 3 dates are kept
        assertEquals(3, days.size());

        //Day 2: JSON nulls
        assertNull(days.get(1).getWeatherCode());
        assertEquals(WeatherCode.DESCRIPTION_NOT_AVAILABLE, days.get(1).getWeatherDescription());
        assertNull(days.get(1).getMaxTemp());
        assertNull(days.get(1).getSunrise());
        assertEquals("", days.get(1).getSunriseText());

        //Day 2: number sent as text is accepted
        assertEquals(0.12, days.get(1).getPrecipitationSum(), DELTA);

        //Day 3: arrays shorter than time, a bad number, a bad time and a code not in the table
        assertNull(days.get(2).getMinTemp());
        assertNull(days.get(2).getPrecipitationProbability());
        assertNull(days.get(2).getPrecipitationSum());
        assertNull(days.get(2).getSunrise());
        assertEquals("Unknown weather (code 999)", days.get(2).getWeatherDescription());

        //wind_speed_10m_max is missing for every day
        assertTrue(days.stream().allMatch(day -> day.getWindSpeedMax() == null));

        //Units from daily_units, defaults for the missing ones; elevation null
        assertEquals("°F", forecast.getTemperatureUnit());
        assertEquals("inch", forecast.getPrecipitationUnit());
        assertEquals(OpenMeteoForecastParser.DEFAULT_PROBABILITY_UNIT, forecast.getPrecipitationProbabilityUnit());
        assertEquals(OpenMeteoForecastParser.DEFAULT_WIND_SPEED_UNIT, forecast.getWindSpeedUnit());
        assertNull(forecast.getElevation());
    }

    /**
     * Without daily_units the default units are used.
     *
     * @throws WeatherForecastException if the JSON can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo: no daily_units uses the default units")
    void parseWithoutDailyUnitsUsesDefaultUnits() throws WeatherForecastException {
        WeatherForecast forecast = OpenMeteoForecastParser.parseForecast(
                "{\"daily\":{\"time\":[\"2026-12-16\"],\"temperature_2m_max\":[1.5]}}");

        assertEquals(1, forecast.getDays().size());
        assertEquals(1.5, forecast.getDays().get(0).getMaxTemp(), DELTA);
        assertEquals("°C", forecast.getTemperatureUnit());
        assertEquals("mm", forecast.getPrecipitationUnit());
        assertNull(forecast.getGridLatitude());
    }

    /**
     * A day whose date can not be read is skipped and the others are kept.
     *
     * @throws WeatherForecastException if the JSON can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo: a day with a bad date is skipped")
    void parseBadDateSkipsTheDay() throws WeatherForecastException {
        WeatherForecast forecast = OpenMeteoForecastParser.parseForecast(
                "{\"daily\":{\"time\":[\"2026-12-16\",\"not a date\",\"2026-12-18\"],"
                        + "\"temperature_2m_max\":[1.0,2.0,3.0]}}");

        assertEquals(2, forecast.getDays().size());
        assertEquals(LocalDate.of(2026, 12, 18), forecast.getDays().get(1).getDate());
        //The values stay with their own date (index 2), not shifted
        assertEquals(3.0, forecast.getDays().get(1).getMaxTemp(), DELTA);
    }

    /**
     * An Open-Meteo error response throws with the reason in the message.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo error response (\"error\": true) throws with the reason")
    void parseErrorResponseThrowsWithReason() {
        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> OpenMeteoForecastParser.parseForecast(OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_ERROR)));

        assertTrue(exception.getMessage().contains("could not provide a forecast"));
        assertTrue(exception.getMessage().contains("Allowed range 0 to 16"));
    }

    /**
     * Text that is not JSON throws with the friendly message.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Malformed JSON throws with a friendly message")
    void parseMalformedJsonThrows() {
        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> OpenMeteoForecastParser.parseForecast("<html>Bad gateway</html>"));

        assertEquals(OpenMeteoForecastParser.MESSAGE_MALFORMED, exception.getMessage());
        assertNotNull(exception.getCause());
    }

    /**
     * An empty response, no daily object or an empty time array throws.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Empty response, missing daily object or no days throws")
    void parseMissingDataThrows() {
        assertEquals(OpenMeteoForecastParser.MESSAGE_EMPTY, assertThrows(WeatherForecastException.class,
                () -> OpenMeteoForecastParser.parseForecast("  ")).getMessage());
        assertEquals(OpenMeteoForecastParser.MESSAGE_NO_DAILY, assertThrows(WeatherForecastException.class,
                () -> OpenMeteoForecastParser.parseForecast("{\"latitude\":46.39}")).getMessage());
        assertEquals(OpenMeteoForecastParser.MESSAGE_NO_DAYS, assertThrows(WeatherForecastException.class,
                () -> OpenMeteoForecastParser.parseForecast("{\"daily\":{\"time\":[]}}")).getMessage());
        assertEquals(OpenMeteoForecastParser.MESSAGE_NO_DAYS, assertThrows(WeatherForecastException.class,
                () -> OpenMeteoForecastParser.parseForecast("{\"daily\":{\"time\":[\"bad\"]}}")).getMessage());
    }

    /**
     * findErrorReason gives the reason of an error response and null for anything else.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("findErrorReason: reason of an error response, null otherwise")
    void findErrorReasonOnlyForErrorResponses() {
        assertEquals("Invalid value for parameter 'forecast_days'. Allowed range 0 to 16.",
                OpenMeteoForecastParser.findErrorReason(OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_ERROR)));
        assertEquals(OpenMeteoForecastParser.REASON_NOT_GIVEN, OpenMeteoForecastParser.findErrorReason("{\"error\":true}"));
        assertNull(OpenMeteoForecastParser.findErrorReason(OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_7_DAYS)));
        assertNull(OpenMeteoForecastParser.findErrorReason("Internal Server Error"));
        assertNull(OpenMeteoForecastParser.findErrorReason(null));
    }
}
