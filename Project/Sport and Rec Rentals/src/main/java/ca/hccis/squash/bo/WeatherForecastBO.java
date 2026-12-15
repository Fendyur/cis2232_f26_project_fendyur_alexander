package ca.hccis.squash.bo;

import ca.hccis.squash.entity.DailyForecast;
import ca.hccis.squash.entity.ForecastSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Business logic for the Weather page (Open-Meteo API assignment): the fixed
 * facility location, building the forecast request URL, checking the number
 * of days, formatting dates and times and calculating the summary of the
 * forecast days (warmest, coldest and wettest day, average high and the number
 * of days with a high chance of precipitation). There is no network code here
 * so all of it can be unit tested.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class WeatherForecastBO {

    //Fixed location of the facility (same location as the booking API client page)
    public static final String FACILITY_NAME = "Sport and Rec Rentals facility";
    public static final double FACILITY_LATITUDE = 46.3912;
    public static final double FACILITY_LONGITUDE = -63.7887;
    public static final String FACILITY_TIMEZONE = "America/New_York";

    //Number of days that can be asked for (Open-Meteo forecasts up to 16 days)
    public static final int MIN_FORECAST_DAYS = 1;
    public static final int MAX_FORECAST_DAYS = 16;
    public static final int DEFAULT_FORECAST_DAYS = 7;

    //Days with this chance of precipitation (%) or more are counted as rainy days
    public static final int RAINY_DAY_PROBABILITY_THRESHOLD = 50;

    //Open-Meteo daily variables asked for (names from the Open-Meteo docs)
    public static final String DAILY_WEATHER_CODE = "weather_code";
    public static final String DAILY_TEMPERATURE_MAX = "temperature_2m_max";
    public static final String DAILY_TEMPERATURE_MIN = "temperature_2m_min";
    public static final String DAILY_PRECIPITATION_PROBABILITY_MAX = "precipitation_probability_max";
    public static final String DAILY_PRECIPITATION_SUM = "precipitation_sum";
    public static final String DAILY_SUNRISE = "sunrise";
    public static final String DAILY_SUNSET = "sunset";
    public static final String DAILY_WIND_SPEED_MAX = "wind_speed_10m_max";
    public static final List<String> DAILY_VARIABLES = List.of(DAILY_WEATHER_CODE, DAILY_TEMPERATURE_MAX,
            DAILY_TEMPERATURE_MIN, DAILY_PRECIPITATION_PROBABILITY_MAX, DAILY_PRECIPITATION_SUM, DAILY_SUNRISE,
            DAILY_SUNSET, DAILY_WIND_SPEED_MAX);

    //Display formats, e.g. "Wed Dec 16" and "7:58 AM" (English so the text is the same on every computer)
    public static final DateTimeFormatter DATE_DISPLAY_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH);
    public static final DateTimeFormatter TIME_DISPLAY_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    public static final String MESSAGE_DAYS_REQUIRED = "Number of days is required";
    public static final String MESSAGE_DAYS_RANGE = "Number of days must be between " + MIN_FORECAST_DAYS
            + " and " + MAX_FORECAST_DAYS;

    private static final int SUMMARY_DECIMAL_PLACES = 1;

    /**
     * Check the number of forecast days (1 to 16).
     *
     * @param forecastDays Number of days entered (may be null)
     * @return Error message, or null if the number of days is valid
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String validateForecastDays(Integer forecastDays) {
        if (forecastDays == null) {
            return MESSAGE_DAYS_REQUIRED;
        }
        if (forecastDays < MIN_FORECAST_DAYS || forecastDays > MAX_FORECAST_DAYS) {
            return MESSAGE_DAYS_RANGE;
        }
        return null;
    }

    /**
     * Build the Open-Meteo forecast request URL for the facility, e.g.
     * https://api.open-meteo.com/v1/forecast?latitude=46.3912&amp;longitude=-63.7887
     * &amp;timezone=America%2FNew_York&amp;forecast_days=7&amp;daily=weather_code,temperature_2m_max,...
     *
     * @param baseUrl      Forecast endpoint (openmeteo.forecast.url in application.properties)
     * @param forecastDays Number of days to forecast (1 to 16)
     * @return Full request URL
     * @throws IllegalArgumentException if the base URL is blank or the number of days is not 1 to 16
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String buildForecastUrl(String baseUrl, Integer forecastDays) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("The Open-Meteo forecast URL is not set");
        }
        String daysError = validateForecastDays(forecastDays);
        if (daysError != null) {
            throw new IllegalArgumentException(daysError);
        }

        //Query parameters: location, time zone (URL encoded, the / becomes %2F), days and the daily variables
        return baseUrl.trim()
                + "?latitude=" + BigDecimal.valueOf(FACILITY_LATITUDE).toPlainString()
                + "&longitude=" + BigDecimal.valueOf(FACILITY_LONGITUDE).toPlainString()
                + "&timezone=" + URLEncoder.encode(FACILITY_TIMEZONE, StandardCharsets.UTF_8)
                + "&forecast_days=" + forecastDays
                + "&daily=" + String.join(",", DAILY_VARIABLES);
    }

    /**
     * Format a forecast date for the page, e.g. 2026-12-16 gives "Wed Dec 16".
     *
     * @param date Date (may be null)
     * @return Formatted date, or an empty string if the date is null
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(DATE_DISPLAY_FORMAT);
    }

    /**
     * Format the time of a sunrise/sunset date-time for the page, e.g.
     * 2026-12-16T07:58 gives "7:58 AM".
     *
     * @param dateTime Date and time (may be null)
     * @return Formatted time, or an empty string if the date-time is null
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String formatTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        return dateTime.format(TIME_DISPLAY_FORMAT);
    }

    /**
     * Calculate the summary of the forecast days. Values that are null (not sent
     * by Open-Meteo) are skipped. When two days have the same value the earlier
     * day is used.
     * <ul>
     * <li>warmest day: highest maximum temperature</li>
     * <li>coldest day: lowest minimum temperature</li>
     * <li>wettest day: highest chance of precipitation, then the most precipitation
     * (none if no day has a chance or amount above 0)</li>
     * <li>average high: average of the maximum temperatures (1 decimal)</li>
     * <li>rainy days: days with a chance of precipitation of 50% or more</li>
     * <li>total precipitation: sum of the precipitation of all days (1 decimal)</li>
     * </ul>
     *
     * @param days Forecast days (may be null or empty)
     * @return Summary of the days
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static ForecastSummary calculateSummary(List<DailyForecast> days) {
        ForecastSummary summary = new ForecastSummary();
        summary.setRainyDayThreshold(RAINY_DAY_PROBABILITY_THRESHOLD);
        if (days == null || days.isEmpty()) {
            return summary;
        }
        summary.setDayCount(days.size());

        DailyForecast warmestDay = null;
        DailyForecast coldestDay = null;
        DailyForecast wettestDay = null;
        double totalHigh = 0;
        int highCount = 0;
        int rainyDayCount = 0;
        double totalPrecipitation = 0;

        for (DailyForecast day : days) {
            //Warmest day and the total of the highs for the average
            if (day.getMaxTemp() != null) {
                if (warmestDay == null || day.getMaxTemp() > warmestDay.getMaxTemp()) {
                    warmestDay = day;
                }
                totalHigh += day.getMaxTemp();
                highCount++;
            }

            //Coldest day (lowest low)
            if (day.getMinTemp() != null
                    && (coldestDay == null || day.getMinTemp() < coldestDay.getMinTemp())) {
                coldestDay = day;
            }

            //Wettest day: only days with some chance or amount of precipitation
            if (hasPrecipitation(day) && (wettestDay == null || isWetter(day, wettestDay))) {
                wettestDay = day;
            }

            //Rainy days (chance of precipitation at or above the threshold)
            if (day.getPrecipitationProbability() != null
                    && day.getPrecipitationProbability() >= RAINY_DAY_PROBABILITY_THRESHOLD) {
                rainyDayCount++;
            }

            //Total precipitation
            if (day.getPrecipitationSum() != null) {
                totalPrecipitation += day.getPrecipitationSum();
            }
        }

        summary.setWarmestDay(warmestDay);
        summary.setColdestDay(coldestDay);
        summary.setWettestDay(wettestDay);
        summary.setAverageHigh(highCount == 0 ? null : roundToOneDecimal(totalHigh / highCount));
        summary.setRainyDayCount(rainyDayCount);
        summary.setTotalPrecipitation(roundToOneDecimal(totalPrecipitation));
        return summary;
    }

    /**
     * Check if a day has a chance or an amount of precipitation above 0.
     *
     * @param day Forecast day
     * @return true if the chance of precipitation or the precipitation sum is more than 0
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static boolean hasPrecipitation(DailyForecast day) {
        boolean hasProbability = day.getPrecipitationProbability() != null && day.getPrecipitationProbability() > 0;
        boolean hasAmount = day.getPrecipitationSum() != null && day.getPrecipitationSum() > 0;
        return hasProbability || hasAmount;
    }

    /**
     * Compare two days for the wettest day: the higher chance of precipitation
     * wins, and if the chance is the same the higher precipitation sum wins.
     * A missing value counts as less than 0.
     *
     * @param day     Day to check
     * @param current Current wettest day
     * @return true if the day is wetter than the current wettest day
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static boolean isWetter(DailyForecast day, DailyForecast current) {
        int dayProbability = day.getPrecipitationProbability() == null ? -1 : day.getPrecipitationProbability();
        int currentProbability = current.getPrecipitationProbability() == null ? -1 : current.getPrecipitationProbability();
        if (dayProbability != currentProbability) {
            return dayProbability > currentProbability;
        }
        double daySum = day.getPrecipitationSum() == null ? -1 : day.getPrecipitationSum();
        double currentSum = current.getPrecipitationSum() == null ? -1 : current.getPrecipitationSum();
        return daySum > currentSum;
    }

    /**
     * Round a value to 1 decimal place (half up).
     *
     * @param value Value to round
     * @return Value rounded to 1 decimal place
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static double roundToOneDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(SUMMARY_DECIMAL_PLACES, RoundingMode.HALF_UP).doubleValue();
    }
}
