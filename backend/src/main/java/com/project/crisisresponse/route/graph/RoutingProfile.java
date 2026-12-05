package com.project.crisisresponse.route.graph;

import com.project.crisisresponse.route.RiskLevel;

/**
 * Who is travelling. Risky roads cost more travel time, and more so for ambulances
 * (they carry patients) than for rescue teams.
 */
public enum RoutingProfile {
    AMBULANCE(1.0, 1.3, 2.0),
    RESCUE_TEAM(1.0, 1.15, 1.4);

    private final double low;
    private final double medium;
    private final double high;

    RoutingProfile(double low, double medium, double high) {
        this.low = low;
        this.medium = medium;
        this.high = high;
    }

    public double multiplier(RiskLevel risk) {
        return switch (risk) {
            case LOW -> low;
            case MEDIUM -> medium;
            case HIGH -> high;
        };
    }
}
