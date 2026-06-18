package com.ehps.controller;

import com.ehps.dto.DashboardResponse;
import com.ehps.model.Metrics;
import com.ehps.model.Ticket;
import com.ehps.service.MetricsService;
import com.ehps.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/**
 * DashboardController - Aggregated endpoint for the main Dashboard page.
 *
 *  GET /api/dashboard
 *
 * Returns: metrics summary, the 5 most recently created tickets, and
 * the current waiting queue (sorted by EHPS priority).
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TicketService ticketService;
    private final MetricsService metricsService;

    public DashboardController(TicketService ticketService, MetricsService metricsService) {
        this.ticketService = ticketService;
        this.metricsService = metricsService;
    }

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard() {
        List<Ticket> allTickets = ticketService.getAllTickets();

        List<Ticket> recent = allTickets.stream()
                .sorted(Comparator.comparingLong(Ticket::getCreatedAt).reversed())
                .limit(5)
                .toList();

        List<Ticket> waiting = ticketService.getWaitingTickets();

        // Read path: compute metrics in memory only, do NOT persist (a GET must
        // not write metrics.json, or file watchers reload the page endlessly).
        Metrics metrics = metricsService.computeMetrics(ticketService.getAllTickets());

        DashboardResponse response = new DashboardResponse(
                metrics,
                recent,
                waiting
        );

        return ResponseEntity.ok(response);
    }
}
