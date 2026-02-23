package ai.openclaw.secureclaw.repository;

import ai.openclaw.secureclaw.model.AlertConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AlertConfigRepository extends JpaRepository<AlertConfig, Long> {
}
