package ca.hccis.squash.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI (Swagger) configuration for springdoc (sprint 4). Sets the title of
 * the api docs and adds a bearer JWT security scheme so the Google ID token
 * can be entered with the Authorize button in Swagger UI for the secured
 * services.
 * <p>
 * Swagger UI: /swagger-ui/index.html (or /swagger-ui.html), api docs: /v3/api-docs
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 09/12/2026
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME_BEARER = "bearerAuth";
    public static final String API_TITLE = "Sport and Rec Rentals API";
    public static final String API_VERSION = "v1";

    /**
     * Create the OpenAPI definition with the title, description and the bearer
     * JWT security scheme.
     *
     * @return OpenAPI definition used by springdoc
     * @author Alexander Fendyur
     * @author Claude (AI)
     * @since 09/12/2026
     */
    @Bean
    public OpenAPI sportAndRecRentalsOpenApi() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Google ID token (e.g. the id_token from the Google OAuth 2.0 Playground "
                        + "with the 'openid email' scopes)");

        return new OpenAPI()
                .info(new Info()
                        .title(API_TITLE)
                        .version(API_VERSION)
                        .description("REST services for the Sport and Rec Rentals bookings. "
                                + "The /apisecure services need a Google ID token (Bearer)."))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_BEARER, bearerScheme));
    }
}
