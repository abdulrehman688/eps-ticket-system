package com.ehps.service;

import com.ehps.model.Metrics;
import com.ehps.model.Settings;
import com.ehps.model.Ticket;
import com.ehps.repository.MetricsRepository;
import com.ehps.repository.SettingsRepository;
import com.ehps.scheduler.EPSEngine;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * MetricsService - Computes aggregate scheduling performance metrics by
 * running the EPS (Enhanced Priority Scheduling) simulation over the current
 * set of processes (tickets).
 *
 * Metrics reported:
 *   - Average Waiting Time     (Avg WT)
 *   - Average Turnaround Time  (Avg TAT)
 *   - Average Response Time
 *   - CPU Utilization
 *   - Throughput
 *   - Context Switches
 *   - Starvation Count
 *
 * To demonstrate the *enhancement*, the same workload is also scheduled with
 * plain preemptive priority (NO aging); those baseline figures populate the
 * "comparison" fields so the Analytics page can show Enhanced vs Basic.
 */
@Service
public class MetricsService {

    private final MetricsRepository metricsRepository;
    private final SettingsRepository settingsRepository;

    public MetricsService(MetricsRepository metricsRepository,
                          SettingsRepository settingsRepository) {
        this.metricsRepository = metricsRepository;
        this.settingsRepository = settingsRepository;
    }

    public Metrics getMetrics() {
        return metricsRepository.get();
    }

    /**
     * Recalculates all aggregate metrics from the full process list and
     * PERSISTS them. Call this only on real mutations (create / dequeue /
     * resolve) - never on a read, or it will rewrite metrics.json on every
     * GET and trigger file-watcher reload loops (e.g. VS Code Live Server).
     */
    public void recalculateMetrics(List<Ticket> allTickets) {
        Metrics metrics = computeMetrics(allTickets);
        metricsRepository.save(metrics);
    }

    /**
     * Computes the aggregate metrics in memory and returns them WITHOUT
     * persisting. Use this on read-only endpoints (dashboard / analytics)
     * so a GET never writes to disk.
     */
    public Metrics computeMetrics(List<Ticket> allTickets) {
        Metrics metrics = metricsRepository.get();

        Settings settings = settingsRepository.get();
        EPSEngine engine = new EPSEngine(settings);

        // Enhanced run (with aging) - also writes ST/CT/WT/TAT/RT back onto tickets.
        EPSEngine.SimulationResult eps = engine.run(allTickets, true, true);
        // Baseline run (plain priority, no aging) - metrics only, no write-back.
        EPSEngine.SimulationResult basic = engine.run(allTickets, false, false);

        // ---- Status counts (presentation) ----
        int total = allTickets.size();
        int processed = 0;
        int waiting = 0;
        int tier1 = 0, tier2 = 0, tier3 = 0, tier4 = 0;
        for (Ticket t : allTickets) {
            if ("RESOLVED".equals(t.getStatus())) processed++;
            if ("WAITING".equals(t.getStatus())) {
                waiting++;
                switch (t.getQueue()) {
                    case "Tier1": tier1++; break;
                    case "Tier2": tier2++; break;
                    case "Tier3": tier3++; break;
                    case "Tier4": tier4++; break;
                    default: break;
                }
            }
        }

        metrics.setTotalTickets(total);
        metrics.setProcessedTickets(processed);
        metrics.setWaitingTickets(waiting);
        metrics.setQueueLoadTier1(tier1);
        metrics.setQueueLoadTier2(tier2);
        metrics.setQueueLoadTier3(tier3);
        metrics.setQueueLoadTier4(tier4);

        // ---- EPS performance metrics ----
        metrics.setAvgWaitingTime(eps.avgWaitingTime);
        metrics.setAvgTurnaroundTime(eps.avgTurnaroundTime);
        metrics.setAvgResponseTime(eps.avgResponseTime);
        metrics.setCpuUtilization(eps.cpuUtilization);
        metrics.setThroughput(eps.throughput);
        metrics.setContextSwitches(eps.contextSwitches);
        metrics.setStarvationCount(eps.starvationCount);

        // ---- Baseline (no aging) comparison ----
        metrics.setMqapsWaiting(basic.avgWaitingTime);
        metrics.setMqapsTurnaround(basic.avgTurnaroundTime);
        metrics.setMqapsContextSwitches(basic.contextSwitches);
        metrics.setMqapsCpuUtilization(basic.cpuUtilization);

        return metrics;
    }

    /**
     * Retained for API compatibility. Context switches are now derived from the
     * simulation in {@link #computeMetrics}, so this is a no-op.
     */
    public void incrementContextSwitch() {
        // Intentionally empty - context switches are computed by the EPS engine.
    }
}
