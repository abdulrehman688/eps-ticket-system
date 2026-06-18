package com.ehps.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Metrics Model - Stores aggregate scheduling performance metrics
 * Used to compare EHPS vs MQAPS (Multi-Queue Aging Priority Scheduling - baseline)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Metrics {

    private double avgTurnaroundTime;
    private double avgWaitingTime;
    private double avgResponseTime;
    private double throughput;
    private int starvationCount;
    private int contextSwitches;
    private double cpuUtilization;
    private int totalTickets;
    private int processedTickets;
    private int waitingTickets;
    private int queueLoadTier1;
    private int queueLoadTier2;
    private int queueLoadTier3;
    private int queueLoadTier4;

    // Baseline MQAPS values (static reference for comparison)
    private double mqapsTurnaround = 98.8;
    private double mqapsWaiting = 83.0;
    private int mqapsContextSwitches = 9;
    private double mqapsCpuUtilization = 84.0;

    public Metrics() {}

    public double getAvgTurnaroundTime() { return avgTurnaroundTime; }
    public void setAvgTurnaroundTime(double avgTurnaroundTime) { this.avgTurnaroundTime = avgTurnaroundTime; }

    public double getAvgWaitingTime() { return avgWaitingTime; }
    public void setAvgWaitingTime(double avgWaitingTime) { this.avgWaitingTime = avgWaitingTime; }

    public double getAvgResponseTime() { return avgResponseTime; }
    public void setAvgResponseTime(double avgResponseTime) { this.avgResponseTime = avgResponseTime; }

    public double getThroughput() { return throughput; }
    public void setThroughput(double throughput) { this.throughput = throughput; }

    public int getStarvationCount() { return starvationCount; }
    public void setStarvationCount(int starvationCount) { this.starvationCount = starvationCount; }

    public int getContextSwitches() { return contextSwitches; }
    public void setContextSwitches(int contextSwitches) { this.contextSwitches = contextSwitches; }

    public double getCpuUtilization() { return cpuUtilization; }
    public void setCpuUtilization(double cpuUtilization) { this.cpuUtilization = cpuUtilization; }

    public int getTotalTickets() { return totalTickets; }
    public void setTotalTickets(int totalTickets) { this.totalTickets = totalTickets; }

    public int getProcessedTickets() { return processedTickets; }
    public void setProcessedTickets(int processedTickets) { this.processedTickets = processedTickets; }

    public int getWaitingTickets() { return waitingTickets; }
    public void setWaitingTickets(int waitingTickets) { this.waitingTickets = waitingTickets; }

    public int getQueueLoadTier1() { return queueLoadTier1; }
    public void setQueueLoadTier1(int queueLoadTier1) { this.queueLoadTier1 = queueLoadTier1; }

    public int getQueueLoadTier2() { return queueLoadTier2; }
    public void setQueueLoadTier2(int queueLoadTier2) { this.queueLoadTier2 = queueLoadTier2; }

    public int getQueueLoadTier3() { return queueLoadTier3; }
    public void setQueueLoadTier3(int queueLoadTier3) { this.queueLoadTier3 = queueLoadTier3; }

    public int getQueueLoadTier4() { return queueLoadTier4; }
    public void setQueueLoadTier4(int queueLoadTier4) { this.queueLoadTier4 = queueLoadTier4; }

    public double getMqapsTurnaround() { return mqapsTurnaround; }
    public void setMqapsTurnaround(double mqapsTurnaround) { this.mqapsTurnaround = mqapsTurnaround; }

    public double getMqapsWaiting() { return mqapsWaiting; }
    public void setMqapsWaiting(double mqapsWaiting) { this.mqapsWaiting = mqapsWaiting; }

    public int getMqapsContextSwitches() { return mqapsContextSwitches; }
    public void setMqapsContextSwitches(int mqapsContextSwitches) { this.mqapsContextSwitches = mqapsContextSwitches; }

    public double getMqapsCpuUtilization() { return mqapsCpuUtilization; }
    public void setMqapsCpuUtilization(double mqapsCpuUtilization) { this.mqapsCpuUtilization = mqapsCpuUtilization; }
}
