package ca.hccis.squash.service;

import ca.hccis.squash.bo.OpenMeteoSampleJson;
import ca.hccis.squash.entity.WeatherForecast;
import ca.hccis.squash.exception.WeatherForecastException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for OpenMeteoService. Instead of the real Open-Meteo API a small HTTP
 * server from the JDK runs on this computer (127.0.0.1, random port) and sends
 * back the saved sample responses, so the real Java request / parse path is
 * tested without the internet.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
class OpenMeteoServiceTest {

    private static final String FORECAST_PATH = "/v1/forecast";

    private HttpServer server;
    private String baseUrl;

    //What the test server sends back and the query it received
    private int responseStatus;
    private String responseBody;
    private final AtomicReference<String> receivedQuery = new AtomicReference<>();

    /**
     * Start the local test server before each test.
     *
     * @throws IOException if the server can not be started
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(FORECAST_PATH, exchange -> {
            receivedQuery.set(exchange.getRequestURI().getRawQuery());
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(responseStatus, body.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(body);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + FORECAST_PATH;
    }

    /**
     * Stop the local test server after each test.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    /**
     * A 200 response with the 7 day sample gives the forecast with the facility
     * location and the summary, and the request had the right query.
     *
     * @throws WeatherForecastException if the forecast can not be loaded (test fails)
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("200 response: request query, parsed days, location and summary")
    void getDailyForecastSuccess() throws WeatherForecastException {
        responseStatus = 200;
        responseBody = OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_7_DAYS);

        WeatherForecast forecast = new OpenMeteoService(baseUrl).getDailyForecast(7);

        assertEquals("latitude=46.3912&longitude=-63.7887&timezone=America%2FNew_York&forecast_days=7"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,"
                + "precipitation_sum,sunrise,sunset,wind_speed_10m_max", receivedQuery.get());
        assertEquals(7, forecast.getDays().size());
        assertEquals("Sport and Rec Rentals facility", forecast.getLocationName());
        assertEquals(46.3912, forecast.getLatitude());
        assertEquals(-63.7887, forecast.getLongitude());
        assertEquals(LocalDate.of(2026, 12, 19), forecast.getSummary().getWarmestDay().getDate());
        assertEquals(4, forecast.getSummary().getRainyDayCount());
    }

    /**
     * A 400 response with an Open-Meteo error body shows the reason.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("400 Open-Meteo error: friendly message with the reason")
    void getDailyForecastApiError() {
        responseStatus = 400;
        responseBody = OpenMeteoSampleJson.read(OpenMeteoSampleJson.SAMPLE_ERROR);

        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> new OpenMeteoService(baseUrl).getDailyForecast(7));

        assertTrue(exception.getMessage().contains("Allowed range 0 to 16"));
    }

    /**
     * A status other than 200 without an Open-Meteo error body shows the status.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("500 response that is not JSON: friendly message with the HTTP status")
    void getDailyForecastHttpError() {
        responseStatus = 500;
        responseBody = "Internal Server Error";

        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> new OpenMeteoService(baseUrl).getDailyForecast(3));

        assertEquals(String.format(OpenMeteoService.MESSAGE_HTTP_STATUS, 500), exception.getMessage());
    }

    /**
     * A 200 response that is not JSON gives the malformed response message.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("200 response that is not JSON: friendly message")
    void getDailyForecastMalformedJson() {
        responseStatus = 200;
        responseBody = "{\"daily\": [unfinished";

        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> new OpenMeteoService(baseUrl).getDailyForecast(7));

        assertTrue(exception.getMessage().contains("could not be read"));
    }

    /**
     * A server that is not running gives the "could not be reached" message.
     *
     * @throws IOException if a free port can not be found
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("API not reachable (closed port): friendly message")
    void getDailyForecastUnreachable() throws IOException {
        //Find a port with nothing listening on it
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            closedPort = socket.getLocalPort();
        }
        OpenMeteoService service = new OpenMeteoService("http://127.0.0.1:" + closedPort + FORECAST_PATH);

        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> service.getDailyForecast(7));

        assertEquals(OpenMeteoService.MESSAGE_UNREACHABLE, exception.getMessage());
    }

    /**
     * A URL that is not http(s) gives the "could not be reached" message, not a crash.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    @Test
    @DisplayName("Bad openmeteo.forecast.url: friendly message")
    void getDailyForecastBadUrl() {
        WeatherForecastException exception = assertThrows(WeatherForecastException.class,
                () -> new OpenMeteoService("ftp://example.com/forecast").getDailyForecast(7));

        assertEquals(OpenMeteoService.MESSAGE_UNREACHABLE, exception.getMessage());
    }
}
