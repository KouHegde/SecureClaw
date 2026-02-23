package ai.openclaw.secureclaw.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "alert_config")
public class AlertConfig {

    @Id
    private Long id = 1L; // Single row for configuration

    private String webhookUrl;
    private String emailAddress;
    private boolean emailEnabled;
    private boolean webhookEnabled;

    public AlertConfig() {
    }

    public Long getId() {
        return id;
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public String getEmailAddress() {
        return emailAddress;
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public boolean isWebhookEnabled() {
        return webhookEnabled;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setWebhookUrl(String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    public void setEmailAddress(String emailAddress) {
        this.emailAddress = emailAddress;
    }

    public void setEmailEnabled(boolean emailEnabled) {
        this.emailEnabled = emailEnabled;
    }

    public void setWebhookEnabled(boolean webhookEnabled) {
        this.webhookEnabled = webhookEnabled;
    }
}
