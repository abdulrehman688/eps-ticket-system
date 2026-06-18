package com.ehps.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/**
 * Ticket Model - Represents a Support Ticket, treated as a "Process" in the
 * Enhanced Priority Scheduling (EPS) simulator.
 *
 * Classical scheduling fields (EPS):
 *  - arrivalTime (AT)       -> when the process enters the ready queue
 *  - burstTime (BT)         -> total CPU time the process needs
 *  - priority               -> original static priority (LOWER number = HIGHER priority)
 *  - effectivePriority      -> priority after aging (used for scheduling decisions)
 *  - startingTime (ST)      -> time the process FIRST starts executing
 *  - completionTime (CT)    -> ST + BT (per the EPS metric convention)
 *  - waitingTime (WT)       -> ST - AT
 *  - turnaroundTime (TAT)   -> WT + BT
 *  - remainingTime (RT)     -> burst left to execute (0 once finished)
 *  - responseTime           -> ST - AT (time to first run)
 *  - promotions             -> number of aging boosts received (anti-starvation)
 *  - queue                  -> Tier derived from effectivePriority (Tier1..Tier4)
 *  - status                 -> WAITING, PROCESSING, RESOLVED
 *
 * Ticket-theme fields (customer, customerValue, severity, issueType) are kept
 * for presentation only; they no longer affect the scheduling decision (the
 * EPS spec forbids customer/queue/weighted scoring).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Ticket {

    private long id;
    private String customer;
    private int customerValue;       // 1 - 10 (10 = VIP) - presentation only
    private String issueType;
    private String description;
    private String severity;         // CRITICAL, HIGH, MEDIUM, LOW
    private int basePriority;        // legacy display field (kept for compatibility)

    // ---- Classical EPS process attributes ----
    private int arrivalTime;         // AT - discrete time units
    private int burstTime;           // BT - discrete time units
    private int priority;            // original priority (1 = highest)
    private int effectivePriority;   // priority after aging (1 = highest)
    private double startingTime;     // ST - first execution start (-1 = not started)
    private double completionTime;   // CT = ST + BT
    private double remainingTime;    // RT - burst remaining
    private double responseTime;     // ST - AT

    private String queue;            // Tier1, Tier2, Tier3, Tier4 (from effectivePriority)
    private String status;           // WAITING, PROCESSING, RESOLVED

    private double waitingTime;      // WT = ST - AT
    private double agingScore;       // legacy field (unused by EPS, kept for compatibility)
    private double queueOptimization;// legacy field (unused by EPS, kept for compatibility)
    private double priorityScore;    // mirror of effectivePriority for legacy UI

    private long createdAt;          // epoch millis
    private long startedAt;          // epoch millis - when processing began
    private long resolvedAt;         // epoch millis - when resolved
    private double turnaroundTime;   // TAT = WT + BT

    private int promotions;          // number of aging boosts (aging events)
    private boolean boosted;         // true if currently boosted due to aging

    private String assignedAgent;

    public Ticket() {
    }

    public Ticket(long id, String customer, int customerValue, String issueType,
                   String description, String severity, int basePriority, String queue,
                   int arrivalTime, int burstTime, int priority) {
        this.id = id;
        this.customer = customer;
        this.customerValue = customerValue;
        this.issueType = issueType;
        this.description = description;
        this.severity = severity;
        this.basePriority = basePriority;
        this.queue = queue;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;
        this.effectivePriority = priority;
        this.remainingTime = burstTime;
        this.startingTime = -1;
        this.status = "WAITING";
        this.createdAt = Instant.now().toEpochMilli();
        this.promotions = 0;
        this.boosted = false;
        this.assignedAgent = null;
    }

    // ---------- Getters & Setters ----------

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCustomer() { return customer; }
    public void setCustomer(String customer) { this.customer = customer; }

    public int getCustomerValue() { return customerValue; }
    public void setCustomerValue(int customerValue) { this.customerValue = customerValue; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public int getBasePriority() { return basePriority; }
    public void setBasePriority(int basePriority) { this.basePriority = basePriority; }

    public int getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(int arrivalTime) { this.arrivalTime = arrivalTime; }

    public int getBurstTime() { return burstTime; }
    public void setBurstTime(int burstTime) { this.burstTime = burstTime; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public int getEffectivePriority() { return effectivePriority; }
    public void setEffectivePriority(int effectivePriority) { this.effectivePriority = effectivePriority; }

    public double getStartingTime() { return startingTime; }
    public void setStartingTime(double startingTime) { this.startingTime = startingTime; }

    public double getCompletionTime() { return completionTime; }
    public void setCompletionTime(double completionTime) { this.completionTime = completionTime; }

    public double getRemainingTime() { return remainingTime; }
    public void setRemainingTime(double remainingTime) { this.remainingTime = remainingTime; }

    public double getResponseTime() { return responseTime; }
    public void setResponseTime(double responseTime) { this.responseTime = responseTime; }

    public String getQueue() { return queue; }
    public void setQueue(String queue) { this.queue = queue; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getWaitingTime() { return waitingTime; }
    public void setWaitingTime(double waitingTime) { this.waitingTime = waitingTime; }

    public double getAgingScore() { return agingScore; }
    public void setAgingScore(double agingScore) { this.agingScore = agingScore; }

    public double getQueueOptimization() { return queueOptimization; }
    public void setQueueOptimization(double queueOptimization) { this.queueOptimization = queueOptimization; }

    public double getPriorityScore() { return priorityScore; }
    public void setPriorityScore(double priorityScore) { this.priorityScore = priorityScore; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getStartedAt() { return startedAt; }
    public void setStartedAt(long startedAt) { this.startedAt = startedAt; }

    public long getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(long resolvedAt) { this.resolvedAt = resolvedAt; }

    public double getTurnaroundTime() { return turnaroundTime; }
    public void setTurnaroundTime(double turnaroundTime) { this.turnaroundTime = turnaroundTime; }

    public int getPromotions() { return promotions; }
    public void setPromotions(int promotions) { this.promotions = promotions; }

    public boolean isBoosted() { return boosted; }
    public void setBoosted(boolean boosted) { this.boosted = boosted; }

    public String getAssignedAgent() { return assignedAgent; }
    public void setAssignedAgent(String assignedAgent) { this.assignedAgent = assignedAgent; }
}
