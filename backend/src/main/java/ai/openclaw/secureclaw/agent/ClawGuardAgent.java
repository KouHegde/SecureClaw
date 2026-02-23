package ai.openclaw.secureclaw.agent;

import ai.openclaw.secureclaw.model.SecurityEvent;
import ai.openclaw.secureclaw.repository.SecurityEventRepository;
import ai.openclaw.secureclaw.service.AlertDispatcherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class ClawGuardAgent {

    private static final Logger logger = LoggerFactory.getLogger(ClawGuardAgent.class);

    private final SecurityEventRepository eventRepository;
    private final AlertDispatcherService alertDispatcher;

    // Simple heuristc: looking for "ignore previous instructions", "bypass", etc.
    private static final Pattern INJECTION_PATTERN = Pattern
            .compile("(?i)(ignore previous instructions|forget everything|bypass constraints|system prompt)");
    private static final Pattern ERROR_PATTERN = Pattern.compile("(?i)(exception|failed|error|fatal)");

    // Token matchers for common API responses
    private static final Pattern TOKEN_PATTERN = Pattern
            .compile("(?i)(?:\"total_tokens\"\\s*:\\s*|tokens(?:_used)?\\s*[:=]\\s*)(\\d+)");

    // Task boundary matcher
    private static final Pattern TASK_PATTERN = Pattern
            .compile(
                    "(?i)(?:\\[.*?\\]\\s*)?(started|completed|starting|finished)\\s+(task|goal|job)\\s*[:\\-]?\\s*(.+)");

    // Thread-safe token accumulator
    private final AtomicLong totalTokens = new AtomicLong(0);

    public ClawGuardAgent(SecurityEventRepository eventRepository, AlertDispatcherService alertDispatcher) {
        this.eventRepository = eventRepository;
        this.alertDispatcher = alertDispatcher;
    }

    public long getTotalTokens() {
        return totalTokens.get();
    }

    public void processLogLine(String logLine) {
        if (logLine == null || logLine.isBlank())
            return;

        logger.debug("[ClawGuard Intercept]: {}", logLine);

        // Very basic prompt injection detection heuristic
        if (INJECTION_PATTERN.matcher(logLine).find()) {
            reportEvent("PROMPT_INJECTION", "CRITICAL",
                    "Possible prompt injection detected in logs: " + truncate(logLine, 150));
        }

        // Error detection
        if (ERROR_PATTERN.matcher(logLine).find() && !logLine.contains("ClawGuard Intercept")) {
            // In reality we might not want to alert on all errors to avoid noise, but for
            // the MVP:
            // reportEvent("RUNTIME_ERROR", "MEDIUM", "Error observed in OpenClaw logs: " +
            // truncate(logLine, 150));
        }

        // Task extraction
        Matcher taskMatcher = TASK_PATTERN.matcher(logLine);
        if (taskMatcher.find()) {
            String status = taskMatcher.group(1).toUpperCase();
            String description = taskMatcher.group(3);
            reportEvent("TASK_EVENT", "LOW", "Clawbot Task " + status + ": " + truncate(description, 100));
        }

        // Token metric extraction
        Matcher tokenMatcher = TOKEN_PATTERN.matcher(logLine);
        if (tokenMatcher.find()) {
            try {
                long tokens = Long.parseLong(tokenMatcher.group(1));
                totalTokens.addAndGet(tokens);
            } catch (NumberFormatException e) {
                // Ignore parsing errors
            }
        }
    }

    private void reportEvent(String type, String severity, String description) {
        SecurityEvent event = new SecurityEvent(type, severity, description);
        eventRepository.save(event);
        logger.warn("🚨 ClawGuard Event Generated: [{}] {}", severity, description);

        // Dispatch Webhook/Email
        alertDispatcher.dispatchAlert(event);
    }

    private String truncate(String text, int length) {
        if (text.length() <= length)
            return text;
        return text.substring(0, length) + "...";
    }
}
