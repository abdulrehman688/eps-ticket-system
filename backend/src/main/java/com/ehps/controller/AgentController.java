package com.ehps.controller;

import com.ehps.model.Agent;
import com.ehps.service.AgentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * AgentController - REST API endpoints for the Admin Dashboard's
 * agent management functionality.
 *
 *  GET  /api/agents                    -> list all agents
 *  PUT  /api/agents/{id}/assign        -> assign agent to a ticket
 *  PUT  /api/agents/{id}/status        -> update agent status
 */
@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public ResponseEntity<List<Agent>> getAllAgents() {
        return ResponseEntity.ok(agentService.getAllAgents());
    }

    @PutMapping("/{id}/assign")
    public ResponseEntity<?> assignAgent(@PathVariable long id, @RequestBody Map<String, Long> body) {
        long ticketId = body.getOrDefault("ticketId", 0L);
        return agentService.assignAgentToTicket(id, ticketId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> setStatus(@PathVariable long id, @RequestBody Map<String, String> body) {
        String status = body.getOrDefault("status", "AVAILABLE");
        return agentService.setAgentStatus(id, status)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
