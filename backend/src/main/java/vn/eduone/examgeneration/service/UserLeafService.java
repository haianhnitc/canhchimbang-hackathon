package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.examgeneration.entity.*;
import vn.eduone.examgeneration.repository.LeafTransactionRepository;
import vn.eduone.examgeneration.repository.UserLeafBalanceRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserLeafService {

    private final UserLeafBalanceRepository balanceRepository;
    private final LeafTransactionRepository transactionRepository;
    private final LeafConfigService leafConfigService;
    private final LeafTransactionRecorder recorder;
    private final LokiLoggerUtil lokiLoggerUtil;

    // ─── Balance read ─────────────────────────────────────────────────────────

    /**
     * Returns the current balance for a user, performing a lazy daily refresh
     * if the last refresh was before today.
     */
    @Transactional
    public UserLeafBalance getBalance(UUID userId) {
        UserLeafBalance balance = getOrCreate(userId);
        ensureDailyRefreshed(balance);
        return balance;
    }

    // ─── Leaf deduction ───────────────────────────────────────────────────────

    /**
     * Atomically checks that the user has enough leaves for the requested
     * total cost, then deducts that amount.
     *
     * <ul>
     *   <li>Daily leaves are consumed first.</li>
     *   <li>Bonus leaves are consumed when the daily pool is exhausted.</li>
     * </ul>
     *
     * @throws InsufficientLeavesException if the user's total available is less
     *                                     than the required cost
     */
    @Transactional
    public void checkAndDeduct(UUID userId, int requiredLeaves, String reason) {
        // Pessimistic lock to prevent concurrent double-spend
        UserLeafBalance balance = balanceRepository.findByIdWithLock(userId)
                .orElseGet(() -> createDefault(userId));

        ensureDailyRefreshed(balance);

        int available = balance.getTotalLeaves();

        if (available < requiredLeaves) {
            throw new InsufficientLeavesException(available, requiredLeaves);
        }

        // Deduct from daily pool first, then bonus
        int fromDaily = Math.min(balance.getDailyLeaves(), requiredLeaves);
        int fromBonus = requiredLeaves - fromDaily;

        balance.setDailyLeaves(balance.getDailyLeaves() - fromDaily);
        balance.setBonusLeaves(balance.getBonusLeaves() - fromBonus);
        balanceRepository.save(balance);

        int balanceAfter = balance.getTotalLeaves();

        if (fromDaily > 0) {
            recorder.record(userId, -fromDaily, LeafTransactionType.DAILY_DEDUCTION,
                    reason, balanceAfter + fromBonus);
        }
        if (fromBonus > 0) {
            recorder.record(userId, -fromBonus, LeafTransactionType.BONUS_DEDUCTION, reason, balanceAfter);
        }

        log.debug("Deducted {} leaf(ves) (daily={}, bonus={}) from user {}. Remaining: {}",
                requiredLeaves, fromDaily, fromBonus, userId, balanceAfter);
        lokiLoggerUtil.debug(UserLeafService.class, "Deducted leaves from user",
                lokiLoggerUtil.context(
                        "userId", userId,
                        "requiredLeaves", requiredLeaves,
                        "fromDaily", fromDaily,
                        "fromBonus", fromBonus,
                        "balanceAfter", balanceAfter
                ));
    }

    // ─── Top-up ───────────────────────────────────────────────────────────────

    /**
     * Adds bonus leaves (top-up). The amount is always a positive number of leaves
     * to credit, regardless of the {@code bonusLeafPerTopup} config.
     */
    @Transactional
    public UserLeafBalance topUp(UUID userId, int amount, String reason) {
        if (amount <= 0) throw new IllegalArgumentException("Top-up amount must be positive");

        UserLeafBalance balance = getOrCreate(userId);
        balance.setBonusLeaves(balance.getBonusLeaves() + amount);
        balanceRepository.save(balance);

        recorder.record(userId, amount, LeafTransactionType.BONUS_TOPUP, reason, balance.getTotalLeaves());
        log.info("Topped up {} lá for user {}. New bonus balance: {}", amount, userId, balance.getBonusLeaves());
        lokiLoggerUtil.info(UserLeafService.class, "User leaf top-up completed",
                lokiLoggerUtil.context(
                        "userId", userId,
                        "amount", amount,
                        "reason", reason,
                        "bonusLeaves", balance.getBonusLeaves(),
                        "totalLeaves", balance.getTotalLeaves()
                ));
        return balance;
    }

    /**
     * Admin adjustment — can be positive (credit) or negative (deduction).
     */
    @Transactional
    public UserLeafBalance adjust(UUID userId, int amount, String reason) {
        UserLeafBalance balance = getOrCreate(userId);
        if (amount >= 0) {
            balance.setBonusLeaves(balance.getBonusLeaves() + amount);
        } else {
            int deduct = -amount;
            int fromDaily = Math.min(balance.getDailyLeaves(), deduct);
            int fromBonus = deduct - fromDaily;
            balance.setDailyLeaves(balance.getDailyLeaves() - fromDaily);
            balance.setBonusLeaves(Math.max(0, balance.getBonusLeaves() - fromBonus));
        }
        balanceRepository.save(balance);
        recorder.record(userId, amount, LeafTransactionType.ADMIN_ADJUSTMENT, reason, balance.getTotalLeaves());
        return balance;
    }

    // ─── Subscription change ──────────────────────────────────────────────────

    /**
     * Changes the user's subscription plan and immediately refreshes their daily
     * leaf quota to the new plan's allowance.
     */
    @Transactional
    public UserLeafBalance changeSubscription(UUID userId, SubscriptionPlan newPlan) {
        UserLeafBalance balance = getOrCreate(userId);
        balance.setSubscriptionPlan(newPlan);
        // Force a refresh to apply the new plan's daily allowance immediately
        balance.setLastDailyRefresh(LocalDate.of(1970, 1, 1));
        ensureDailyRefreshed(balance);
        return balanceRepository.save(balance);
    }

    // ─── Daily refresh ────────────────────────────────────────────────────────

    /**
     * Forces a daily leaf refresh for the given user regardless of
     * {@code lastDailyRefresh}. Called by the scheduler.
     */
    @Transactional
    public void refreshDailyLeaves(UUID userId) {
        UserLeafBalance balance = getOrCreate(userId);
        applyDailyRefresh(balance);
        balanceRepository.save(balance);
    }

    /**
     * Lazy refresh — only refreshes if the user's last refresh was before today.
     * Mutates {@code balance} in place; caller must save if changed.
     */
    private void ensureDailyRefreshed(UserLeafBalance balance) {
        LocalDate today = LocalDate.now();
        if (!balance.getLastDailyRefresh().isBefore(today)) {
            return; // already refreshed today
        }
        applyDailyRefresh(balance);
        balanceRepository.save(balance);
    }

    private void applyDailyRefresh(UserLeafBalance balance) {
        LeafConfig config = leafConfigService.findByPlan(balance.getSubscriptionPlan());
        int oldDaily = balance.getDailyLeaves();
        int newDaily = config.getDailyLeafAllowance();

        balance.setDailyLeaves(newDaily);
        balance.setLastDailyRefresh(LocalDate.now());

        recorder.record(balance.getId(), newDaily - oldDaily,
                LeafTransactionType.DAILY_REFRESH,
                "Daily refresh — plan " + balance.getSubscriptionPlan()
                        + " allowance: " + newDaily,
                balance.getTotalLeaves());

        log.debug("Daily refresh for user {}: {} → {} daily lá", balance.getId(), oldDaily, newDaily);
    }

    // ─── Transaction history ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<LeafTransaction> getTransactions(UUID userId, Pageable pageable) {
        return transactionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private UserLeafBalance getOrCreate(UUID userId) {
        return balanceRepository.findById(userId)
                .orElseGet(() -> createDefault(userId));
    }

    private UserLeafBalance createDefault(UUID userId) {
        UserLeafBalance balance = UserLeafBalance.builder()
                .id(userId)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .dailyLeaves(0)
                .bonusLeaves(0)
                .lastDailyRefresh(LocalDate.of(1970, 1, 1))
                .build();
        return balanceRepository.save(balance);
    }
}
