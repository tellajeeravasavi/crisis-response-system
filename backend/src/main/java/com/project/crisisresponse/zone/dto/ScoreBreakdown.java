package com.project.crisisresponse.zone.dto;

public record ScoreBreakdown(
        double severityPoints,
        double populationPoints,
        double vulnerabilityPoints,
        double accessibilityPoints,
        double facilityScarcityPoints
) {
}
