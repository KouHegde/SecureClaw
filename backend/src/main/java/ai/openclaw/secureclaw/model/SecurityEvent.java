package ai.openclaw.secureclaw.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "security_events")
public class SecurityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type; // e.g., "PROMPT_INJECTION", "CVE_DETECTED", "HIGH_CPU"
    private String severity; // "LOW", "MEDIUM", "HIGH", "CRITICAL"

    @Column(length = 2000)
    private String description;

    private LocalDateTime timestamp;

    public SecurityEvent() {
    }

    public SecurityEvent(String type, String severity, String description) {
        this.type = type;
        this.severity = severity;
        this.description = description;
        this.timestamp = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getSeverity() {
        return severity;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
