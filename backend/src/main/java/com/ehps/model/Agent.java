package com.ehps.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Agent Model - Represents a Support Agent (analogous to a "CPU Core")
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Agent {

    private long id;
    private String name;
    private String status;       // AVAILABLE, BUSY, OFFLINE
    private long currentTicketId; // 0 if none
    private int resolvedCount;

    public Agent() {}

    public Agent(long id, String name, String status) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.currentTicketId = 0;
        this.resolvedCount = 0;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCurrentTicketId() { return currentTicketId; }
    public void setCurrentTicketId(long currentTicketId) { this.currentTicketId = currentTicketId; }

    public int getResolvedCount() { return resolvedCount; }
    public void setResolvedCount(int resolvedCount) { this.resolvedCount = resolvedCount; }
}
