package com.project.crisisresponse.allocation.engine;

import org.springframework.stereotype.Component;

/**
 * Transparent planning assumptions (documented so they can be questioned and tuned):
 * - patients      = the larger of the entered medical requirement, 10% of vulnerable people, 0.5% of population
 * - ambulances    = one per 25 patients over the response window (at least 1)
 * - rescue teams  = one per 40 people needing rescue (at least 1 when anyone needs rescue)
 * - medical units = one stock unit per 5 patients
 * - displaced     = the larger of the vulnerable people and 30% of the population (need a shelter)
 * - food / water  = the quantities entered for the zone
 */
@Component
public class RuleBasedDemandEstimator implements DemandEstimator {

    static final double PATIENTS_PER_AMBULANCE = 25.0;
    static final double PEOPLE_PER_RESCUE_TEAM = 40.0;
    static final double PATIENTS_PER_MEDICAL_UNIT = 5.0;
    static final double DISPLACEMENT_RATE = 0.30;

    @Override
    public AllocationModel.ZoneDemand estimate(AllocationModel.ZoneInfo zone) {
        int patients = Math.max(zone.medicalRequirement(),
                Math.max((int) Math.ceil(zone.vulnerablePopulation() * 0.10),
                        (int) Math.ceil(zone.population() * 0.005)));
        patients = Math.max(patients, 1);

        int ambulances = Math.max(1, (int) Math.ceil(patients / PATIENTS_PER_AMBULANCE));
        int teams = zone.rescueRequirement() > 0
                ? Math.max(1, (int) Math.ceil(zone.rescueRequirement() / PEOPLE_PER_RESCUE_TEAM)) : 0;
        int medicalUnits = (int) Math.ceil(patients / PATIENTS_PER_MEDICAL_UNIT);
        int displaced = Math.min(zone.population(), Math.max(zone.vulnerablePopulation(),
                (int) Math.ceil(zone.population() * DISPLACEMENT_RATE)));

        return new AllocationModel.ZoneDemand(patients, displaced, ambulances, teams, medicalUnits,
                zone.foodRequirement(), zone.waterRequirement());
    }
}
