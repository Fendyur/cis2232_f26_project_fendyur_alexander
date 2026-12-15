package ca.hccis.squash.entity;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * One day of the Open-Meteo daily weather forecast for the facility. The
 * values come from the parallel arrays in the "daily" object of the Open-Meteo
 * response (the value at the same index of every array belongs to the same
 * day). A value is null when Open-Meteo did not send it (JSON null, a missing
 * array or an array that is shorter than the "time" array).
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class DailyForecast {

    //Date of the forecast day and the date formatted for the page (e.g. "Wed Dec 16")
    private LocalDate date;
    private String dateText;

    //WMO weather code and its text (e.g. 3 = "Overcast")
    private Integer weatherCode;
    private String weatherDescription;

    //Temperatures (unit from daily_units, normally °C)
    private Double maxTemp;
    private Double minTemp;

    //Precipitation: maximum chance (%) and total (normally mm)
    private Integer precipitationProbability;
    private Double precipitationSum;

    //Sunrise and sunset (local time of the facility) and formatted for the page (e.g. "7:58 AM")
    private LocalTime sunrise;
    private String sunriseText;
    private LocalTime sunset;
    private String sunsetText;

    //Maximum wind speed at 10 m (normally km/h)
    private Double windSpeedMax;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getDateText() {
        return dateText;
    }

    public void setDateText(String dateText) {
        this.dateText = dateText;
    }

    public Integer getWeatherCode() {
        return weatherCode;
    }

    public void setWeatherCode(Integer weatherCode) {
        this.weatherCode = weatherCode;
    }

    public String getWeatherDescription() {
        return weatherDescription;
    }

    public void setWeatherDescription(String weatherDescription) {
        this.weatherDescription = weatherDescription;
    }

    public Double getMaxTemp() {
        return maxTemp;
    }

    public void setMaxTemp(Double maxTemp) {
        this.maxTemp = maxTemp;
    }

    public Double getMinTemp() {
        return minTemp;
    }

    public void setMinTemp(Double minTemp) {
        this.minTemp = minTemp;
    }

    public Integer getPrecipitationProbability() {
        return precipitationProbability;
    }

    public void setPrecipitationProbability(Integer precipitationProbability) {
        this.precipitationProbability = precipitationProbability;
    }

    public Double getPrecipitationSum() {
        return precipitationSum;
    }

    public void setPrecipitationSum(Double precipitationSum) {
        this.precipitationSum = precipitationSum;
    }

    public LocalTime getSunrise() {
        return sunrise;
    }

    public void setSunrise(LocalTime sunrise) {
        this.sunrise = sunrise;
    }

    public String getSunriseText() {
        return sunriseText;
    }

    public void setSunriseText(String sunriseText) {
        this.sunriseText = sunriseText;
    }

    public LocalTime getSunset() {
        return sunset;
    }

    public void setSunset(LocalTime sunset) {
        this.sunset = sunset;
    }

    public String getSunsetText() {
        return sunsetText;
    }

    public void setSunsetText(String sunsetText) {
        this.sunsetText = sunsetText;
    }

    public Double getWindSpeedMax() {
        return windSpeedMax;
    }

    public void setWindSpeedMax(Double windSpeedMax) {
        this.windSpeedMax = windSpeedMax;
    }

    @Override
    public String toString() {
        return "DailyForecast{" + "date=" + date + ", weatherCode=" + weatherCode
                + ", weatherDescription='" + weatherDescription + '\'' + ", maxTemp=" + maxTemp
                + ", minTemp=" + minTemp + ", precipitationProbability=" + precipitationProbability
                + ", precipitationSum=" + precipitationSum + ", sunrise=" + sunrise + ", sunset=" + sunset
                + ", windSpeedMax=" + windSpeedMax + '}';
    }
}
