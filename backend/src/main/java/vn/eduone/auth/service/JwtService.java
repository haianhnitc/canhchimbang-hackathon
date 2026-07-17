package vn.eduone.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.eduone.auth.config.JwtProperties;
import vn.eduone.auth.entity.User;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Stateless JWT utility — signs and validates tokens.
 *
 * <p>Access token claims:
 * <ul>
 *   <li>{@code sub} — user UUID string</li>
 *   <li>{@code username} — username</li>
 *   <li>{@code userType} — ADMIN | TEACHER | STUDENT (nullable)</li>
 * </ul>
 *
 * <p>Refresh token claims: {@code sub} only (minimal, long-lived).
 */
@Slf4j
@Service
public class JwtService {

    private final JwtProperties props;
    private final SecretKey signingKey;

    public JwtService(JwtProperties props) {
        this.props = props;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(props.getSecret()));
    }

    // ─── Token generation ─────────────────────────────────────────────────────

    public String generateAccessToken(User user) {
        return generateAccessToken(user, props.getAccessTokenExpiryMs());
    }

    public String generateAccessToken(User user, long expiryMs) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + expiryMs);

        var builder = Jwts.builder()
                .subject(user.getId().toString())
                .claim("username", user.getUsername())
                .issuedAt(now)
                .expiration(expiry);

        if (user.getUserType() != null) builder.claim("userType", user.getUserType().name());

        return builder.signWith(signingKey).compact();
    }

    public String generateRefreshToken(User user) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + props.getRefreshTokenExpiryMs());

        return Jwts.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    // ─── Validation ───────────────────────────────────────────────────────────

    /**
     * @return the parsed, verified claims
     * @throws JwtException if the token is invalid, expired, or tampered
     */
    public Claims validateAndExtract(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Returns true only if the token passes signature and expiry checks. */
    public boolean isValid(String token) {
        try {
            validateAndExtract(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("JWT validation failed: {}", ex.getMessage());
            return false;
        }
    }

    /** Extracts the user UUID from the {@code sub} claim without throwing. */
    public String extractSubject(String token) {
        return validateAndExtract(token).getSubject();
    }
}
