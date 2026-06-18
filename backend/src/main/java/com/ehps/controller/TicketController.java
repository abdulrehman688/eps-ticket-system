package com.ehps.controller;

import com.ehps.dto.TicketRequest;
import com.ehps.model.Ticket;
import com.ehps.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * TicketController - REST API endpoints for ticket lifecycle operations.
 *
 *  POST /api/tickets/create        -> Create a new ticket
 *  GET  /api/tickets/waiting        -> Get all waiting tickets (sorted by EHPS score)
 *  GET  /api/tickets/next           -> Dequeue and process the next ticket
 *  PUT  /api/tickets/{id}/resolve   -> Mark a ticket as resolved
 *  GET  /api/tickets                -> Get all tickets
 *  GET  /api/tickets/{id}           -> Get a single ticket by ID
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping("/create")
    public ResponseEntity<Ticket> createTicket(@RequestBody TicketRequest request) {
        Ticket ticket = ticketService.createTicket(request);
        return ResponseEntity.ok(ticket);
    }

    @GetMapping("/waiting")
    public ResponseEntity<List<Ticket>> getWaitingTickets() {
        return ResponseEntity.ok(ticketService.getWaitingTickets());
    }

    @GetMapping("/next")
    public ResponseEntity<?> getNextTicket() {
        return ticketService.dequeueNext()
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.ok(Map.of("message", "No waiting tickets in queue")));
    }

    @PutMapping("/{id}/resolve")
    public ResponseEntity<?> resolveTicket(@PathVariable long id) {
        return ticketService.resolveTicket(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Ticket>> getAllTickets() {
        return ResponseEntity.ok(ticketService.getAllTickets());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTicketById(@PathVariable long id) {
        return ticketService.getTicketById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
