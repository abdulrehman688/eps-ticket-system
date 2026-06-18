package com.ehps.controller;

import com.ehps.model.Metrics;
import com.ehps.service.MetricsService;
import com.ehps.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * MetricsController - Exposes aggregate performance metrics for the
 * Analytics page (Waiting, Turnaround, Response, CPU Utilization, Throughput,
 * Context Switches, Starvation Count, plus the no-aging baseline comparison).
 *
 *  GET /api/metrics
 */
@RestController
@RequestMapping("/api/metrics")
public class MetricsController {

    private final MetricsService metricsService;
    private final TicketService ticketService;

    public MetricsController(MetricsService metricsService, TicketService ticketService) {
        this.metricsService = metricsService;
        this.ticketService = ticketService;
    }

    @GetMapping
    public ResponseEntity<Metrics> getMetrics() {
        // Read path: compute fresh from the current process set in memory
        // (do NOT persist - a GET must not rewrite metrics.json).
        Metrics metrics = metricsService.computeMetrics(ticketService.getAllTickets());
        return ResponseEntity.ok(metrics);
    }
}
