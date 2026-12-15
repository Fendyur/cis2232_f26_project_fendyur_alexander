package ca.hccis.squash.entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Daily weather forecast for the facility built from an Open-Meteo forecast
 * response: the location that was asked for, the grid point Open-Meteo used
 * (latitude, longitude, elevation and time zone from the top level of the
 * JSON), the units from "daily_units", one DailyForecast for each day and the
 * summary of the days.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class WeatherForecast {

    //Location that was asked for (the facility)
    private String locationName;
    private double latitude;
    private double longitude;

    //Grid point and time zone returned by Open-Meteo (null if not in the response)
    private Double gridLatitude;
    private Double gridLongitude;
    private Double elevation;
    private String timezone;
    private String timezoneAbbreviation;

    //Units from daily_units (defaults are used if a unit is missing)
    private String temperatureUnit;
    private String precipitationProbabilityUnit;
    private String precipitationUnit;
    private String windSpeedUnit;

    //One entry for each day of the forecast, in date order
    private List<DailyForecast> days = new ArrayList<>();

    //Summary of the days (warmest, coldest, wettest, ...)
    private ForecastSummary summary;

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public Double getGridLatitude() {
        return gridLatitude;
    }

    public void setGridLatitude(Double gridLatitude) {
        this.gridLatitude = gridLatitude;
    }

    public Double getGridLongitude() {
        return gridLongitude;
    }

    public void setGridLongitude(Double gridLongitude) {
        this.gridLongitude = gridLongitude;
    }

    public Double getElevation() {
        return elevation;
    }

    public void setElevation(Double elevation) {
        this.elevation = elevation;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public String getTimezoneAbbreviation() {
        return timezoneAbbreviation;
    }

    public void setTimezoneAbbreviation(String timezoneAbbreviation) {
        this.timezoneAbbreviation = timezoneAbbreviation;
    }

    public String getTemperatureUnit() {
        return temperatureUnit;
    }

    public void setTemperatureUnit(String temperatureUnit) {
        this.temperatureUnit = temperatureUnit;
    }

    public String getPrecipitationProbabilityUnit() {
        return precipitationProbabilityUnit;
    }

    public void setPrecipitationProbabilityUnit(String precipitationProbabilityUnit) {
        this.precipitationProbabilityUnit = precipitationProbabilityUnit;
    }

    public String getPrecipitationUnit() {
        return precipitationUnit;
    }

    public void setPrecipitationUnit(String precipitationUnit) {
        this.precipitationUnit = precipitationUnit;
    }

    public String getWindSpeedUnit() {
        return windSpeedUnit;
    }

    public void setWindSpeedUnit(String windSpeedUnit) {
        this.windSpeedUnit = windSpeedUnit;
    }

    public List<DailyForecast> getDays() {
        return days;
    }

    public void setDays(List<DailyForecast> days) {
        this.days = days;
    }

    public ForecastSummary getSummary() {
        return summary;
    }

    public void setSummary(ForecastSummary summary) {
        this.summary = summary;
    }

    @Override
    public String toString() {
        return "WeatherForecast{" + "locationName='" + locationName + '\'' + ", latitude=" + latitude
                + ", longitude=" + longitude + ", gridLatitude=" + gridLatitude + ", gridLongitude=" + gridLongitude
                + ", elevation=" + elevation + ", timezone='" + timezone + '\'' + ", days=" + days.size()
                + ", summary=" + summary + '}';
    }
}
