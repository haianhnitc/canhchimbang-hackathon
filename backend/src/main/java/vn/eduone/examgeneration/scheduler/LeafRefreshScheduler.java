package vn.eduone.examgeneration.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.UserLeafBalance;
import vn.eduone.examgeneration.repository.UserLeafBalanceRepository;
import vn.eduone.examgeneration.service.UserLeafService;
import vn.eduone.logging.LokiLoggerUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Runs at midnight every day to refresh daily leaf quotas for any
 * {@link UserLeafBalance} records that were not lazily refreshed during the day.
 *
 * <p>The lazy-refresh in {@link UserLeafService#getBalance} covers active users.
 * This scheduler acts as a safety net for inactive users so their balance
 * is correct when they return.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LeafRefreshScheduler {

    private final UserLeafBalanceRepository balanceRepository;
    private final UserLeafService userLeafService;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Cron: every day at 00:05 (5 minutes past midnight to avoid exact 00:00 spike).
     * Override via {@code leaf.scheduler.cron} property.
     */
    @Scheduled(cron = "${leaf.scheduler.cron:0 5 0 * * *}")
    @Transactional
    public void refreshAllStaleBalances() {
        LocalDate today = LocalDate.now();
        List<UserLeafBalance> stale = balanceRepository.findStaleBalances(today);

        if (stale.isEmpty()) {
            log.debug("Daily leaf refresh: no stale balances found for {}", today);
            return;
        }

        log.info("Daily leaf refresh: refreshing {} stale balance(s) for {}", stale.size(), today);

        int success = 0;
        int failed  = 0;

        for (UserLeafBalance balance : stale) {
            try {
                userLeafService.refreshDailyLeaves(balance.getId());
                success++;
            } catch (Exception ex) {
                failed++;
                log.warn("Failed to refresh leaves for user {}: {}", balance.getId(), ex.getMessage());
                lokiLoggerUtil.warn(LeafRefreshScheduler.class,
                        "Failed to refresh daily leaves for user",
                        lokiLoggerUtil.context("userId", balance.getId(), "date", today),
                        ex);
            }
        }

        log.info("Daily leaf refresh complete: {} success, {} failed", success, failed);
    }
}
