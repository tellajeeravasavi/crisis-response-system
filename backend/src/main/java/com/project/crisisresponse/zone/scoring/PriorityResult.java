package com.project.crisisresponse.zone.scoring;

import com.project.crisisresponse.zone.PriorityClass;

/** The total score plus the points each factor contributed (this is what makes it explainable). */
public record PriorityResult(
        double severityPoints,
        double populationPoints,
        double vulnerabilityPoints,
        double accessibilityPoints,
        double facilityPoints,
        double totalScore,
        PriorityClass priorityClass
) {
}
