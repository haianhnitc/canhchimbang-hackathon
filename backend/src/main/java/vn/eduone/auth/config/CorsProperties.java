package vn.eduone.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * CORS configuration backed by application.properties or environment variables.
 * Allows flexible origin + method configuration without code changes.
 */
@Component
@ConfigurationProperties(prefix = "cors")
@Getter
@Setter
public class CorsProperties {

    /**
     * Comma-separated list of allowed origins. Defaults to localhost dev ports
     * + production domains. Empty list is treated as no restriction (/**).
     *
     * Examples:
     *  - "http://localhost:3000,http://localhost:5173"
     *  - "https://eduone.events.net.vn"
     *  - "*" — not recommended; use specific origins instead.
     */
    private String allowedOrigins = "http://localhost:3000,http://localhost:5173,https://eduone.events.net.vn,https://eduone-dev.events.net.vn";

    /**
     * Comma-separated list of allowed HTTP methods. Defaults to common REST verbs.
     */
    private String allowedMethods = "GET,POST,PUT,PATCH,DELETE,OPTIONS";

    /**
     * Comma-separated list of allowed request headers. "Authorization" and
     * "Content-Type" are usually sufficient; add others if needed.
     */
    private String allowedHeaders = "Authorization,Content-Type,Accept,X-Request-Id";

    /**
     * Whether to allow credentials (cookies, auth headers). Defaults to true
     * for JWT-based auth. Set to false if not using credentials.
     */
    private boolean allowCredentials = true;

    /**
     * Max age of preflight response in seconds. Defaults to 1 hour.
     */
    private long maxAge = 3600;

    public List<String> getAllowedOriginsList() {
        return Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !s.equals("*"))
                .toList();
    }

    public List<String> getAllowedMethodsList() {
        return Arrays.stream(allowedMethods.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public List<String> getAllowedHeadersList() {
        return Arrays.stream(allowedHeaders.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
