package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.eduone.examgeneration.entity.SystemConfig;

public interface SystemConfigRepository extends JpaRepository<SystemConfig, Long> {
}
