package vn.eduone.examgeneration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.LeafTransaction;
import vn.eduone.examgeneration.entity.LeafTransactionType;

import java.util.List;
import java.util.UUID;

@Repository
public interface LeafTransactionRepository extends JpaRepository<LeafTransaction, Long> {
    Page<LeafTransaction> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    List<LeafTransaction> findByUserIdAndType(UUID userId, LeafTransactionType type);
}
