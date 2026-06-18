package com.ehps.dto;

import com.ehps.model.Metrics;
import com.ehps.model.Ticket;

import java.util.List;

/**
 * Aggregated response for the Dashboard page.
 */
public class DashboardResponse {

    private Metrics metrics;
    private List<Ticket> recentTickets;
    private List<Ticket> waitingTickets;

    public DashboardResponse() {}

    public DashboardResponse(Metrics metrics, List<Ticket> recentTickets, List<Ticket> waitingTickets) {
        this.metrics = metrics;
        this.recentTickets = recentTickets;
        this.waitingTickets = waitingTickets;
    }

    public Metrics getMetrics() { return metrics; }
    public void setMetrics(Metrics metrics) { this.metrics = metrics; }

    public List<Ticket> getRecentTickets() { return recentTickets; }
    public void setRecentTickets(List<Ticket> recentTickets) { this.recentTickets = recentTickets; }

    public List<Ticket> getWaitingTickets() { return waitingTickets; }
    public void setWaitingTickets(List<Ticket> waitingTickets) { this.waitingTickets = waitingTickets; }
}
