package com.project.crisisresponse.responseplan;

import com.fasterxml.jackson.core.type.TypeReference;
import com.project.crisisresponse.common.JsonSupport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the "Explain Plan" text from the structured data stored with the plan. Every number in the
 * text comes from stored facts; nothing is estimated or invented. (Phase 11 can let an LLM rephrase this
 * text, but the facts always come from here.)
 */
@Component
public class PlanExplainer {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() { };

    private final JsonSupport json;

    public PlanExplainer(JsonSupport json) {
        this.json = json;
    }

    public ResponsePlanDtos.Explanation explain(ResponsePlan plan) {
        List<ResponsePlanDtos.ZoneExplanation> zones = new ArrayList<>();
        List<String> order = new ArrayList<>();
        for (ResponsePlanItem item : plan.getItems()) {
            ItemRationale rationale = json.read(item.getRationaleJson(), ItemRationale.class);
            zones.add(explainItem(item, rationale));
            order.add(item.getZoneName());
        }
        StringBuilder summary = new StringBuilder();
        summary.append(String.format(Locale.US, "Plan v%d (%s) covers %d zone(s). Priority order: %s.",
                plan.getVersion(), plan.getStatus(), plan.getZonesCount(), String.join(" > ", order)));
        if (plan.getAverageResponseMinutes() != null) {
            summary.append(String.format(Locale.US,
                    " Priority-weighted average response time is %.1f minutes (worst zone: %.1f minutes).",
                    plan.getAverageResponseMinutes(), plan.getWorstResponseMinutes()));
        }
        if (plan.getShortfallZones() > 0) {
            summary.append(String.format(Locale.US, " %d zone(s) have a resource shortfall.", plan.getShortfallZones()));
        }
        summary.append(" This explanation is generated from the stored system data; no figure is estimated by an AI model.");
        return new ResponsePlanDtos.Explanation(plan.getId(), plan.getVersion(), summary.toString(), zones);
    }

    private ResponsePlanDtos.ZoneExplanation explainItem(ResponsePlanItem item, ItemRationale r) {
        String headline = String.format(Locale.US, "%s is ranked #%d with %s priority (score %.1f out of 100).",
                item.getZoneName(), item.getZoneRank(), item.getPriorityClass(), item.getPriorityScore());

        List<String> reasons = new ArrayList<>();
        if (r != null) {
            double vulnerableShare = r.population() == 0 ? 0 : 100.0 * r.vulnerablePopulation() / r.population();
            reasons.add(String.format(Locale.US, "%s severity contributes %.1f of 30 points.",
                    r.severity(), r.severityPoints()));
            reasons.add(String.format(Locale.US, "%,d people are affected (population factor %.1f of 20 points).",
                    r.population(), r.populationPoints()));
            reasons.add(String.format(Locale.US,
                    "%,d of them are vulnerable (%.1f%% of the zone), adding %.1f of 25 points.",
                    r.vulnerablePopulation(), vulnerableShare, r.vulnerabilityPoints()));
            reasons.add(String.format(Locale.US, "Road access is %s, adding %.1f of 15 points.",
                    r.roadAccessibility(), r.accessibilityPoints()));
            reasons.add(String.format(Locale.US, "Few hospitals and shelters nearby add %.1f of 10 points.",
                    r.facilityPoints()));
            reasons.add(String.format(Locale.US,
                    "Estimated demand: %d patients, %d ambulance(s), %d rescue team(s), %d medical supply unit(s), "
                            + "%d people needing shelter.",
                    r.patients(), r.requiredAmbulances(), r.requiredRescueTeams(), r.requiredMedicalUnits(),
                    r.displaced()));
        }

        List<String> decisions = new ArrayList<>();
        if (r != null && r.notes() != null) {
            decisions.addAll(r.notes());
        }
        for (PlanAssignment a : item.getAssignments()) {
            if (a.getType() == AssignmentType.SUPPLY) {
                String detail = a.getDetail() == null ? "" : a.getDetail();
                int bar = detail.indexOf('|');
                String unit = bar < 0 ? "" : detail.substring(bar + 1);
                decisions.add(String.format(Locale.US, "Supplies: %d %s of %s allocated.",
                        a.getQuantity(), unit, a.getLabel()));
            }
        }
        if (item.getEstimatedResponseMinutes() != null) {
            decisions.add(String.format(Locale.US,
                    "Estimated response time is %.1f minutes (travel time of the fastest responder plus 5 minutes dispatch).",
                    item.getEstimatedResponseMinutes()));
        }

        List<String> warnings = json.read(item.getWarningsJson(), STRING_LIST, List.of());
        return new ResponsePlanDtos.ZoneExplanation(item.getZoneName(), item.getZoneRank(), headline,
                reasons, decisions, warnings);
    }
}
