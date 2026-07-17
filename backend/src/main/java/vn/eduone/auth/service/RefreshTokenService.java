package vn.eduone.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.auth.config.JwtProperties;
import vn.eduone.auth.entity.RefreshToken;
import vn.eduone.auth.entity.User;
import vn.eduone.auth.repository.RefreshTokenRepository;
import vn.eduone.logging.LokiLoggerUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

/**
 * Manages the server-side lifecycle of refresh tokens:
 * creation, validation, rotation, and revocation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final LokiLoggerUtil lokiLoggerUtil;

    // ─── Create ───────────────────────────────────────────────────────────────

    /**
     * Generates a new refresh JWT for the user, persists its hash in the DB,
     * and returns the raw token string to be given to the client.
     */
    @Transactional
    public String createRefreshToken(User user) {
        String rawToken = jwtService.generateRefreshToken(user);
        String hash     = sha256(rawToken);

        RefreshToken entity = RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(hash)
                .expiresAt(LocalDateTime.now().plusSeconds(
                        jwtProperties.getRefreshTokenExpiryMs() / 1000))
                .revoked(false)
                .build();

        refreshTokenRepository.save(entity);
        return rawToken;
    }

    // ─── Validation ───────────────────────────────────────────────────────────

    /**
     * Validates the token at both the JWT level (signature, expiry) and the
     * DB level (must exist AND not be revoked).
     *
     * @throws IllegalArgumentException if the token fails any check
     */
    public UUID validateAndGetUserId(String rawToken) {
        // 1. JWT signature + expiry
        if (!jwtService.isValid(rawToken)) {
            throw new IllegalArgumentException("Invalid or expired refresh token");
        }

        // 2. DB presence + revocation
        String hash = sha256(rawToken);
        RefreshToken record = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token not recognized"));

        if (record.isRevoked()) {
            throw new IllegalArgumentException("Refresh token has been revoked");
        }
        if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Refresh token has expired");
        }

        return record.getUserId();
    }

    // ─── Revocation ───────────────────────────────────────────────────────────

    /** Revokes a single refresh token (logout from current device). */
    @Transactional
    public void revoke(String rawToken) {
        String hash = sha256(rawToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresentOrElse(
                rt -> {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                    lokiLoggerUtil.info(RefreshTokenService.class, "Refresh token revoked",
                            lokiLoggerUtil.context("tokenHash", hash));
                },
                () -> {
                    log.warn("Attempted to revoke unknown refresh token (already purged?)");
                    lokiLoggerUtil.warn(RefreshTokenService.class,
                            "Attempted to revoke unknown refresh token",
                            lokiLoggerUtil.context("tokenHash", hash));
                }
        );
    }

    /** Revokes ALL refresh tokens for a user (logout from all devices). */
    @Transactional
    public void revokeAll(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
        log.info("Revoked all refresh tokens for user {}", userId);
        lokiLoggerUtil.info(RefreshTokenService.class, "Revoked all refresh tokens for user",
                lokiLoggerUtil.context("userId", userId));
    }

    /** Deletes all expired refresh tokens — suitable for a nightly cleanup job. */
    @Transactional
    public int purgeExpired() {
        int count = refreshTokenRepository.deleteExpiredTokens();
        log.info("Purged {} expired refresh token(s)", count);
        lokiLoggerUtil.info(RefreshTokenService.class, "Purged expired refresh tokens",
                lokiLoggerUtil.context("count", count));
        return count;
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new RuntimeException("SHA-256 not available", ex);
        }
    }
}
