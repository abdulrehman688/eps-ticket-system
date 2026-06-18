package com.ehps.dto;

import com.ehps.model.Ticket;

import java.util.List;

/**
 * Represents the snapshot of a single tier queue for visualization.
 */
public class QueueSnapshot {

    private String tierName;     // Tier1, Tier2, Tier3, Tier4
    private String label;        // Critical, High, Medium, Low
    private long targetTimeMs;   // Target processing time for this tier
    private List<Ticket> tickets;

    public QueueSnapshot() {}

    public QueueSnapshot(String tierName, String label, long targetTimeMs, List<Ticket> tickets) {
        this.tierName = tierName;
        this.label = label;
        this.targetTimeMs = targetTimeMs;
        this.tickets = tickets;
    }

    public String getTierName() { return tierName; }
    public void setTierName(String tierName) { this.tierName = tierName; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public long getTargetTimeMs() { return targetTimeMs; }
    public void setTargetTimeMs(long targetTimeMs) { this.targetTimeMs = targetTimeMs; }

    public List<Ticket> getTickets() { return tickets; }
    public void setTickets(List<Ticket> tickets) { this.tickets = tickets; }
}
