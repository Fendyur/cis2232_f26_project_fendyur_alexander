package ca.hccis.squash.bo;

import ca.hccis.squash.entity.DailyForecast;
import ca.hccis.squash.entity.WeatherForecast;
import ca.hccis.squash.exception.WeatherForecastException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the JSON returned by the Open-Meteo forecast API (org.json) and builds
 * a WeatherForecast. The response looks like:
 * <pre>
 * {"latitude":46.38,"longitude":-63.78,"elevation":22.0,"timezone":"America/New_York",
 *  "timezone_abbreviation":"EST",
 *  "daily_units":{"time":"iso8601","temperature_2m_max":"°C","precipitation_sum":"mm",...},
 *  "daily":{"time":["2026-12-16","2026-12-17",...],
 *           "weather_code":[3,71,...],"temperature_2m_max":[1.2,-0.4,...],...}}
 * </pre>
 * The "daily" object holds parallel arrays: index i of every array is day i
 * (the date is time[i]). The "time" array decides the number of days. A JSON
 * null, a missing array or an array that is shorter than "time" gives a null
 * value for that day instead of an error. An error response
 * ({"error":true,"reason":"..."}), JSON that can not be read or a response
 * without daily data throws a WeatherForecastException with a friendly message.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class OpenMeteoForecastParser {

    private static final Logger logger = LoggerFactory.getLogger(OpenMeteoForecastParser.class);

    //Top level fields of the response
    public static final String FIELD_ERROR = "error";
    public static final String FIELD_REASON = "reason";
    public static final String FIELD_LATITUDE = "latitude";
    public static final String FIELD_LONGITUDE = "longitude";
    public static final String FIELD_ELEVATION = "elevation";
    public static final String FIELD_TIMEZONE = "timezone";
    public static final String FIELD_TIMEZONE_ABBREVIATION = "timezone_abbreviation";
    public static final String FIELD_DAILY = "daily";
    public static final String FIELD_DAILY_UNITS = "daily_units";
    public static final String FIELD_TIME = "time";

    //Units used when daily_units does not include a unit (Open-Meteo defaults)
    public static final String DEFAULT_TEMPERATURE_UNIT = "°C";
    public static final String DEFAULT_PROBABILITY_UNIT = "%";
    public static final String DEFAULT_PRECIPITATION_UNIT = "mm";
    public static final String DEFAULT_WIND_SPEED_UNIT = "km/h";

    //Friendly messages (shown on the Weather page)
    public static final String MESSAGE_EMPTY = "The weather service (Open-Meteo) sent an empty response. Please try again later.";
    public static final String MESSAGE_MALFORMED = "The weather service (Open-Meteo) sent a response that could not be read. Please try again later.";
    public static final String MESSAGE_API_ERROR = "The weather service (Open-Meteo) could not provide a forecast: %s";
    public static final String MESSAGE_NO_DAILY = "The weather service (Open-Meteo) response did not include a daily forecast.";
    public static final String MESSAGE_NO_DAYS = "The weather service (Open-Meteo) response did not include any forecast days.";
    public static final String REASON_NOT_GIVEN = "no reason was given";

    /**
     * Parse an Open-Meteo forecast response into a WeatherForecast with one
     * DailyForecast for each date in daily.time. The location name, requested
     * location and summary are not set here (see OpenMeteoService).
     *
     * @param json JSON text returned by Open-Meteo
     * @return Forecast with the grid point, time zone, units and days
     * @throws WeatherForecastException if the response is empty, not JSON, an
     *                                  Open-Meteo error or has no daily data
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static WeatherForecast parseForecast(String json) throws WeatherForecastException {
        if (json == null || json.isBlank()) {
            throw new WeatherForecastException(MESSAGE_EMPTY);
        }

        //Read the text as a JSON object
        JSONObject root;
        try {
            root = new JSONObject(json);
        } catch (JSONException e) {
            throw new WeatherForecastException(MESSAGE_MALFORMED, e);
        }

        //Open-Meteo error response, e.g. {"error":true,"reason":"Forecast days is invalid..."}
        if (root.optBoolean(FIELD_ERROR, false)) {
            throw new WeatherForecastException(String.format(MESSAGE_API_ERROR, readReason(root)));
        }

        //Nested daily object with the parallel arrays; "time" gives the dates
        JSONObject daily = root.optJSONObject(FIELD_DAILY);
        if (daily == null) {
            throw new WeatherForecastException(MESSAGE_NO_DAILY);
        }
        JSONArray times = daily.optJSONArray(FIELD_TIME);
        if (times == null || times.length() == 0) {
            throw new WeatherForecastException(MESSAGE_NO_DAYS);
        }

        WeatherForecast forecast = new WeatherForecast();

        //Grid point and time zone Open-Meteo used for the location
        forecast.setGridLatitude(readDouble(root, FIELD_LATITUDE));
        forecast.setGridLongitude(readDouble(root, FIELD_LONGITUDE));
        forecast.setElevation(readDouble(root, FIELD_ELEVATION));
        forecast.setTimezone(root.optString(FIELD_TIMEZONE, WeatherForecastBO.FACILITY_TIMEZONE));
        forecast.setTimezoneAbbreviation(root.optString(FIELD_TIMEZONE_ABBREVIATION, ""));

        //Units from the nested daily_units object (defaults if missing)
        JSONObject dailyUnits = root.optJSONObject(FIELD_DAILY_UNITS);
        forecast.setTemperatureUnit(readUnit(dailyUnits, WeatherForecastBO.DAILY_TEMPERATURE_MAX, DEFAULT_TEMPERATURE_UNIT));
        forecast.setPrecipitationProbabilityUnit(readUnit(dailyUnits,
                WeatherForecastBO.DAILY_PRECIPITATION_PROBABILITY_MAX, DEFAULT_PROBABILITY_UNIT));
        forecast.setPrecipitationUnit(readUnit(dailyUnits, WeatherForecastBO.DAILY_PRECIPITATION_SUM,
                DEFAULT_PRECIPITATION_UNIT));
        forecast.setWindSpeedUnit(readUnit(dailyUnits, WeatherForecastBO.DAILY_WIND_SPEED_MAX, DEFAULT_WIND_SPEED_UNIT));

        //The parallel arrays (null if missing; a warning is logged if a length does not match "time")
        int dayCount = times.length();
        JSONArray weatherCodes = readDailyArray(daily, WeatherForecastBO.DAILY_WEATHER_CODE, dayCount);
        JSONArray maxTemps = readDailyArray(daily, WeatherForecastBO.DAILY_TEMPERATURE_MAX, dayCount);
        JSONArray minTemps = readDailyArray(daily, WeatherForecastBO.DAILY_TEMPERATURE_MIN, dayCount);
        JSONArray probabilities = readDailyArray(daily, WeatherForecastBO.DAILY_PRECIPITATION_PROBABILITY_MAX, dayCount);
        JSONArray precipitationSums = readDailyArray(daily, WeatherForecastBO.DAILY_PRECIPITATION_SUM, dayCount);
        JSONArray sunrises = readDailyArray(daily, WeatherForecastBO.DAILY_SUNRISE, dayCount);
        JSONArray sunsets = readDailyArray(daily, WeatherForecastBO.DAILY_SUNSET, dayCount);
        JSONArray windSpeeds = readDailyArray(daily, WeatherForecastBO.DAILY_WIND_SPEED_MAX, dayCount);

        //Walk the arrays by index: index i of every array is the day time[i]
        List<DailyForecast> days = new ArrayList<>();
        for (int i = 0; i < dayCount; i++) {
            LocalDate date = readDate(times, i);
            if (date == null) {
                //Without a date the values can not be shown, skip the day
                logger.warn("Open-Meteo daily.time[{}] is not a date ({}), the day is skipped", i, times.opt(i));
                continue;
            }

            DailyForecast day = new DailyForecast();
            day.setDate(date);
            day.setDateText(WeatherForecastBO.formatDate(date));

            //Weather code and its text
            Integer weatherCode = readInteger(weatherCodes, i);
            day.setWeatherCode(weatherCode);
            day.setWeatherDescription(WeatherCode.describe(weatherCode));

            //Temperatures, precipitation and wind
            day.setMaxTemp(readDouble(maxTemps, i));
            day.setMinTemp(readDouble(minTemps, i));
            day.setPrecipitationProbability(readInteger(probabilities, i));
            day.setPrecipitationSum(readDouble(precipitationSums, i));
            day.setWindSpeedMax(readDouble(windSpeeds, i));

            //Sunrise and sunset: ISO date-time (e.g. 2026-12-16T07:58) to the time and "7:58 AM"
            LocalDateTime sunrise = readDateTime(sunrises, i);
            day.setSunrise(sunrise == null ? null : sunrise.toLocalTime());
            day.setSunriseText(WeatherForecastBO.formatTime(sunrise));
            LocalDateTime sunset = readDateTime(sunsets, i);
            day.setSunset(sunset == null ? null : sunset.toLocalTime());
            day.setSunsetText(WeatherForecastBO.formatTime(sunset));

            days.add(day);
        }

        if (days.isEmpty()) {
            throw new WeatherForecastException(MESSAGE_NO_DAYS);
        }
        forecast.setDays(days);
        return forecast;
    }

    /**
     * Get the reason of an Open-Meteo error response from text that may not be
     * JSON (for example the body of a 400 Bad Request response).
     *
     * @param json Response text (may be null or not JSON)
     * @return The reason if the text is an Open-Meteo error ("error": true), otherwise null
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String findErrorReason(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JSONObject root = new JSONObject(json);
            return root.optBoolean(FIELD_ERROR, false) ? readReason(root) : null;
        } catch (JSONException e) {
            //Not JSON, so not an Open-Meteo error response
            return null;
        }
    }

    /**
     * Read the "reason" of an Open-Meteo error response.
     *
     * @param root Error response
     * @return The reason, or "no reason was given" if there is none
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static String readReason(JSONObject root) {
        String reason = root.optString(FIELD_REASON, "").trim();
        return reason.isEmpty() ? REASON_NOT_GIVEN : reason;
    }

    /**
     * Get one of the parallel arrays from the daily object and log a warning
     * if it is missing or its length is not the same as the time array.
     *
     * @param daily         The daily object
     * @param variable      Name of the array (e.g. temperature_2m_max)
     * @param expectedCount Number of days (length of the time array)
     * @return The array, or null if it is missing or not an array
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static JSONArray readDailyArray(JSONObject daily, String variable, int expectedCount) {
        JSONArray values = daily.optJSONArray(variable);
        if (values == null) {
            logger.warn("Open-Meteo daily.{} is missing, the values are shown as not available", variable);
        } else if (values.length() != expectedCount) {
            logger.warn("Open-Meteo daily.{} has {} values for {} days, missing values are shown as not available",
                    variable, values.length(), expectedCount);
        }
        return values;
    }

    /**
     * Read a unit from the daily_units object.
     *
     * @param dailyUnits  The daily_units object (may be null)
     * @param variable    Name of the daily variable (e.g. temperature_2m_max)
     * @param defaultUnit Unit to use if it is missing
     * @return The unit
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static String readUnit(JSONObject dailyUnits, String variable, String defaultUnit) {
        if (dailyUnits == null) {
            return defaultUnit;
        }
        String unit = dailyUnits.optString(variable, "").trim();
        return unit.isEmpty() ? defaultUnit : unit;
    }

    /**
     * Read a number from a top level field.
     *
     * @param object JSON object
     * @param field  Field name
     * @return The number, or null if the field is missing, null or not a number
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static Double readDouble(JSONObject object, String field) {
        if (!object.has(field) || object.isNull(field)) {
            return null;
        }
        return toDouble(object.opt(field));
    }

    /**
     * Read the number at an index of a daily array.
     *
     * @param values Daily array (may be null)
     * @param index  Index of the day
     * @return The number, or null if the array is missing, too short, the value is null or not a number
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static Double readDouble(JSONArray values, int index) {
        if (values == null || index >= values.length() || values.isNull(index)) {
            return null;
        }
        return toDouble(values.opt(index));
    }

    /**
     * Read the whole number at an index of a daily array (rounded if it has decimals).
     *
     * @param values Daily array (may be null)
     * @param index  Index of the day
     * @return The whole number, or null if there is no value
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static Integer readInteger(JSONArray values, int index) {
        Double value = readDouble(values, index);
        return value == null ? null : (int) Math.round(value);
    }

    /**
     * Convert a JSON value to a number. A number written as text (e.g. "2.5")
     * is accepted; anything else gives null.
     *
     * @param value JSON value
     * @return The number, or null if it is not a finite number
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static Double toDouble(Object value) {
        double number;
        if (value instanceof Number numberValue) {
            number = numberValue.doubleValue();
        } else if (value instanceof String text) {
            try {
                number = Double.parseDouble(text.trim());
            } catch (NumberFormatException e) {
                logger.warn("Open-Meteo value '{}' is not a number, it is shown as not available", text);
                return null;
            }
        } else {
            return null;
        }
        //NaN or infinity can not be shown
        return Double.isFinite(number) ? number : null;
    }

    /**
     * Read the date (yyyy-mm-dd) at an index of the time array.
     *
     * @param times The time array
     * @param index Index of the day
     * @return The date, or null if it is missing or not a date
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static LocalDate readDate(JSONArray times, int index) {
        String text = times.optString(index, "").trim();
        if (text.isEmpty() || times.isNull(index)) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Read the ISO date-time (e.g. 2026-12-16T07:58) at an index of a daily array.
     *
     * @param values Daily array (may be null)
     * @param index  Index of the day
     * @return The date-time, or null if it is missing or not a date-time
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private static LocalDateTime readDateTime(JSONArray values, int index) {
        if (values == null || index >= values.length() || values.isNull(index)) {
            return null;
        }
        String text = values.optString(index, "").trim();
        try {
            return LocalDateTime.parse(text);
        } catch (DateTimeParseException e) {
            logger.warn("Open-Meteo value '{}' is not a date-time, it is shown as not available", text);
            return null;
        }
    }
}
