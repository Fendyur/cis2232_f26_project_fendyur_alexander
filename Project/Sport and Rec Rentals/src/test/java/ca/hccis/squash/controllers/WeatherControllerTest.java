package ca.hccis.squash.controllers;

import ca.hccis.squash.bo.OpenMeteoForecastParser;
import ca.hccis.squash.bo.OpenMeteoSampleJson;
import ca.hccis.squash.bo.WeatherForecastBO;
import ca.hccis.squash.entity.WeatherForecast;
import ca.hccis.squash.exception.WeatherForecastException;
import ca.hccis.squash.service.OpenMeteoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Unit tests for the Weather page controller. MockMvc is set up stand alone
 * (with the real Bean Validation validator) and the Open-Meteo service is a
 * Mockito mock, so no network, database or view rendering is needed.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
class WeatherControllerTest {

    private OpenMeteoService openMeteoService;
    private MockMvc mockMvc;

    /**
     * Create the mocked service and MockMvc before each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @BeforeEach
    void setUp() {
        openMeteoService = mock(OpenMeteoService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new WeatherController(openMeteoService)).build();
    }

    /**
     * Build the forecast of the 7 day sample with its summary.
     *
     * @return Forecast
     * @throws WeatherForecastException if the sample can not be parsed
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private WeatherForecast buildSampleForecast() throws WeatherForecastException {
        WeatherForecast forecast = OpenMeteoForecastParser.parseForecast(
                OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_7_DAYS));
        forecast.setSummary(WeatherForecastBO.calculateSummary(forecast.getDays()));
        return forecast;
    }

    /**
     * GET /weather with no input uses 7 days and shows the forecast.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("GET /weather: default 7 days, forecast in the model")
    void showForecastDefaultSevenDays() throws Exception {
        WeatherForecast forecast = buildSampleForecast();
        when(openMeteoService.getDailyForecast(7)).thenReturn(forecast);

        mockMvc.perform(get("/weather"))
                .andExpect(status().isOk())
                .andExpect(view().name(WeatherController.VIEW_FORECAST))
                .andExpect(model().attribute("forecast", forecast))
                .andExpect(model().attributeDoesNotExist("weatherError"))
                .andExpect(model().attribute("locationName", WeatherForecastBO.FACILITY_NAME));
        verify(openMeteoService).getDailyForecast(7);
    }

    /**
     * GET /weather?forecastDays=16 asks for 16 days.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("GET /weather?forecastDays=16: asks the service for 16 days")
    void showForecastSixteenDays() throws Exception {
        when(openMeteoService.getDailyForecast(16)).thenReturn(buildSampleForecast());

        mockMvc.perform(get("/weather").param("forecastDays", "16"))
                .andExpect(status().isOk())
                .andExpect(model().hasNoErrors());
        verify(openMeteoService).getDailyForecast(16);
    }

    /**
     * 0, 17, empty and text give a field error and the API is not called.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("GET /weather with 0, 17, empty or text: field error, API not called")
    void showForecastInvalidDays() throws Exception {
        for (String days : new String[]{"0", "17", "", "abc"}) {
            mockMvc.perform(get("/weather").param("forecastDays", days))
                    .andExpect(status().isOk())
                    .andExpect(view().name(WeatherController.VIEW_FORECAST))
                    .andExpect(model().attributeHasFieldErrors("weatherForm", "forecastDays"))
                    .andExpect(model().attributeDoesNotExist("forecast"));
        }
        verify(openMeteoService, never()).getDailyForecast(anyInt());
    }

    /**
     * An Open-Meteo problem shows the friendly message and no forecast.
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Open-Meteo problem: friendly message, no forecast")
    void showForecastServiceError() throws Exception {
        when(openMeteoService.getDailyForecast(7))
                .thenThrow(new WeatherForecastException(OpenMeteoService.MESSAGE_UNREACHABLE));

        mockMvc.perform(get("/weather"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("weatherError", OpenMeteoService.MESSAGE_UNREACHABLE))
                .andExpect(model().attributeDoesNotExist("forecast"));
    }

    /**
     * An unexpected runtime error shows the general message (no stack trace).
     *
     * @throws Exception if the request fails
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Unexpected error: general friendly message")
    void showForecastUnexpectedError() throws Exception {
        when(openMeteoService.getDailyForecast(7)).thenThrow(new IllegalStateException("boom"));

        mockMvc.perform(get("/weather"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("weatherError", WeatherController.MESSAGE_UNEXPECTED_ERROR));
    }
}
