package ca.hccis.squash.bo;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Reads the saved Open-Meteo sample responses in src/test/resources/openmeteo
 * so the Open-Meteo tests do not need the network.
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public final class OpenMeteoSampleJson {

    //Realistic 7 day forecast (Dec 16 to Dec 22 2026) for the facility
    public static final String SAMPLE_7_DAYS = "forecast_7_days.json";
    //3 days with JSON nulls, short and missing arrays and values that are not numbers
    public static final String SAMPLE_WITH_NULLS = "forecast_with_nulls.json";
    //Open-Meteo error response ("error": true with a "reason")
    public static final String SAMPLE_ERROR = "forecast_error.json";

    private static final String FOLDER = "/openmeteo/";

    /**
     * Utility class, no objects.
     *
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    private OpenMeteoSampleJson() {
    }

    /**
     * Read a sample response from the test resources.
     *
     * @param fileName File name in src/test/resources/openmeteo
     * @return JSON text of the file
     * @throws UncheckedIOException if the file can not be read
     * @throws IllegalArgumentException if the file does not exist
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 16/12/2026
     */
    public static String read(String fileName) {
        try (InputStream inputStream = OpenMeteoSampleJson.class.getResourceAsStream(FOLDER + fileName)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("Sample file not found: " + fileName);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
