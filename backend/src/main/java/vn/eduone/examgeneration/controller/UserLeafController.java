package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.examgeneration.entity.LeafTransaction;
import vn.eduone.examgeneration.entity.SubscriptionPlan;
import vn.eduone.examgeneration.entity.UserLeafBalance;
import vn.eduone.examgeneration.service.UserLeafService;

import java.util.UUID;

/**
 * User-facing API for the leaf credit system.
 *
 * Base path: /api/v1/leaf
 */
@RestController
@RequestMapping("/api/v1/leaf")
@RequiredArgsConstructor
public class UserLeafController {

    private final UserLeafService userLeafService;

    // ─── Read ─────────────────────────────────────────────────────────────────

    /**
     * GET /api/v1/leaf/balance
     * Returns the current authenticated user's leaf balance.
     * Triggers a lazy daily refresh if the balance is stale.
     */
    @GetMapping("/balance")
    public ResponseEntity<UserLeafBalance> getBalance(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        UUID userId = userDetails.getUser().getId();
        return ResponseEntity.ok(userLeafService.getBalance(userId));
    }

    /**
     * GET /api/v1/leaf/transactions?page=0&size=20
     * Paginated transaction history for the current user.
     */
    @GetMapping("/transactions")
    public ResponseEntity<Page<LeafTransaction>> getTransactions(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = userDetails.getUser().getId();
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(userLeafService.getTransactions(userId, pageable));
    }

    // ─── User-initiated actions ───────────────────────────────────────────────

    /**
     * POST /api/v1/leaf/subscription
     * Change the subscription plan for the current user.
     * In production, this should be called by a payment webhook, not directly by the user.
     */
    @PostMapping("/subscription")
    public ResponseEntity<UserLeafBalance> changeSubscription(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody ChangeSubscriptionRequest req) {
        UUID userId = userDetails.getUser().getId();
        return ResponseEntity.ok(userLeafService.changeSubscription(userId, req.getPlan()));
    }

    // ─── Admin actions ────────────────────────────────────────────────────────

    /**
     * POST /api/v1/leaf/topup
     * Top up bonus leaves for any user. Intended for admin or payment callbacks.
     */
    @PostMapping("/topup")
    public ResponseEntity<UserLeafBalance> topUp(@RequestBody TopUpRequest req) {
        return ResponseEntity.ok(
                userLeafService.topUp(req.getUserId(), req.getAmount(), req.getReason()));
    }

    /**
     * POST /api/v1/leaf/adjust
     * Admin manual adjustment (positive = credit, negative = debit).
     */
    @PostMapping("/adjust")
    public ResponseEntity<UserLeafBalance> adjust(@RequestBody AdjustRequest req) {
        return ResponseEntity.ok(
                userLeafService.adjust(req.getUserId(), req.getAmount(), req.getReason()));
    }

    /**
     * POST /api/v1/leaf/refresh/{userId}
     * Force an immediate daily refresh for a specific user (admin use).
     */
    @PostMapping("/refresh/{userId}")
    public ResponseEntity<Void> forceRefresh(@PathVariable UUID userId) {
        userLeafService.refreshDailyLeaves(userId);
        return ResponseEntity.ok().build();
    }

    // ─── Inline request bodies ────────────────────────────────────────────────

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ChangeSubscriptionRequest {
        private SubscriptionPlan plan;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class TopUpRequest {
        private UUID userId;
        private int amount;
        private String reason;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class AdjustRequest {
        private UUID userId;
        private int amount;  // positive = credit, negative = debit
        private String reason;
    }
}
