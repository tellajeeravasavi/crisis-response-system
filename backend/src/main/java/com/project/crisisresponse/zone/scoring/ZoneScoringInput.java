package com.project.crisisresponse.zone.scoring;

import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.RoadAccessibility;

/** Plain input for the scorer, so the algorithm has no dependency on JPA entities or HTTP. */
public record ZoneScoringInput(
        Severity severity,
        int population,
        int vulnerablePopulation,
        RoadAccessibility roadAccessibility,
        int nearbyHospitals,
        int nearbyShelters
) {
}
