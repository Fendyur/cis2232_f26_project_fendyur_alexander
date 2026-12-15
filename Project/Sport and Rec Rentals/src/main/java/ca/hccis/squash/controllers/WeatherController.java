package ca.hccis.squash.controllers;

import ca.hccis.squash.bo.WeatherForecastBO;
import ca.hccis.squash.entity.WeatherForecast;
import ca.hccis.squash.entity.WeatherForecastForm;
import ca.hccis.squash.exception.WeatherForecastException;
import ca.hccis.squash.service.OpenMeteoService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller for the Weather page (main menu > Weather, Open-Meteo API
 * assignment). Shows the daily forecast for the facility from the Open-Meteo
 * API (called from Java by OpenMeteoService). The user enters the number of
 * days (1 to 16, 7 by default); the form is submitted with GET so
 * /weather?forecastDays=10 can be bookmarked.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
@Controller
@RequestMapping("/weather")
public class WeatherController {

    private static final Logger logger = LoggerFactory.getLogger(WeatherController.class);

    public static final String VIEW_FORECAST = "weather/forecast";
    public static final String MESSAGE_UNEXPECTED_ERROR = "The weather forecast could not be shown because of an unexpected error. Please try again later.";

    private final OpenMeteoService openMeteoService;

    /**
     * Constructor injection of the Open-Meteo service.
     *
     * @param openMeteoService Service that gets the forecast from Open-Meteo
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Autowired
    public WeatherController(OpenMeteoService openMeteoService) {
        this.openMeteoService = openMeteoService;
    }

    /**
     * Show the Weather page: the number of days form and, when the number of
     * days is valid, the forecast (summary and daily table) from Open-Meteo.
     * With no input the default of 7 days is used. Validation errors are shown
     * under the field and Open-Meteo is not called; an Open-Meteo problem shows
     * a friendly message instead of the forecast.
     *
     * @param weatherForm   Number of days entered (validated with @Valid)
     * @param bindingResult Validation errors of the form
     * @param model         Model for the view
     * @return Weather forecast view
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @GetMapping("")
    public String showForecast(@Valid @ModelAttribute("weatherForm") WeatherForecastForm weatherForm,
                               BindingResult bindingResult, Model model) {

        //Fixed facility location shown above the form
        model.addAttribute("locationName", WeatherForecastBO.FACILITY_NAME);
        model.addAttribute("latitude", WeatherForecastBO.FACILITY_LATITUDE);
        model.addAttribute("longitude", WeatherForecastBO.FACILITY_LONGITUDE);
        model.addAttribute("timezone", WeatherForecastBO.FACILITY_TIMEZONE);
        model.addAttribute("minForecastDays", WeatherForecastBO.MIN_FORECAST_DAYS);
        model.addAttribute("maxForecastDays", WeatherForecastBO.MAX_FORECAST_DAYS);

        //Invalid number of days: show the field error and do not call the API
        if (bindingResult.hasErrors()) {
            logger.info("Weather forecast days validation errors: {}", bindingResult.getErrorCount());
            return VIEW_FORECAST;
        }

        try {
            WeatherForecast forecast = openMeteoService.getDailyForecast(weatherForm.getForecastDays());
            model.addAttribute("forecast", forecast);
        } catch (WeatherForecastException e) {
            //Already logged by the service; show the friendly message only
            model.addAttribute("weatherError", e.getMessage());
        } catch (RuntimeException e) {
            //Anything unexpected: log it with the stack trace but do not show it on the page
            logger.error("Unexpected error showing the weather forecast", e);
            model.addAttribute("weatherError", MESSAGE_UNEXPECTED_ERROR);
        }
        return VIEW_FORECAST;
    }
}
