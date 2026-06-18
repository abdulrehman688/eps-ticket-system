package com.ehps.service;

import com.ehps.dto.TicketRequest;
import com.ehps.model.Agent;
import com.ehps.model.Settings;
import com.ehps.model.Ticket;
import com.ehps.repository.AgentRepository;
import com.ehps.repository.SettingsRepository;
import com.ehps.repository.TicketRepository;
import com.ehps.scheduler.TierQueueManager;
import com.ehps.utils.SeverityUtils;
import com.ehps.websocket.QueueWebSocketHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * TicketService - Core business logic for ticket lifecycle management.
 *
 * Responsibilities:
 *  - Create new tickets (assign base priority + initial tier from severity)
 *  - Recalculate EHPS priority scores (delegated to TierQueueManager/EHPSEngine)
 *  - Dequeue the next ticket for processing (assign to an available agent)
 *  - Resolve tickets and update aggregate metrics
 *  - Broadcast real-time updates via WebSocket
 */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final AgentRepository agentRepository;
    private final SettingsRepository settingsRepository;
    private final MetricsService metricsService;
    private final QueueWebSocketHandler webSocketHandler;

    public TicketService(TicketRepository ticketRepository,
                          AgentRepository agentRepository,
                          SettingsRepository settingsRepository,
                          MetricsService metricsService,
                          QueueWebSocketHandler webSocketHandler) {
        this.ticketRepository = ticketRepository;
        this.agentRepository = agentRepository;
        this.settingsRepository = settingsRepository;
        this.metricsService = metricsService;
        this.webSocketHandler = webSocketHandler;
    }

    private TierQueueManager queueManager() {
        Settings settings = settingsRepository.get();
        return new TierQueueManager(settings);
    }

    /**
     * Creates a new ticket from the incoming request, assigns its EPS process
     * attributes (arrival time, burst time, priority from severity), runs the
     * scheduler, persists it, and broadcasts updates.
     */
    public Ticket createTicket(TicketRequest request) {
        long id = ticketRepository.nextId();
        String severity = request.getSeverity() != null ? request.getSeverity().toUpperCase() : "LOW";
        int basePriority = SeverityUtils.basePriorityFor(severity);
        String initialTier = SeverityUtils.initialTierFor(severity);
        int priority = SeverityUtils.priorityFor(severity);

        List<Ticket> allTickets = ticketRepository.findAll();

        // Burst time: use the request value, else a sensible default.
        int burstTime = request.getBurstTime() > 0 ? request.getBurstTime() : 4;
        // Arrival time: use the request value, else the next sequential arrival
        // so freshly-created processes line up after the existing batch.
        int arrivalTime = request.getArrivalTime() >= 0 && request.getArrivalTime() > 0
                ? request.getArrivalTime()
                : allTickets.size();

        Ticket ticket = new Ticket(
                id,
                request.getCustomer(),
                clamp(request.getCustomerValue(), 1, 10),
                request.getIssueType(),
                request.getDescription(),
                severity,
                basePriority,
                initialTier,
                arrivalTime,
                burstTime,
                priority
        );

        TierQueueManager manager = queueManager();
        manager.enqueue(allTickets, ticket);
        ticketRepository.saveAll(allTickets);

        metricsService.recalculateMetrics(allTickets);

        webSocketHandler.broadcast("QUEUE_UPDATE", manager.sort(allTickets));
        webSocketHandler.broadcast("PRIORITY_UPDATED", ticket);
        webSocketHandler.broadcast("DASHBOARD_REFRESH", metricsService.getMetrics());

        return ticket;
    }

    /**
     * Returns all WAITING tickets, sorted by priority within their tiers,
     * after recalculating EHPS scores and applying aging promotions.
     */
    public List<Ticket> getWaitingTickets() {
        List<Ticket> allTickets = ticketRepository.findAll();
        TierQueueManager manager = queueManager();
        // Recalculate scores/aging IN MEMORY only - this is a read path, so we
        // must NOT persist here. Writing tickets.json on every GET caused file
        // watchers (e.g. Live Server) to reload the page in an endless loop.
        manager.calculatePriority(allTickets);

        return allTickets.stream()
                .filter(t -> "WAITING".equals(t.getStatus()))
                .sorted(Comparator
                        .comparingInt(Ticket::getEffectivePriority)   // lower number = higher priority
                        .thenComparingDouble(Ticket::getRemainingTime)
                        .thenComparingInt(Ticket::getArrivalTime))
                .toList();
    }

    /**
     * Dequeues the highest-priority ticket, assigns it to an available
     * agent, marks it PROCESSING, persists, and broadcasts updates.
     */
    public Optional<Ticket> dequeueNext() {
        List<Ticket> allTickets = ticketRepository.findAll();
        TierQueueManager manager = queueManager();

        Ticket next = manager.dequeue(allTickets);
        if (next == null) {
            ticketRepository.saveAll(allTickets);
            return Optional.empty();
        }

        // Assign to an available agent (CPU core analogy)
        Optional<Agent> agentOpt = agentRepository.findFirstAvailable();
        if (agentOpt.isPresent()) {
            Agent agent = agentOpt.get();
            agent.setStatus("BUSY");
            agent.setCurrentTicketId(next.getId());
            agentRepository.save(agent);
            next.setAssignedAgent(agent.getName());
        }

        ticketRepository.saveAll(allTickets);
        metricsService.incrementContextSwitch();
        metricsService.recalculateMetrics(allTickets);

        webSocketHandler.broadcast("QUEUE_UPDATE", manager.sort(allTickets));
        webSocketHandler.broadcast("TICKET_PROCESSED", next);
        webSocketHandler.broadcast("DASHBOARD_REFRESH", metricsService.getMetrics());

        return Optional.of(next);
    }

    /**
     * Marks a ticket as RESOLVED, computes its turnaround time, frees up
     * the assigned agent, updates metrics, and broadcasts updates.
     */
    public Optional<Ticket> resolveTicket(long id) {
        List<Ticket> allTickets = ticketRepository.findAll();
        Optional<Ticket> ticketOpt = allTickets.stream().filter(t -> t.getId() == id).findFirst();

        if (ticketOpt.isEmpty()) {
            return Optional.empty();
        }

        Ticket ticket = ticketOpt.get();
        long now = Instant.now().toEpochMilli();
        ticket.setStatus("RESOLVED");
        ticket.setResolvedAt(now);
        ticket.setTurnaroundTime(now - ticket.getCreatedAt());

        // Free up the assigned agent
        if (ticket.getAssignedAgent() != null) {
            agentRepository.findAll().stream()
                    .filter(a -> a.getCurrentTicketId() == ticket.getId())
                    .findFirst()
                    .ifPresent(agent -> {
                        agent.setStatus("AVAILABLE");
                        agent.setCurrentTicketId(0);
                        agent.setResolvedCount(agent.getResolvedCount() + 1);
                        agentRepository.save(agent);
                    });
        }

        TierQueueManager manager = queueManager();
        manager.calculatePriority(allTickets);
        ticketRepository.saveAll(allTickets);

        metricsService.recalculateMetrics(allTickets);

        webSocketHandler.broadcast("QUEUE_UPDATE", manager.sort(allTickets));
        webSocketHandler.broadcast("TICKET_PROCESSED", ticket);
        webSocketHandler.broadcast("DASHBOARD_REFRESH", metricsService.getMetrics());

        return Optional.of(ticket);
    }

    /**
     * Returns all tickets with their EPS schedule metrics (ST/CT/WT/TAT/RT)
     * computed in memory. Read path - does NOT persist.
     */
    public List<Ticket> getAllTickets() {
        List<Ticket> allTickets = ticketRepository.findAll();
        queueManager().calculatePriority(allTickets);
        return allTickets;
    }

    /**
     * Returns a single ticket with its EPS schedule metrics computed in memory
     * (the simulation must run over the whole batch to derive this process's
     * start time, waiting time, etc.). Read path - does NOT persist.
     */
    public Optional<Ticket> getTicketById(long id) {
        List<Ticket> allTickets = ticketRepository.findAll();
        queueManager().calculatePriority(allTickets);
        return allTickets.stream().filter(t -> t.getId() == id).findFirst();
    }

    public TierQueueManager getQueueManager() {
        return queueManager();
    }

    private int tierRank(String tier) {
        switch (tier) {
            case "Tier1": return 1;
            case "Tier2": return 2;
            case "Tier3": return 3;
            case "Tier4": return 4;
            default: return 5;
        }
    }

    private int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
