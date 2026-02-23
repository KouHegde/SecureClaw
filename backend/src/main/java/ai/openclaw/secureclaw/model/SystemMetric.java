package ai.openclaw.secureclaw.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_metrics")
public class SystemMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double cpuUsagePercent;
    private Long memoryUsageMb;
    private Integer threadCount;
    private Long totalTokensUsed;

    private LocalDateTime timestamp;

    public SystemMetric() {
    }

    public Long getId() {
        return id;
    }

    public Double getCpuUsagePercent() {
        return cpuUsagePercent;
    }

    public Long getMemoryUsageMb() {
        return memoryUsageMb;
    }

    public Integer getThreadCount() {
        return threadCount;
    }

    public Long getTotalTokensUsed() {
        return totalTokensUsed;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCpuUsagePercent(Double cpuUsagePercent) {
        this.cpuUsagePercent = cpuUsagePercent;
    }

    public void setMemoryUsageMb(Long memoryUsageMb) {
        this.memoryUsageMb = memoryUsageMb;
    }

    public void setThreadCount(Integer threadCount) {
        this.threadCount = threadCount;
    }

    public void setTotalTokensUsed(Long totalTokensUsed) {
        this.totalTokensUsed = totalTokensUsed;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
