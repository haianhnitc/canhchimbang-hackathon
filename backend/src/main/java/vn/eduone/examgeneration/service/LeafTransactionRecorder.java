package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.LeafTransaction;
import vn.eduone.examgeneration.entity.LeafTransactionType;
import vn.eduone.examgeneration.repository.LeafTransactionRepository;
import vn.eduone.logging.LokiLoggerUtil;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Isolated recorder for leaf transactions.
 *
 * <p>Uses {@code REQUIRES_NEW} propagation so that any DB failure during recording
 * rolls back only this nested transaction and never corrupts the caller's Hibernate session.
 * Without isolation, a failed INSERT here would leave a LeafTransaction entity with a null
 * identifier in the caller's session, causing Hibernate's AssertionFailure on the next flush.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LeafTransactionRecorder {

    private final LeafTransactionRepository transactionRepository;
    private final LokiLoggerUtil lokiLoggerUtil;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID userId, int amount, LeafTransactionType type,
                       String reason, int balanceAfter) {
        try {
            transactionRepository.save(
                    LeafTransaction.builder()
                            .userId(userId)
                            .amount(amount)
                            .type(type)
                            .reason(reason)
                            .balanceAfter(balanceAfter)
                            .createdAt(LocalDateTime.now())
                            .build()
            );
        } catch (Exception ex) {
            // Log and swallow — leaf transaction logging must never break the main flow
            log.warn("Failed to record leaf transaction (userId={}, type={}, amount={}): {}",
                    userId, type, amount, ex.getMessage());
            lokiLoggerUtil.warn(LeafTransactionRecorder.class,
                    "Failed to record leaf transaction",
                    lokiLoggerUtil.context(
                            "userId", userId,
                            "type", type,
                            "amount", amount,
                            "balanceAfter", balanceAfter
                    ),
                    ex);
        }
    }
}
