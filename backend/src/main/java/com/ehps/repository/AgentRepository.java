package com.ehps.repository;

import com.ehps.model.Agent;
import com.ehps.storage.JsonFileStore;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * AgentRepository - Handles persistence of Agent entities to agents.json
 */
@Repository
public class AgentRepository {

    private static final String FILE_NAME = "agents.json";
    private final JsonFileStore store;

    public AgentRepository(JsonFileStore store) {
        this.store = store;
        seedIfEmpty();
    }

    private void seedIfEmpty() {
        List<Agent> agents = findAll();
        if (agents.isEmpty()) {
            List<Agent> seed = new ArrayList<>();
            seed.add(new Agent(1, "Agent Smith", "AVAILABLE"));
            seed.add(new Agent(2, "Agent Johnson", "AVAILABLE"));
            seed.add(new Agent(3, "Agent Lee", "AVAILABLE"));
            store.writeList(FILE_NAME, seed);
        }
    }

    public List<Agent> findAll() {
        return store.readList(FILE_NAME, Agent.class);
    }

    public Optional<Agent> findById(long id) {
        return findAll().stream().filter(a -> a.getId() == id).findFirst();
    }

    public Optional<Agent> findFirstAvailable() {
        return findAll().stream().filter(a -> "AVAILABLE".equals(a.getStatus())).findFirst();
    }

    public Agent save(Agent agent) {
        List<Agent> all = findAll();
        boolean updated = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == agent.getId()) {
                all.set(i, agent);
                updated = true;
                break;
            }
        }
        if (!updated) {
            all.add(agent);
        }
        store.writeList(FILE_NAME, all);
        return agent;
    }

    public void saveAll(List<Agent> agents) {
        store.writeList(FILE_NAME, agents);
    }
}
