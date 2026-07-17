package vn.eduone.examgeneration.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.UserLeafBalance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserLeafBalanceRepository extends JpaRepository<UserLeafBalance, UUID> {

    /**
     * Pessimistic write lock — used during deduction to prevent double-spend.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM UserLeafBalance b WHERE b.id = :userId")
    Optional<UserLeafBalance> findByIdWithLock(@Param("userId") UUID userId);

    /**
     * Used by the scheduler to find stale balances needing daily refresh.
     */
    @Query("SELECT b FROM UserLeafBalance b WHERE b.lastDailyRefresh < :today")
    List<UserLeafBalance> findStaleBalances(@Param("today") LocalDate today);
}
