package ai.openclaw.secureclaw.scanner;

import ai.openclaw.secureclaw.model.SecurityEvent;
import ai.openclaw.secureclaw.repository.SecurityEventRepository;
import ai.openclaw.secureclaw.service.AlertDispatcherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;

@Service
public class ClawKeeperScanner {

    private static final Logger logger = LoggerFactory.getLogger(ClawKeeperScanner.class);

    private final SecurityEventRepository eventRepository;
    private final AlertDispatcherService alertDispatcher;

    @Value("${openclaw.config.path}")
    private String openclawWorkspace;

    public ClawKeeperScanner(SecurityEventRepository eventRepository, AlertDispatcherService alertDispatcher) {
        this.eventRepository = eventRepository;
        this.alertDispatcher = alertDispatcher;
    }

    // Runs immediately on boot, and then every 24 hours
    @Scheduled(initialDelay = 5000, fixedRate = 86400000)
    public void performScan() {
        logger.info("Initializing ClawKeeper scan...");

        Path workspacePath = Paths.get(openclawWorkspace.replaceFirst("^~", System.getProperty("user.home")));

        if (!Files.exists(workspacePath)) {
            logger.warn("OpenClaw workspace not found at {}. Skipping skill scan.", workspacePath);
            return;
        }

        scanSkillsDirectory(workspacePath.resolve("skills"));
    }

    private void scanSkillsDirectory(Path skillsPath) {
        if (!Files.exists(skillsPath))
            return;

        try (Stream<Path> paths = Files.list(skillsPath)) {
            paths.filter(Files::isDirectory).forEach(skillDir -> {
                // Heuristic: check if package.json exists, maybe parse versions.
                Path packageJson = skillDir.resolve("package.json");
                if (Files.exists(packageJson)) {
                    // MVP Simulated CVE check
                    verifyPackageJson(skillDir.getFileName().toString(), packageJson);
                }
            });
        } catch (Exception e) {
            logger.error("Error scanning skills directory", e);
        }
    }

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().build();

    private void verifyPackageJson(String skillName, Path packageJsonPath) {
        try {
            String content = Files.readString(packageJsonPath);
            com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(content);
            com.fasterxml.jackson.databind.JsonNode deps = root.path("dependencies");

            if (deps.isObject()) {
                deps.fieldNames().forEachRemaining(packName -> {
                    String versionReq = deps.get(packName).asText();
                    // Crude heuristic to extract a raw version from semver constraints (e.g. ^1.2.3
                    // -> 1.2.3)
                    String exactVersion = versionReq.replaceAll("[^0-9.]", "");
                    if (!exactVersion.isEmpty() && !exactVersion.equals(".")) {
                        checkOsv(skillName, packName, exactVersion);
                    }
                });
            }

            // Still check OpenClaw core version explicitly if needed, but OSV handles
            // standard NPM deps
        } catch (Exception e) {
            logger.warn("Could not read package.json for skill {}", skillName);
        }
    }

    private void checkOsv(String skillName, String packageName, String version) {
        try {
            String payload = String.format("{\"version\":\"%s\",\"package\":{\"name\":\"%s\",\"ecosystem\":\"npm\"}}",
                    version, packageName);
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://api.osv.dev/v1/query"))
                    .header("Content-Type", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            java.net.http.HttpResponse<String> response = httpClient.send(request,
                    java.net.http.HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200 && response.body().contains("\"vulns\"")) {
                reportEvent("CVE_DETECTED", "CRITICAL", "Skill '" + skillName + "' uses vulnerable package '"
                        + packageName + "@" + version + "'. Identified via live OSV API.");
            }
        } catch (Exception e) {
            logger.warn("Failed to check OSV API for {}: {}", packageName, e.getMessage());
        }
    }

    private void reportEvent(String type, String severity, String description) {
        // Prevent spamming the same event over and over during scans
        boolean alreadyReported = eventRepository.findAll().stream()
                .anyMatch(e -> e.getDescription().equals(description));

        if (!alreadyReported) {
            SecurityEvent event = new SecurityEvent(type, severity, description);
            eventRepository.save(event);
            alertDispatcher.dispatchAlert(event);
            logger.info("ClawKeeper generated event: {}", description);
        }
    }
}
