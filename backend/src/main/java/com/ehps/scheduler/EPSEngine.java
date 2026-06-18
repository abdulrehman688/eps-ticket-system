package com.ehps.scheduler;

import com.ehps.model.Settings;
import com.ehps.model.Ticket;
import com.ehps.utils.SeverityUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * EPSEngine - Enhanced Priority Scheduling (EPS) engine.
 *
 * =====================================================================
 *  ALGORITHM OVERVIEW
 * =====================================================================
 *
 * EPS is classical PREEMPTIVE Priority Scheduling enhanced with AGING to
 * prevent starvation. Each ticket is treated as a process:
 *
 *   PID  = ticket id
 *   AT   = arrivalTime
 *   BT   = burstTime
 *   Pri  = priority         (LOWER number = HIGHER priority; 1 is top)
 *   RT   = remainingTime
 *
 * SCHEDULING (preemptive, 1 time-unit granularity):
 *   At every time unit, among all ARRIVED, not-yet-finished processes,
 *   run the one with the best effective priority. If a higher-priority
 *   process arrives, the current one is preempted (its remaining burst is
 *   saved and it resumes later).
 *
 *   Tie-break: priority -> smaller remaining burst -> earlier arrival -> pid.
 *
 * AGING (the "enhanced" part - starvation prevention):
 *   For every `agingInterval` time units a process spends WAITING (ready
 *   but not running), its effective priority improves by `agingBoost`:
 *
 *       effectivePriority = max(1, effectivePriority - agingBoost)
 *
 *   So a long-ignored low-priority process climbs until it eventually runs.
 *
 * METRIC FORMULAS (identical convention for preemptive & non-preemptive):
 *   ST  = first execution start time
 *   WT  = ST - AT
 *   TAT = WT + BT
 *   CT  = ST + BT
 *   Response Time = ST - AT
 *
 * (Per the project's chosen convention, metrics are anchored to the FIRST
 *  start time; the preemptive simulation only determines execution order,
 *  context switches, CPU utilisation and throughput.)
 * =====================================================================
 */
public class EPSEngine {

    private final Settings settings;

    public EPSEngine(Settings settings) {
        this.settings = settings;
    }

    /** Aggregate performance metrics produced by one simulation run. */
    public static class SimulationResult {
        public double avgWaitingTime;
        public double avgTurnaroundTime;
        public double avgResponseTime;
        public double throughput;
        public double cpuUtilization;
        public int contextSwitches;
        public int starvationCount;
        public int makespan;
    }

    /** Internal scheduling record (decoupled from the Ticket model). */
    private static class Proc {
        long id;
        int at, bt, priority;
        int effPriority;
        int remaining;
        int start = -1;     // first start time
        int finish = -1;    // actual simulation finish
        int waited = 0;     // time units spent waiting (for aging)
        int promotions = 0; // aging boosts received
    }

