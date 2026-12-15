package ca.hccis.squash.entity;

import ca.hccis.squash.bo.WeatherForecastBO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Input of the Weather page: the number of days to forecast (1 to 16, the
 * most Open-Meteo allows). The Jakarta Bean Validation annotations are checked
 * by Spring (@Valid) when the form is submitted and the messages are shown
 * under the field. Integer is used so an empty field can be detected.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class WeatherForecastForm {

    @NotNull(message = "Number of days is required")
    @Min(value = WeatherForecastBO.MIN_FORECAST_DAYS,
            message = "Number of days must be between " + WeatherForecastBO.MIN_FORECAST_DAYS
                    + " and " + WeatherForecastBO.MAX_FORECAST_DAYS)
    @Max(value = WeatherForecastBO.MAX_FORECAST_DAYS,
            message = "Number of days must be between " + WeatherForecastBO.MIN_FORECAST_DAYS
                    + " and " + WeatherForecastBO.MAX_FORECAST_DAYS)
    private Integer forecastDays = WeatherForecastBO.DEFAULT_FORECAST_DAYS;

    public Integer getForecastDays() {
        return forecastDays;
    }

    public void setForecastDays(Integer forecastDays) {
        this.forecastDays = forecastDays;
    }

    @Override
    public String toString() {
        return "WeatherForecastForm{" + "forecastDays=" + forecastDays + '}';
    }
}
