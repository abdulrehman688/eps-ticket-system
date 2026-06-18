package com.ehps.service;

import com.ehps.model.Agent;
import com.ehps.repository.AgentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * AgentService - Manages support agents (CPU core analogy) for the
 * Admin Dashboard's "Assign Agents" functionality.
 */
@Service
public class AgentService {

    private final AgentRepository agentRepository;

    public AgentService(AgentRepository agentRepository) {
        this.agentRepository = agentRepository;
    }

    public List<Agent> getAllAgents() {
        return agentRepository.findAll();
    }

    public Optional<Agent> assignAgentToTicket(long agentId, long ticketId) {
        Optional<Agent> agentOpt = agentRepository.findById(agentId);
        agentOpt.ifPresent(agent -> {
            agent.setStatus("BUSY");
            agent.setCurrentTicketId(ticketId);
            agentRepository.save(agent);
        });
        return agentOpt;
    }

    public Optional<Agent> setAgentStatus(long agentId, String status) {
        Optional<Agent> agentOpt = agentRepository.findById(agentId);
        agentOpt.ifPresent(agent -> {
            agent.setStatus(status);
            if ("AVAILABLE".equals(status) || "OFFLINE".equals(status)) {
                agent.setCurrentTicketId(0);
            }
            agentRepository.save(agent);
        });
        return agentOpt;
    }
}
