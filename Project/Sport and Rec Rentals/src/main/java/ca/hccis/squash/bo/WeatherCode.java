package ca.hccis.squash.bo;

import java.util.HashMap;
import java.util.Map;

/**
 * WMO weather interpretation codes used by Open-Meteo ("weather_code") and the
 * text shown for each code on the Weather page. Table from the Open-Meteo
 * documentation (https://open-meteo.com/en/docs, "WMO Weather interpretation
 * codes (WW)").
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public enum WeatherCode {

    CLEAR_SKY(0, "Clear sky"),
    MAINLY_CLEAR(1, "Mainly clear"),
    PARTLY_CLOUDY(2, "Partly cloudy"),
    OVERCAST(3, "Overcast"),
    FOG(45, "Fog"),
    DEPOSITING_RIME_FOG(48, "Depositing rime fog"),
    DRIZZLE_LIGHT(51, "Light drizzle"),
    DRIZZLE_MODERATE(53, "Moderate drizzle"),
    DRIZZLE_DENSE(55, "Dense drizzle"),
    FREEZING_DRIZZLE_LIGHT(56, "Light freezing drizzle"),
    FREEZING_DRIZZLE_DENSE(57, "Dense freezing drizzle"),
    RAIN_SLIGHT(61, "Slight rain"),
    RAIN_MODERATE(63, "Moderate rain"),
    RAIN_HEAVY(65, "Heavy rain"),
    FREEZING_RAIN_LIGHT(66, "Light freezing rain"),
    FREEZING_RAIN_HEAVY(67, "Heavy freezing rain"),
    SNOW_FALL_SLIGHT(71, "Slight snow fall"),
    SNOW_FALL_MODERATE(73, "Moderate snow fall"),
    SNOW_FALL_HEAVY(75, "Heavy snow fall"),
    SNOW_GRAINS(77, "Snow grains"),
    RAIN_SHOWERS_SLIGHT(80, "Slight rain showers"),
    RAIN_SHOWERS_MODERATE(81, "Moderate rain showers"),
    RAIN_SHOWERS_VIOLENT(82, "Violent rain showers"),
    SNOW_SHOWERS_SLIGHT(85, "Slight snow showers"),
    SNOW_SHOWERS_HEAVY(86, "Heavy snow showers"),
    THUNDERSTORM(95, "Thunderstorm"),
    THUNDERSTORM_SLIGHT_HAIL(96, "Thunderstorm with slight hail"),
    THUNDERSTORM_HEAVY_HAIL(99, "Thunderstorm with heavy hail");

    public static final String DESCRIPTION_NOT_AVAILABLE = "Not available";
    public static final String DESCRIPTION_UNKNOWN = "Unknown weather (code %d)";

    //Look up of the enum by its numeric code (built once when the enum is loaded)
    private static final Map<Integer, WeatherCode> CODE_LOOKUP = new HashMap<>();

    static {
        for (WeatherCode weatherCode : values()) {
            CODE_LOOKUP.put(weatherCode.code, weatherCode);
        }
    }

    private final int code;
    private final String description;

    /**
     * Create a weather code with its WMO number and text.
     *
     * @param code        WMO weather code number
     * @param description Text shown for the code
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    WeatherCode(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Find the weather code for a WMO number.
     *
     * @param code WMO weather code number (may be null)
     * @return The matching WeatherCode, or null if the code is null or not in the WMO table
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static WeatherCode findByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_LOOKUP.get(code);
    }

    /**
     * Convert a WMO weather code to the text shown on the page, e.g. 3 gives
     * "Overcast" and 73 gives "Moderate snow fall".
     *
     * @param code WMO weather code number (may be null)
     * @return Text for the code, "Not available" when the code is null or
     * "Unknown weather (code n)" when the code is not in the WMO table
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String describe(Integer code) {
        //No code sent for the day
        if (code == null) {
            return DESCRIPTION_NOT_AVAILABLE;
        }
        WeatherCode weatherCode = findByCode(code);
        //A code that is not in the table (Open-Meteo should not send one, but do not fail)
        if (weatherCode == null) {
            return String.format(DESCRIPTION_UNKNOWN, code);
        }
        return weatherCode.getDescription();
    }
}
