package vn.eduone.examgeneration.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.GeneratedExam;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GeneratedExamRepository extends JpaRepository<GeneratedExam, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GeneratedExam> findWithLockById(Long id);

    List<GeneratedExam> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<GeneratedExam> findAllByOrderByCreatedAtDesc();
}
