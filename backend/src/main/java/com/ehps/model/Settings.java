package com.ehps.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Settings Model - Configurable algorithm parameters
 * Allows tuning of the EPS aging behavior without recompiling.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Settings {

    // ---- Enhanced Priority Scheduling (EPS) aging parameters ----
    // Every `agingInterval` time units a process spends WAITING, its effective
    // priority improves by `agingBoost` (priority number decreases, min 1).
    // A process whose waiting time exceeds `starvationThreshold` is counted as
    // (would-be) starved for reporting purposes.
    private int agingInterval = 5;
    private int agingBoost = 1;
    private int starvationThreshold = 12;

    // ---- Legacy EHPS weights (no longer used by the scheduler; kept so old
    // settings.json files still deserialize cleanly) ----
    private double weightBasePriority = 0.35;
    private double weightCustomerValue = 0.20;
    private double weightWaitingFactor = 0.25;
    private double weightAgingScore = 0.15;
    private double weightQueueOptimization = 0.05;

    // Aging thresholds (ms) - if waitingTime exceeds this, ticket gets promoted one tier
    private long agingThresholdTier4 = 24 * 60 * 60 * 1000L; // 24 hr
    private long agingThresholdTier3 = 4 * 60 * 60 * 1000L;  // 4 hr
    private long agingThresholdTier2 = 60 * 60 * 1000L;      // 1 hr

    // Target times per tier (ms) - used for waiting factor normalization
    private long targetTier1 = 15 * 60 * 1000L;       // 15 min
    private long targetTier2 = 60 * 60 * 1000L;       // 1 hr
    private long targetTier3 = 4 * 60 * 60 * 1000L;   // 4 hr
    private long targetTier4 = 24 * 60 * 60 * 1000L;  // 24 hr

    public Settings() {}

    public int getAgingInterval() { return agingInterval; }
    public void setAgingInterval(int agingInterval) { this.agingInterval = agingInterval; }

    public int getAgingBoost() { return agingBoost; }
    public void setAgingBoost(int agingBoost) { this.agingBoost = agingBoost; }

    public int getStarvationThreshold() { return starvationThreshold; }
    public void setStarvationThreshold(int starvationThreshold) { this.starvationThreshold = starvationThreshold; }

    public double getWeightBasePriority() { return weightBasePriority; }
    public void setWeightBasePriority(double weightBasePriority) { this.weightBasePriority = weightBasePriority; }

    public double getWeightCustomerValue() { return weightCustomerValue; }
    public void setWeightCustomerValue(double weightCustomerValue) { this.weightCustomerValue = weightCustomerValue; }

    public double getWeightWaitingFactor() { return weightWaitingFactor; }
    public void setWeightWaitingFactor(double weightWaitingFactor) { this.weightWaitingFactor = weightWaitingFactor; }

    public double getWeightAgingScore() { return weightAgingScore; }
    public void setWeightAgingScore(double weightAgingScore) { this.weightAgingScore = weightAgingScore; }

    public double getWeightQueueOptimization() { return weightQueueOptimization; }
    public void setWeightQueueOptimization(double weightQueueOptimization) { this.weightQueueOptimization = weightQueueOptimization; }

    public long getAgingThresholdTier4() { return agingThresholdTier4; }
    public void setAgingThresholdTier4(long agingThresholdTier4) { this.agingThresholdTier4 = agingThresholdTier4; }

    public long getAgingThresholdTier3() { return agingThresholdTier3; }
    public void setAgingThresholdTier3(long agingThresholdTier3) { this.agingThresholdTier3 = agingThresholdTier3; }

    public long getAgingThresholdTier2() { return agingThresholdTier2; }
    public void setAgingThresholdTier2(long agingThresholdTier2) { this.agingThresholdTier2 = agingThresholdTier2; }

    public long getTargetTier1() { return targetTier1; }
    public void setTargetTier1(long targetTier1) { this.targetTier1 = targetTier1; }

    public long getTargetTier2() { return targetTier2; }
    public void setTargetTier2(long targetTier2) { this.targetTier2 = targetTier2; }

    public long getTargetTier3() { return targetTier3; }
    public void setTargetTier3(long targetTier3) { this.targetTier3 = targetTier3; }

    public long getTargetTier4() { return targetTier4; }
    public void setTargetTier4(long targetTier4) { this.targetTier4 = targetTier4; }
}
