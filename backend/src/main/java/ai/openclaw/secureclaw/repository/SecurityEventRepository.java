package ai.openclaw.secureclaw.repository;

import ai.openclaw.secureclaw.model.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {
    List<SecurityEvent> findByTimestampAfterOrderByTimestampDesc(LocalDateTime timestamp);
}
