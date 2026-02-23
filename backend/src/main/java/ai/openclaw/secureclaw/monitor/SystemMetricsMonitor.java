package ai.openclaw.secureclaw.monitor;

import ai.openclaw.secureclaw.model.SecurityEvent;
import ai.openclaw.secureclaw.model.SystemMetric;
import ai.openclaw.secureclaw.repository.SecurityEventRepository;
import ai.openclaw.secureclaw.repository.SystemMetricRepository;
import ai.openclaw.secureclaw.service.AlertDispatcherService;
import ai.openclaw.secureclaw.agent.ClawGuardAgent;
import ai.openclaw.secureclaw.agent.OpenClawManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.ThreadMXBean;
import java.time.LocalDateTime;
import java.io.BufferedReader;
import java.io.InputStreamReader;

@Service
public class SystemMetricsMonitor {

    private static final Logger logger = LoggerFactory.getLogger(SystemMetricsMonitor.class);

    private final SystemMetricRepository metricRepository;
    private final SecurityEventRepository eventRepository;
    private final AlertDispatcherService alertDispatcher;

    private final OperatingSystemMXBean osBean;
    private final ThreadMXBean threadBean;
    private final ClawGuardAgent clawGuardAgent;
    private final OpenClawManager openClawManager;

    // Thresholds
    private static final double CPU_THRESHOLD = 85.0; // 85%
    private static final long MEM_THRESHOLD_MB = 1024; // 1GB (adjust as needed)
    private static final int THREAD_THRESHOLD = 500;

    public SystemMetricsMonitor(SystemMetricRepository metricRepository,
            SecurityEventRepository eventRepository,
            AlertDispatcherService alertDispatcher,
            ClawGuardAgent clawGuardAgent,
            OpenClawManager openClawManager) {
        this.metricRepository = metricRepository;
        this.eventRepository = eventRepository;
        this.alertDispatcher = alertDispatcher;
        this.clawGuardAgent = clawGuardAgent;
        this.openClawManager = openClawManager;
        this.osBean = ManagementFactory.getOperatingSystemMXBean();
        this.threadBean = ManagementFactory.getThreadMXBean();
    }

    @Scheduled(fixedRateString = "${openclaw.config.poll-interval-ms:5000}")
    public void collectMetrics() {
        try {
            SystemMetric metric = new SystemMetric();
            metric.setTimestamp(LocalDateTime.now());

            Process openClawProcess = openClawManager.getOpenClawProcess();
            if (openClawProcess != null && openClawProcess.isAlive()) {
                long pid = openClawProcess.pid();
                collectSubProcessMetrics(pid, metric);
            } else {
                // Fallback to 0 if not running
                metric.setCpuUsagePercent(0.0);
                metric.setMemoryUsageMb(0L);
            }

            // Still track JVM threads or we can just mock the child process threads if 'ps'
            // gets complicated
            metric.setThreadCount(threadBean.getThreadCount());

            // Real token usage extracted from the logs
            metric.setTotalTokensUsed(clawGuardAgent.getTotalTokens());

            metricRepository.save(metric);

            analyzeForSpikes(metric);

        } catch (Exception e) {
            logger.error("Failed to collect system metrics", e);
        }
    }

    private void collectSubProcessMetrics(long pid, SystemMetric metric) {
        try {
            // Run ps command to get specific process CPU (%) and RSS memory (KB)
            ProcessBuilder pb = new ProcessBuilder("ps", "-p", String.valueOf(pid), "-o", "%cpu,rss");
            Process ps = pb.start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(ps.getInputStream()))) {
                String header = reader.readLine(); // skip header
                String line = reader.readLine();
                if (line != null) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 2) {
                        double cpu = Double.parseDouble(parts[0]);
                        long rssKb = Long.parseLong(parts[1]);
                        metric.setCpuUsagePercent(cpu);
                        metric.setMemoryUsageMb(rssKb / 1024); // Convert KB to MB
                        return;
                    }
                }
            }
        } catch (Exception e) {
            logger.debug("Could not run ps for specific OpenClaw PID", e);
        }
        // Fallback
        metric.setCpuUsagePercent(0.0);
        metric.setMemoryUsageMb(0L);
    }

    private void analyzeForSpikes(SystemMetric metric) {
        // High CPU Alert
        if (metric.getCpuUsagePercent() > CPU_THRESHOLD) {
            reportSpike("HIGH_CPU", "System Load Average (" + metric.getCpuUsagePercent() + ") exceeded threshold.");
        }

        // High Memory Alert
        if (metric.getMemoryUsageMb() > MEM_THRESHOLD_MB) {
            reportSpike("HIGH_MEMORY", "Memory usage (" + metric.getMemoryUsageMb() + " MB) exceeded threshold.");
        }

        // High Thread count
        if (metric.getThreadCount() > THREAD_THRESHOLD) {
            reportSpike("HIGH_THREADS", "Thread count (" + metric.getThreadCount() + ") exceeded threshold.");
        }
    }

    private void reportSpike(String type, String description) {
        SecurityEvent event = new SecurityEvent(type, "HIGH", description);
        eventRepository.save(event);
        alertDispatcher.dispatchAlert(event);
        logger.warn("Spike Detected: [{}] {}", type, description);
    }
}
