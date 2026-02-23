package ai.openclaw.secureclaw.controller;

import ai.openclaw.secureclaw.model.AlertConfig;
import ai.openclaw.secureclaw.model.SecurityEvent;
import ai.openclaw.secureclaw.model.SystemMetric;
import ai.openclaw.secureclaw.repository.AlertConfigRepository;
import ai.openclaw.secureclaw.repository.SecurityEventRepository;
import ai.openclaw.secureclaw.repository.SystemMetricRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*") // Allow electron UI to hit these
public class DashboardController {

    private final SecurityEventRepository eventRepository;
    private final SystemMetricRepository metricRepository;
    private final AlertConfigRepository alertConfigRepository;

    public DashboardController(SecurityEventRepository eventRepository,
            SystemMetricRepository metricRepository,
            AlertConfigRepository alertConfigRepository) {
        this.eventRepository = eventRepository;
        this.metricRepository = metricRepository;
        this.alertConfigRepository = alertConfigRepository;
    }

    // --- Metrics ---
    @GetMapping("/metrics")
    public ResponseEntity<List<SystemMetric>> getRecentMetrics() {
        return ResponseEntity.ok(metricRepository.findTop100ByOrderByTimestampDesc());
    }

    // --- Events ---
    @GetMapping("/events")
    public ResponseEntity<List<SecurityEvent>> getRecentEvents() {
        return ResponseEntity
                .ok(eventRepository.findByTimestampAfterOrderByTimestampDesc(LocalDateTime.now().minusDays(7)));
    }

    // --- Alerts Configuration ---
    @GetMapping("/config/alert")
    public ResponseEntity<AlertConfig> getAlertConfig() {
        AlertConfig config = alertConfigRepository.findById(1L).orElse(new AlertConfig());
        return ResponseEntity.ok(config);
    }

    @PostMapping("/config/alert")
    public ResponseEntity<AlertConfig> saveAlertConfig(@RequestBody AlertConfig newConfig) {
        newConfig.setId(1L); // Force singleton
        AlertConfig savedConfig = alertConfigRepository.save(newConfig);
        return ResponseEntity.ok(savedConfig);
    }
}
