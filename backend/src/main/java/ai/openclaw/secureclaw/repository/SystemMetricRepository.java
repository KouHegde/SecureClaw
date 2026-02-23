package ai.openclaw.secureclaw.repository;

import ai.openclaw.secureclaw.model.SystemMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SystemMetricRepository extends JpaRepository<SystemMetric, Long> {
    List<SystemMetric> findTop100ByOrderByTimestampDesc();
}
