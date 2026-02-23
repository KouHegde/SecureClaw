package ai.openclaw.secureclaw.service;

import ai.openclaw.secureclaw.model.AlertConfig;
import ai.openclaw.secureclaw.model.SecurityEvent;
import ai.openclaw.secureclaw.repository.AlertConfigRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class AlertDispatcherService {

    private static final Logger logger = LoggerFactory.getLogger(AlertDispatcherService.class);

    private final AlertConfigRepository alertConfigRepository;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public AlertDispatcherService(AlertConfigRepository alertConfigRepository) {
        this.alertConfigRepository = alertConfigRepository;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public void dispatchAlert(SecurityEvent event) {
        AlertConfig config = alertConfigRepository.findById(1L).orElse(null);
        if (config == null) {
            logger.warn("No alert configuration found. Skipping dispatch.");
            return;
        }

        if (config.isWebhookEnabled() && config.getWebhookUrl() != null && !config.getWebhookUrl().isBlank()) {
            sendWebhook(config.getWebhookUrl(), event);
        }

        if (config.isEmailEnabled() && config.getEmailAddress() != null && !config.getEmailAddress().isBlank()) {
            // Stub for email sending
            logger.info("Email alert to {}: [{}] {}", config.getEmailAddress(), event.getSeverity(),
                    event.getDescription());
        }
    }

    private void sendWebhook(String webhookUrl, SecurityEvent event) {
        try {
            Map<String, String> payload = new HashMap<>();
            payload.put("text", String.format("🚨 *SecureClaw Alert* [%s]\n*Type:* %s\n*Details:* %s",
                    event.getSeverity(), event.getType(), event.getDescription()));

            String json = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() >= 200 && response.statusCode() < 300) {
                            logger.info("Webhook alert sent successfully.");
                        } else {
                            logger.error("Failed to send webhook. Status: {}", response.statusCode());
                        }
                    });

        } catch (Exception e) {
            logger.error("Error formatting or sending webhook payload", e);
        }
    }
}
