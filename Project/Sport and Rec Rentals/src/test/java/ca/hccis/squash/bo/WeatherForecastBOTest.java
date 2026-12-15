package ca.hccis.squash.bo;

import ca.hccis.squash.entity.DailyForecast;
import ca.hccis.squash.entity.ForecastSummary;
import ca.hccis.squash.exception.WeatherForecastException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for WeatherForecastBO (Open-Meteo API assignment): the request
 * URL, the number of days validation, the date/time formats and the summary
 * calculations. No network is needed.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
class WeatherForecastBOTest {

    private static final double DELTA = 0.0001;
    private static final String BASE_URL = "https://api.open-meteo.com/v1/forecast";

    /**
     * Build a forecast day with the values used by the summary.
     *
     * @param dayOfMonth  Day in December 2026
     * @param maxTemp     High (may be null)
     * @param minTemp     Low (may be null)
     * @param probability Chance of precipitation (may be null)
     * @param sum         Precipitation (may be null)
     * @return Forecast day
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private DailyForecast buildDay(int dayOfMonth, Double maxTemp, Double minTemp, Integer probability, Double sum) {
        DailyForecast day = new DailyForecast();
        day.setDate(LocalDate.of(2026, 12, dayOfMonth));
        day.setMaxTemp(maxTemp);
        day.setMinTemp(minTemp);
        day.setPrecipitationProbability(probability);
        day.setPrecipitationSum(sum);
        return day;
    }

    /**
     * The request URL has the facility location, the time zone (URL encoded),
     * the number of days and the 8 daily variables.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Request URL: location, encoded time zone, forecast_days and the daily variables")
    void buildForecastUrlHasAllParameters() {
        assertEquals("https://api.open-meteo.com/v1/forecast?latitude=46.3912&longitude=-63.7887"
                        + "&timezone=America%2FNew_York&forecast_days=7"
                        + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,"
                        + "precipitation_sum,sunrise,sunset,wind_speed_10m_max",
                WeatherForecastBO.buildForecastUrl(BASE_URL, 7));
    }

    /**
     * The URL can not be built with a blank base URL or an invalid number of days.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Request URL: blank base URL or days outside 1-16 throws")
    void buildForecastUrlRejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> WeatherForecastBO.buildForecastUrl(" ", 7));
        assertThrows(IllegalArgumentException.class, () -> WeatherForecastBO.buildForecastUrl(BASE_URL, 0));
        assertThrows(IllegalArgumentException.class, () -> WeatherForecastBO.buildForecastUrl(BASE_URL, 17));
        assertThrows(IllegalArgumentException.class, () -> WeatherForecastBO.buildForecastUrl(BASE_URL, null));
    }

    /**
     * 1 and 16 are valid; 0, 17 and null are not.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Number of days: 1 to 16 is valid")
    void validateForecastDaysRange() {
        assertNull(WeatherForecastBO.validateForecastDays(1));
        assertNull(WeatherForecastBO.validateForecastDays(7));
        assertNull(WeatherForecastBO.validateForecastDays(16));
        assertEquals(WeatherForecastBO.MESSAGE_DAYS_RANGE, WeatherForecastBO.validateForecastDays(0));
        assertEquals(WeatherForecastBO.MESSAGE_DAYS_RANGE, WeatherForecastBO.validateForecastDays(17));
        assertEquals(WeatherForecastBO.MESSAGE_DAYS_REQUIRED, WeatherForecastBO.validateForecastDays(null));
    }

    /**
     * Dates are "Wed Dec 16" and times "7:58 AM" / "12:05 PM" / "12:00 AM".
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Formats: 'Wed Dec 16' and '7:58 AM'")
    void formatDateAndTime() {
        assertEquals("Wed Dec 16", WeatherForecastBO.formatDate(LocalDate.of(2026, 12, 16)));
        assertEquals("Fri Jan 1", WeatherForecastBO.formatDate(LocalDate.of(2027, 1, 1)));
        assertEquals("7:58 AM", WeatherForecastBO.formatTime(LocalDateTime.of(2026, 12, 16, 7, 58)));
        assertEquals("4:13 PM", WeatherForecastBO.formatTime(LocalDateTime.of(2026, 12, 16, 16, 13)));
        assertEquals("12:05 PM", WeatherForecastBO.formatTime(LocalDateTime.of(2026, 12, 16, 12, 5)));
        assertEquals("12:00 AM", WeatherForecastBO.formatTime(LocalDateTime.of(2026, 12, 16, 0, 0)));
        assertEquals("", WeatherForecastBO.formatDate(null));
        assertEquals("", WeatherForecastBO.formatTime(null));
    }

    /**
     * Summary of the 7 day sample: warmest Dec 19 (4.6), coldest Dec 21
     * (-13.2), wettest Dec 18 (90%, more than Dec 19 85% with more mm),
     * average high -0.4, 4 days at 50% or more and 27.4 mm in total.
     *
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Summary of the 7 day sample: warmest, coldest, wettest, average high, rainy days, total")
    void calculateSummaryOfSample() throws WeatherForecastException {
        List<DailyForecast> days = OpenMeteoForecastParser.parseForecast(
                OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_7_DAYS)).getDays();

        ForecastSummary summary = WeatherForecastBO.calculateSummary(days);

        assertEquals(7, summary.getDayCount());
        assertEquals(LocalDate.of(2026, 12, 19), summary.getWarmestDay().getDate());
        assertEquals(LocalDate.of(2026, 12, 21), summary.getColdestDay().getDate());
        assertEquals(LocalDate.of(2026, 12, 18), summary.getWettestDay().getDate());
        //(-1.2 - 0.4 + 1.8 + 4.6 - 2.5 - 4.1 - 1.0) / 7 = -2.8 / 7 = -0.4
        assertEquals(-0.4, summary.getAverageHigh(), DELTA);
        //65%, 90%, 85% and 55%
        assertEquals(4, summary.getRainyDayCount());
        assertEquals(50, summary.getRainyDayThreshold());
        //2.3 + 9.6 + 12.4 + 3.1
        assertEquals(27.4, summary.getTotalPrecipitation(), DELTA);
    }

    /**
     * Null values are skipped: the average uses only the days with a high, a
     * day with no chance of precipitation is not counted as rainy.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Summary skips null values")
    void calculateSummarySkipsNulls() {
        DailyForecast first = buildDay(16, 2.0, null, null, null);
        DailyForecast second = buildDay(17, null, -3.0, 50, null);
        DailyForecast third = buildDay(18, 5.0, null, null, 1.25);
        List<DailyForecast> days = List.of(first, second, third);

        ForecastSummary summary = WeatherForecastBO.calculateSummary(days);

        assertEquals(3, summary.getDayCount());
        assertSame(third, summary.getWarmestDay());
        assertSame(second, summary.getColdestDay());
        assertSame(second, summary.getWettestDay());
        //(2.0 + 5.0) / 2 days that have a high
        assertEquals(3.5, summary.getAverageHigh(), DELTA);
        //50% counts (at or above the threshold)
        assertEquals(1, summary.getRainyDayCount());
        assertEquals(1.3, summary.getTotalPrecipitation(), DELTA);
    }

    /**
     * Ties use the earlier day; the same chance of precipitation is decided by
     * the precipitation sum.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Summary ties: earlier day wins, same chance is decided by the amount")
    void calculateSummaryTies() {
        DailyForecast first = buildDay(16, 3.0, -2.0, 70, 1.0);
        DailyForecast second = buildDay(17, 3.0, -2.0, 70, 4.0);
        DailyForecast third = buildDay(18, 1.0, 0.0, 70, 4.0);

        ForecastSummary summary = WeatherForecastBO.calculateSummary(List.of(first, second, third));

        assertSame(first, summary.getWarmestDay());
        assertSame(first, summary.getColdestDay());
        assertSame(second, summary.getWettestDay());
    }

    /**
     * No chance and no amount of precipitation gives no wettest day; no days
     * or no values gives an empty summary.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Summary with no precipitation, no values or no days")
    void calculateSummaryEmptyCases() {
        ForecastSummary dry = WeatherForecastBO.calculateSummary(List.of(buildDay(16, 1.0, -1.0, 0, 0.0)));
        assertNull(dry.getWettestDay());
        assertEquals(0, dry.getRainyDayCount());

        ForecastSummary noValues = WeatherForecastBO.calculateSummary(List.of(buildDay(16, null, null, null, null)));
        assertEquals(1, noValues.getDayCount());
        assertNull(noValues.getWarmestDay());
        assertNull(noValues.getColdestDay());
        assertNull(noValues.getAverageHigh());

        ForecastSummary noDays = WeatherForecastBO.calculateSummary(new ArrayList<>());
        assertEquals(0, noDays.getDayCount());
        assertEquals(0, WeatherForecastBO.calculateSummary(null).getDayCount());
    }
}
