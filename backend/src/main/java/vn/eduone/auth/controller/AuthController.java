package vn.eduone.auth.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.auth.dto.AuthResponse;
import vn.eduone.auth.dto.CreateOrganizationAccountRequest;
import vn.eduone.auth.dto.GoogleAuthRequest;
import vn.eduone.auth.dto.LoginRequest;
import vn.eduone.auth.dto.OrganizationAccountResponse;
import vn.eduone.auth.dto.TokenRefreshResponse;
import vn.eduone.auth.entity.SurveyInformation;
import vn.eduone.auth.entity.User;
import vn.eduone.auth.repository.UserRepository;
import vn.eduone.auth.service.AuthService;
import vn.eduone.auth.service.JwtService;
import vn.eduone.auth.service.RefreshTokenService;
import vn.eduone.logging.LokiLoggerUtil;

import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserRepository userRepository;
    private final LokiLoggerUtil lokiLoggerUtil;

    // ─── Login / Account management ──────────────────────────────────────────

    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest authRequest) {
        return ResponseEntity.ok(authService.authenticate(
                authRequest.getUsername(),
                authRequest.getPassword()));
    }

    @PostMapping("/auth/google")
    public ResponseEntity<AuthResponse> loginWithGoogle(@Valid @RequestBody GoogleAuthRequest request) {
        return ResponseEntity.ok(authService.authenticateWithGoogle(request));
    }

    @GetMapping("/organization-accounts")
    public ResponseEntity<java.util.List<OrganizationAccountResponse>> listOrganizationAccounts() {
        return ResponseEntity.ok(authService.listOrganizationAccounts());
    }

    @PostMapping("/organization-accounts")
    public ResponseEntity<OrganizationAccountResponse> createOrganizationAccount(
            @Valid @RequestBody CreateOrganizationAccountRequest req) {
        return ResponseEntity.ok(authService.createOrganizationAccount(
                req.getUsername(),
                req.getPassword(),
                req.getOrganizationName(),
                req.getEmail(),
                req.getPhoneNumber()));
    }

    /** Saves survey information for the currently authenticated user. */
    @PostMapping("/auth/onboarding")
    public ResponseEntity<Void> onboardUser(@RequestBody SurveyInformation survey) {
        authService.onboardUser(survey);
        return ResponseEntity.ok().build();
    }

    // ─── Token lifecycle ──────────────────────────────────────────────────────

    /**
     * Exchanges a valid refresh token for a new access + refresh token pair.
     * The old refresh token is revoked (rotation).
     *
     * POST /api/v1/auth/refresh
     * Body: { "refreshToken": "..." }
     */
    @PostMapping("/auth/refresh")
    public ResponseEntity<?> refresh(@RequestBody RefreshRequest req) {
        try {
            UUID userId = refreshTokenService.validateAndGetUserId(req.getRefreshToken());

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // Rotate: revoke old token, issue a fresh pair
            refreshTokenService.revoke(req.getRefreshToken());
            String newAccess  = jwtService.generateAccessToken(user);
            String newRefresh = refreshTokenService.createRefreshToken(user);

            return ResponseEntity.ok(TokenRefreshResponse.builder()
                    .accessToken(newAccess)
                    .refreshToken(newRefresh)
                    .build());

        } catch (IllegalArgumentException ex) {
            log.warn("Refresh token exchange rejected: {}", ex.getMessage());
            lokiLoggerUtil.warn(AuthController.class,
                    "Refresh token exchange rejected",
                    lokiLoggerUtil.context("reason", ex.getMessage()),
                    ex);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("{\"error\":\"" + ex.getMessage() + "\"}");
        }
    }

    /**
     * Logs out by revoking the supplied refresh token.
     *
     * POST /api/v1/auth/logout
     * Body: { "refreshToken": "..." }
     */
    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestBody RefreshRequest req) {
        refreshTokenService.revoke(req.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    /**
     * Revokes all refresh tokens for the currently authenticated user
     * (logout from all devices).
     *
     * POST /api/v1/auth/logout/all
     */
    @PostMapping("/auth/logout/all")
    public ResponseEntity<Void> logoutAll(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        refreshTokenService.revokeAll(userDetails.getUser().getId());
        return ResponseEntity.noContent().build();
    }

    // ─── Request bodies ───────────────────────────────────────────────────────

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class RefreshRequest {
        private String refreshToken;
    }
}
