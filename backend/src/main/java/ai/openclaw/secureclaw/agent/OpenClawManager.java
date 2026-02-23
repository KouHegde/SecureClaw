package ai.openclaw.secureclaw.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class OpenClawManager {

    private static final Logger logger = LoggerFactory.getLogger(OpenClawManager.class);

    private Process openClawProcess;
    private final ExecutorService logExecutor = Executors.newSingleThreadExecutor();

    private final ClawGuardAgent clawGuardAgent;

    public Process getOpenClawProcess() {
        return openClawProcess;
    }

    public OpenClawManager(ClawGuardAgent clawGuardAgent) {
        this.clawGuardAgent = clawGuardAgent;
    }

    @PostConstruct
    public void startOpenClaw() {
        try {
            // Basic heuristic to start openclaw daemon. In reality, it might need to
            // resolve 'pnpm' or global 'openclaw' paths.
            logger.info("Starting Embedded OpenClaw process...");
            ProcessBuilder builder = new ProcessBuilder("openclaw", "gateway", "--port", "18789");
            builder.redirectErrorStream(true);

            openClawProcess = builder.start();

            logExecutor.submit(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(openClawProcess.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        // Pass log to ClawGuard for analysis
                        clawGuardAgent.processLogLine(line);
                    }
                } catch (Exception e) {
                    logger.error("Log reader error", e);
                }
            });

        } catch (Exception e) {
            logger.error("Failed to start OpenClaw process. Ensure openclaw is installed globally.", e);
        }
    }

    @PreDestroy
    public void stopOpenClaw() {
        if (openClawProcess != null && openClawProcess.isAlive()) {
            logger.info("Stopping OpenClaw process...");
            openClawProcess.destroy();
        }
        logExecutor.shutdown();
    }
}
