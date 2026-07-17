package vn.eduone.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    /** Base64-encoded 256-bit HMAC-SHA secret. */
    private String secret;
    /** Access token lifetime in milliseconds (default 60 min). */
    private long accessTokenExpiryMs = 3_600_000;
    /** Refresh token lifetime in milliseconds (default 7 days). */
    private long refreshTokenExpiryMs = 604_800_000;
}
