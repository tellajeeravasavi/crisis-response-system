package com.project.crisisresponse.responseplan;

import com.project.crisisresponse.common.BaseEntity;
import com.project.crisisresponse.zone.PriorityClass;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The plan for one zone. */
@Entity
@Table(name = "response_plan_items")
public class ResponsePlanItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private ResponsePlan plan;

    @Column(name = "zone_id")
    private UUID zoneId;

    @Column(name = "zone_name", nullable = false, length = 120)
    private String zoneName;

    @Column(name = "zone_rank", nullable = false)
    private int zoneRank;

    @Column(name = "priority_score", nullable = false)
    private double priorityScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_class", nullable = false, length = 10)
    private PriorityClass priorityClass;

    @Column(name = "required_ambulances", nullable = false)
    private int requiredAmbulances;

    @Column(name = "required_rescue_teams", nullable = false)
    private int requiredRescueTeams;

    @Column(name = "required_medical_units", nullable = false)
    private int requiredMedicalUnits;

    @Column(name = "hospital_id")
    private UUID hospitalId;

    @Column(name = "hospital_name", length = 150)
    private String hospitalName;

    @Column(name = "hospital_score")
    private Double hospitalScore;

    @Column(name = "hospital_coverage_percent")
    private Integer hospitalCoveragePercent;

    @Column(name = "hospital_travel_minutes")
    private Double hospitalTravelMinutes;

    @Column(name = "shelter_id")
    private UUID shelterId;

    @Column(name = "shelter_name", length = 150)
    private String shelterName;

    @Column(name = "shelter_score")
    private Double shelterScore;

    @Column(name = "shelter_coverage_percent")
    private Integer shelterCoveragePercent;

    @Column(name = "shelter_travel_minutes")
    private Double shelterTravelMinutes;

    @Column(name = "estimated_response_minutes")
    private Double estimatedResponseMinutes;

    @Column(name = "responder_route_nodes")
    private String responderRouteNodes;

    @Column(name = "evacuation_route_nodes")
    private String evacuationRouteNodes;

    @Column(name = "warnings_json")
    private String warningsJson;

    @Column(name = "rationale_json")
    private String rationaleJson;

    @OneToMany(mappedBy = "item", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlanAssignment> assignments = new ArrayList<>();

    protected ResponsePlanItem() {
    }

    public ResponsePlanItem(ResponsePlan plan, UUID zoneId, String zoneName, int zoneRank, double priorityScore,
                            PriorityClass priorityClass, int requiredAmbulances, int requiredRescueTeams,
                            int requiredMedicalUnits) {
        this.plan = plan;
        this.zoneId = zoneId;
        this.zoneName = zoneName;
        this.zoneRank = zoneRank;
        this.priorityScore = priorityScore;
        this.priorityClass = priorityClass;
        this.requiredAmbulances = requiredAmbulances;
        this.requiredRescueTeams = requiredRescueTeams;
        this.requiredMedicalUnits = requiredMedicalUnits;
    }

    public void setHospital(UUID id, String name, Double score, Integer coveragePercent, Double travelMinutes) {
        this.hospitalId = id;
        this.hospitalName = name;
        this.hospitalScore = score;
        this.hospitalCoveragePercent = coveragePercent;
        this.hospitalTravelMinutes = travelMinutes;
    }

    public void setShelter(UUID id, String name, Double score, Integer coveragePercent, Double travelMinutes) {
        this.shelterId = id;
        this.shelterName = name;
        this.shelterScore = score;
        this.shelterCoveragePercent = coveragePercent;
        this.shelterTravelMinutes = travelMinutes;
    }

    public void setDetails(Double estimatedResponseMinutes, String responderRouteNodes, String evacuationRouteNodes,
                           String warningsJson, String rationaleJson) {
        this.estimatedResponseMinutes = estimatedResponseMinutes;
        this.responderRouteNodes = responderRouteNodes;
        this.evacuationRouteNodes = evacuationRouteNodes;
        this.warningsJson = warningsJson;
        this.rationaleJson = rationaleJson;
    }

    public void addAssignment(PlanAssignment assignment) {
        assignments.add(assignment);
    }

    public ResponsePlan getPlan() {
        return plan;
    }

    public UUID getZoneId() {
        return zoneId;
    }

    public String getZoneName() {
        return zoneName;
    }

    public int getZoneRank() {
        return zoneRank;
    }

    public double getPriorityScore() {
        return priorityScore;
    }

    public PriorityClass getPriorityClass() {
        return priorityClass;
    }

    public int getRequiredAmbulances() {
        return requiredAmbulances;
    }

    public int getRequiredRescueTeams() {
        return requiredRescueTeams;
    }

    public int getRequiredMedicalUnits() {
        return requiredMedicalUnits;
    }

    public UUID getHospitalId() {
        return hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public Double getHospitalScore() {
        return hospitalScore;
    }

    public Integer getHospitalCoveragePercent() {
        return hospitalCoveragePercent;
    }

    public Double getHospitalTravelMinutes() {
        return hospitalTravelMinutes;
    }

    public UUID getShelterId() {
        return shelterId;
    }

    public String getShelterName() {
        return shelterName;
    }

    public Double getShelterScore() {
        return shelterScore;
    }

    public Integer getShelterCoveragePercent() {
        return shelterCoveragePercent;
    }

    public Double getShelterTravelMinutes() {
        return shelterTravelMinutes;
    }

    public Double getEstimatedResponseMinutes() {
        return estimatedResponseMinutes;
    }

    public String getResponderRouteNodes() {
        return responderRouteNodes;
    }

    public String getEvacuationRouteNodes() {
        return evacuationRouteNodes;
    }

    public String getWarningsJson() {
        return warningsJson;
    }

    public String getRationaleJson() {
        return rationaleJson;
    }

    public List<PlanAssignment> getAssignments() {
        return assignments;
    }
}
