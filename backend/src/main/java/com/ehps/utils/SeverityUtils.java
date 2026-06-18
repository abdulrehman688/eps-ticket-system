package com.ehps.utils;

import java.util.Map;

/**
 * SeverityUtils - Maps human-readable severity levels to:
 *  - Base priority scores (1-100)
 *  - Initial tier assignment (Tier1-Tier4)
 */
public class SeverityUtils {

    private static final Map<String, Integer> BASE_PRIORITY_MAP = Map.of(
            "CRITICAL", 95,
            "HIGH", 75,
            "MEDIUM", 50,
            "LOW", 25
    );

    private static final Map<String, String> TIER_MAP = Map.of(
            "CRITICAL", "Tier1",
            "HIGH", "Tier2",
            "MEDIUM", "Tier3",
            "LOW", "Tier4"
    );

    /**
     * Classical scheduling priority for a severity.
     * LOWER number = HIGHER priority (CRITICAL = 1 is the most urgent).
     */
    private static final Map<String, Integer> PRIORITY_MAP = Map.of(
            "CRITICAL", 1,
            "HIGH", 2,
            "MEDIUM", 3,
            "LOW", 4
    );

    public static int basePriorityFor(String severity) {
        if (severity == null) return 25;
        return BASE_PRIORITY_MAP.getOrDefault(severity.toUpperCase(), 25);
    }

    public static String initialTierFor(String severity) {
        if (severity == null) return "Tier4";
        return TIER_MAP.getOrDefault(severity.toUpperCase(), "Tier4");
    }

    /**
     * Maps a severity to its EPS priority number (1 = highest, 4 = lowest).
     */
    public static int priorityFor(String severity) {
        if (severity == null) return 4;
        return PRIORITY_MAP.getOrDefault(severity.toUpperCase(), 4);
    }

    /**
     * Maps an (effective) priority number to a tier name for visualization.
     * Priority 1 -> Tier1 (top) ... priority 4 -> Tier4. Clamped to 1..4.
     */
    public static String tierForPriority(int priority) {
        int p = Math.max(1, Math.min(4, priority));
        return "Tier" + p;
    }

    /**
     * Returns the tier label (Critical, High, Medium, Low) for a given tier name.
     */
    public static String tierLabel(String tierName) {
        switch (tierName) {
            case "Tier1": return "Critical";
            case "Tier2": return "High";
            case "Tier3": return "Medium";
            case "Tier4": return "Low";
            default: return "Unknown";
        }
    }

    /**
     * Returns the next higher tier (promotion target) for aging.
     * Tier4 -> Tier3 -> Tier2 -> Tier1. Tier1 cannot be promoted further.
     */
    public static String promotedTier(String currentTier) {
        switch (currentTier) {
            case "Tier4": return "Tier3";
            case "Tier3": return "Tier2";
            case "Tier2": return "Tier1";
            default: return "Tier1";
        }
    }
}