    /**
     * Runs the EPS simulation.
     *
     * @param tickets   the processes to schedule
     * @param useAging  apply aging (true = EPS, false = plain priority baseline)
     * @param writeBack copy ST/CT/WT/TAT/RT/effectivePriority back onto the tickets
     * @return aggregate metrics for this run
     */
    public SimulationResult run(List<Ticket> tickets, boolean useAging, boolean writeBack) {
        SimulationResult result = new SimulationResult();
        if (tickets == null || tickets.isEmpty()) {
            return result;
        }

        int agingInterval = Math.max(1, settings.getAgingInterval());
        int agingBoost = Math.max(1, settings.getAgingBoost());
        int starvationThreshold = settings.getStarvationThreshold();

        List<Proc> procs = new ArrayList<>();
        int totalBurst = 0;
        for (Ticket t : tickets) {
            Proc p = new Proc();
            p.id = t.getId();
            p.at = Math.max(0, t.getArrivalTime());
            p.bt = Math.max(1, t.getBurstTime());      // a process must run at least 1 unit
            p.priority = t.getPriority() > 0 ? t.getPriority() : SeverityUtils.priorityFor(t.getSeverity());
            p.effPriority = p.priority;
            p.remaining = p.bt;
            totalBurst += p.bt;
            procs.add(p);
        }

        int n = procs.size();
        int time = 0;
        int completed = 0;
        long prevPid = -1;
        int contextSwitches = 0;

        // Safety bound: worst case is last-arrival + sum of all bursts.
        int maxArrival = procs.stream().mapToInt(p -> p.at).max().orElse(0);
        int guardLimit = maxArrival + totalBurst + n + 1;

        while (completed < n && time <= guardLimit) {
            // Build the ready set (arrived and not finished).
            Proc chosen = null;
            for (Proc p : procs) {
                if (p.at <= time && p.remaining > 0) {
                    if (chosen == null || betterThan(p, chosen)) {
                        chosen = p;
                    }
                }
            }

            if (chosen == null) {
                time++; // CPU idle - no process has arrived yet
                continue;
            }

            // First time this process touches the CPU -> record ST / response.
            if (chosen.start == -1) {
                chosen.start = time;
            }

            // Context switch: the CPU is handed to a different process.
            if (chosen.id != prevPid) {
                contextSwitches++;
            }

            // Age every OTHER ready process that is waiting this tick.
            if (useAging) {
                for (Proc p : procs) {
                    if (p != chosen && p.at <= time && p.remaining > 0) {
                        p.waited++;
                        if (p.waited % agingInterval == 0 && p.effPriority > 1) {
                            p.effPriority = Math.max(1, p.effPriority - agingBoost);
                            p.promotions++;
                        }
                    }
                }
            }

            // Execute one time unit.
            chosen.remaining--;
            time++;
            prevPid = chosen.id;

            if (chosen.remaining == 0) {
                chosen.finish = time;
                completed++;
            }
        }

        // ---- Per-process metrics (EPS convention, anchored to first start) ----
        double sumWT = 0, sumTAT = 0, sumResp = 0;
        int makespan = 0;
        int starved = 0;
        for (Proc p : procs) {
            int st = p.start < 0 ? p.at : p.start;
            double wt = st - p.at;          // WT = ST - AT
            double tat = wt + p.bt;         // TAT = WT + BT
            double ct = st + p.bt;          // CT = ST + BT
            sumWT += wt;
            sumTAT += tat;
            sumResp += wt;                  // response time = ST - AT
            if (wt > starvationThreshold) starved++;
            if (p.finish > makespan) makespan = p.finish;
        }

        result.avgWaitingTime = round2(sumWT / n);
        result.avgTurnaroundTime = round2(sumTAT / n);
        result.avgResponseTime = round2(sumResp / n);
        result.contextSwitches = contextSwitches;
        result.starvationCount = starved;
        result.makespan = makespan;
        result.cpuUtilization = makespan > 0 ? round2((totalBurst / (double) makespan) * 100.0) : 0.0;
        result.throughput = makespan > 0 ? round2(n / (double) makespan) : 0.0;

        if (writeBack) {
            // Index tickets by id for fast lookup.
            for (Ticket t : tickets) {
                for (Proc p : procs) {
                    if (p.id == t.getId()) {
                        int st = p.start < 0 ? p.at : p.start;
                        double wt = st - p.at;
                        t.setStartingTime(st);
                        t.setWaitingTime(wt);
                        t.setTurnaroundTime(wt + p.bt);
                        t.setCompletionTime(st + p.bt);
                        t.setResponseTime(wt);
                        t.setRemainingTime(0); // fully scheduled in the batch
                        t.setEffectivePriority(p.effPriority);
                        t.setPromotions(p.promotions);
                        t.setBoosted(p.promotions > 0);
                        t.setQueue(SeverityUtils.tierForPriority(p.effPriority));
                        t.setPriorityScore(p.effPriority); // legacy UI mirror
                        break;
                    }
                }
            }
        }

        return result;
    }

    /** Convenience: full EPS run that writes results back to the tickets. */
    public SimulationResult schedule(List<Ticket> tickets) {
        return run(tickets, true, true);
    }

    /**
     * Selection priority: lower effective priority number wins; ties broken by
     * smaller remaining burst, then earlier arrival, then lower id.
     */
    private boolean betterThan(Proc a, Proc b) {
        if (a.effPriority != b.effPriority) return a.effPriority < b.effPriority;
        if (a.remaining != b.remaining) return a.remaining < b.remaining;
        if (a.at != b.at) return a.at < b.at;
        return a.id < b.id;
    }

    /**
     * Orders a list of tickets the way the scheduler would pick them next:
     * by effective priority, then remaining burst, then arrival. Used by the
     * queue visualisation.
     */
    public List<Ticket> sortByPriority(List<Ticket> tickets) {
        tickets.sort(Comparator
                .comparingInt(Ticket::getEffectivePriority)
                .thenComparingDouble(Ticket::getRemainingTime)
                .thenComparingInt(Ticket::getArrivalTime)
                .thenComparingLong(Ticket::getId));
        return tickets;
    }

    /**
     * Selects the next WAITING ticket to dispatch (best effective priority).
     * Used by the "Process Next" action.
     */
    public Ticket selectNext(List<Ticket> tickets) {
        return tickets.stream()
                .filter(t -> "WAITING".equals(t.getStatus()))
                .min(Comparator
                        .comparingInt(Ticket::getEffectivePriority)
                        .thenComparingInt(Ticket::getArrivalTime)
                        .thenComparingLong(Ticket::getId))
                .orElse(null);
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
