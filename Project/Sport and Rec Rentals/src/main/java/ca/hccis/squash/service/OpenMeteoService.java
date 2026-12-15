package ca.hccis.squash.service;

import ca.hccis.squash.bo.OpenMeteoForecastParser;
import ca.hccis.squash.bo.WeatherForecastBO;
import ca.hccis.squash.entity.WeatherForecast;
import ca.hccis.squash.exception.WeatherForecastException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Gets the daily weather forecast for the facility from the Open-Meteo
 * forecast API (https://open-meteo.com, free, no API key) on the server side
 * with the Java HTTP client, then uses OpenMeteoForecastParser to read the JSON
 * and WeatherForecastBO to calculate the summary.
 * <p>
 * The endpoint is the openmeteo.forecast.url property in application.properties
 * so it can be changed (for example to a local test server) without changing
 * the code. java.net.http.HttpClient is used instead of
 * CisUtilityNetwork.connectToApi because it has time outs and gives the HTTP
 * status and the body of an error response (Open-Meteo sends the reason of a
 * 400 error in the body).
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
@Service
public class OpenMeteoService {

    private static final Logger logger = LoggerFactory.getLogger(OpenMeteoService.class);

    public static final String DEFAULT_FORECAST_URL = "https://api.open-meteo.com/v1/forecast";
    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    public static final int HTTP_OK = 200;

    //Friendly messages (shown on the Weather page)
    public static final String MESSAGE_UNREACHABLE = "The weather service (Open-Meteo) could not be reached. Please try again later.";
    public static final String MESSAGE_HTTP_STATUS = "The weather service (Open-Meteo) returned an error (HTTP status %d). Please try again later.";
    public static final String MESSAGE_INTERRUPTED = "The weather forecast request was interrupted. Please try again.";

    private final String forecastBaseUrl;
    private final HttpClient httpClient;

    /**
     * Create the service with the forecast URL from application.properties and
     * a Java HTTP client (5 second connect time out, follows redirects).
     *
     * @param forecastBaseUrl Value of openmeteo.forecast.url (Open-Meteo forecast endpoint by default)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Autowired
    public OpenMeteoService(@Value("${openmeteo.forecast.url:" + DEFAULT_FORECAST_URL + "}") String forecastBaseUrl) {
        this(forecastBaseUrl, HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build());
    }

    /**
     * Create the service with a forecast URL and an HTTP client (used by the tests).
     *
     * @param forecastBaseUrl Forecast endpoint
     * @param httpClient      HTTP client used to call the endpoint
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public OpenMeteoService(String forecastBaseUrl, HttpClient httpClient) {
        this.forecastBaseUrl = forecastBaseUrl;
        this.httpClient = httpClient;
    }

    public String getForecastBaseUrl() {
        return forecastBaseUrl;
    }

    /**
     * Get the daily forecast for the facility: build the request URL, call
     * Open-Meteo, parse the JSON into the forecast days and calculate the
     * summary. Problems are logged and thrown with a friendly message.
     *
     * @param forecastDays Number of days to forecast (1 to 16)
     * @return Forecast for the facility with the days and the summary
     * @throws WeatherForecastException if Open-Meteo can not be reached, returns an
     *                                  error or the response can not be read
     * @throws IllegalArgumentException if the number of days is not 1 to 16
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public WeatherForecast getDailyForecast(int forecastDays) throws WeatherForecastException {
        //Request URL with the facility location, time zone, number of days and the daily variables
        String requestUrl = WeatherForecastBO.buildForecastUrl(forecastBaseUrl, forecastDays);
        logger.info("Requesting the Open-Meteo daily forecast: {}", requestUrl);

        WeatherForecast forecast;
        try {
            String json = fetchJson(requestUrl);
            forecast = OpenMeteoForecastParser.parseForecast(json);
        } catch (WeatherForecastException e) {
            //Log the technical detail; the page only shows the friendly message
            logger.error("Open-Meteo forecast failed for {}: {} (cause: {})", requestUrl, e.getMessage(),
                    String.valueOf(e.getCause()));
            throw e;
        }

        //Location that was asked for and the summary of the days
        forecast.setLocationName(WeatherForecastBO.FACILITY_NAME);
        forecast.setLatitude(WeatherForecastBO.FACILITY_LATITUDE);
        forecast.setLongitude(WeatherForecastBO.FACILITY_LONGITUDE);
        forecast.setSummary(WeatherForecastBO.calculateSummary(forecast.getDays()));
        logger.info("Open-Meteo forecast loaded: {} days, grid {}, {}", forecast.getDays().size(),
                forecast.getGridLatitude(), forecast.getGridLongitude());
        return forecast;
    }

    /**
     * Send the GET request and return the JSON text of a 200 response.
     *
     * @param requestUrl Full request URL
     * @return Body of the response
     * @throws WeatherForecastException if the server can not be reached, the
     *                                  request is interrupted or the status is not 200
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private String fetchJson(String requestUrl) throws WeatherForecastException {
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(requestUrl))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            //The URL in openmeteo.forecast.url is not a valid http(s) URL
            throw new WeatherForecastException(MESSAGE_UNREACHABLE, e);
        } catch (IOException e) {
            //Connection refused, unknown host, time out, ...
            throw new WeatherForecastException(MESSAGE_UNREACHABLE, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new WeatherForecastException(MESSAGE_INTERRUPTED, e);
        }

        logger.info("Open-Meteo response status: {}", response.statusCode());
        if (response.statusCode() != HTTP_OK) {
            //Open-Meteo sends {"error":true,"reason":"..."} with a 400; show the reason if there is one
            String reason = OpenMeteoForecastParser.findErrorReason(response.body());
            if (reason != null) {
                throw new WeatherForecastException(String.format(OpenMeteoForecastParser.MESSAGE_API_ERROR, reason));
            }
            throw new WeatherForecastException(String.format(MESSAGE_HTTP_STATUS, response.statusCode()));
        }
        return response.body();
    }
}
