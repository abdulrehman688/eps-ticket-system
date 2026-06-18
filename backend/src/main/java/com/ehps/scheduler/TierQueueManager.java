package com.ehps.scheduler;

import com.ehps.model.Settings;
import com.ehps.model.Ticket;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * TierQueueManager - Thin façade over the EPS (Enhanced Priority Scheduling)
 * engine, kept so existing callers/endpoints don't change.
 *
 * Tiers map directly to priority numbers for visualisation:
 *
 *   Tier1 -> priority 1 (highest)  ... Tier4 -> priority 4 (lowest)
 *
 * As aging lowers a process's effective priority number, it visually climbs
 * to a higher tier - the same "promotion" effect the UI already renders.
 *
 * Queue operations:
 *   - enqueue(ticket)
 *   - dequeue()
 *   - calculatePriority(tickets)   [runs the EPS simulation]
 *   - promote(tickets)             [aging is folded into the simulation]
 *   - sort(tickets)
 */
public class TierQueueManager {

    public static final String TIER_1 = "Tier1";
    public static final String TIER_2 = "Tier2";
    public static final String TIER_3 = "Tier3";
    public static final String TIER_4 = "Tier4";

    public static final List<String> TIER_ORDER = List.of(TIER_1, TIER_2, TIER_3, TIER_4);

    private final EPSEngine engine;

    public TierQueueManager(Settings settings) {
        this.engine = new EPSEngine(settings);
    }

    /**
     * enqueue() - Adds a new process to the schedule and re-runs the simulation.
     */
    public List<Ticket> enqueue(List<Ticket> allTickets, Ticket newTicket) {
        allTickets.add(newTicket);
        calculatePriority(allTickets);
        return allTickets;
    }

    /**
     * dequeue() - Marks the highest effective-priority WAITING process as
     * PROCESSING and returns it (null if none waiting).
     */
    public Ticket dequeue(List<Ticket> allTickets) {
        calculatePriority(allTickets);
        Ticket next = engine.selectNext(allTickets);
        if (next != null) {
            next.setStatus("PROCESSING");
            next.setStartedAt(System.currentTimeMillis());
        }
        return next;
    }

    /**
     * calculatePriority() - Runs the full preemptive EPS simulation (with aging)
     * and writes ST/CT/WT/TAT/RT/effectivePriority/tier back onto every process.
     */
    public List<Ticket> calculatePriority(List<Ticket> allTickets) {
        engine.schedule(allTickets);
        return allTickets;
    }

    /**
     * promote() - Aging is performed inside the simulation; this simply re-runs it.
     */
    public List<Ticket> promote(List<Ticket> allTickets) {
        engine.schedule(allTickets);
        return allTickets;
    }

    /**
     * sort() - Groups WAITING processes by tier (effective priority) and orders
     * each tier the way the scheduler would dispatch them. Used by the Queue
     * Visualization page.
     */
    public Map<String, List<Ticket>> sort(List<Ticket> allTickets) {
        Map<String, List<Ticket>> grouped = new LinkedHashMap<>();
        for (String tier : TIER_ORDER) {
            List<Ticket> tierTickets = allTickets.stream()
                    .filter(t -> tier.equals(t.getQueue()) && "WAITING".equals(t.getStatus()))
                    .collect(Collectors.toCollection(ArrayList::new));
            engine.sortByPriority(tierTickets);
            grouped.put(tier, tierTickets);
        }
        return grouped;
    }

    public EPSEngine getEngine() {
        return engine;
    }
}
