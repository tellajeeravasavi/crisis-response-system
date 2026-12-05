package com.project.crisisresponse.responseplan;

import com.project.crisisresponse.common.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A versioned response plan for an incident. A new generation never overwrites an older plan. */
@Entity
@Table(name = "response_plans")
public class ResponsePlan extends BaseEntity {

    @Column(name = "incident_id", nullable = false)
    private UUID incidentId;

    @Column(nullable = false)
    private int version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanStatus status = PlanStatus.DRAFT;

    @Column(nullable = false, length = 40)
    private String algorithm;

    @Column(name = "generated_by")
    private UUID generatedBy;

    @Column(name = "generated_by_name", length = 150)
    private String generatedByName;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_by_name", length = 150)
    private String approvedByName;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "zones_count", nullable = false)
    private int zonesCount;

    @Column(name = "shortfall_zones", nullable = false)
    private int shortfallZones;

    @Column(name = "average_response_minutes")
    private Double averageResponseMinutes;

    @Column(name = "worst_response_minutes")
    private Double worstResponseMinutes;

    @Column(name = "warnings_json")
    private String warningsJson;

    @Column(name = "simulation_id")
    private UUID simulationId;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("zoneRank ASC")
    private List<ResponsePlanItem> items = new ArrayList<>();

    protected ResponsePlan() {
    }

    public ResponsePlan(UUID incidentId, int version, String algorithm, UUID generatedBy, String generatedByName) {
        this.incidentId = incidentId;
        this.version = version;
        this.algorithm = algorithm;
        this.generatedBy = generatedBy;
        this.generatedByName = generatedByName;
    }

    public void setMetrics(int zonesCount, int shortfallZones, Double averageResponseMinutes,
                           Double worstResponseMinutes, String warningsJson) {
        this.zonesCount = zonesCount;
        this.shortfallZones = shortfallZones;
        this.averageResponseMinutes = averageResponseMinutes;
        this.worstResponseMinutes = worstResponseMinutes;
        this.warningsJson = warningsJson;
    }

    public void addItem(ResponsePlanItem item) {
        items.add(item);
    }

    public void approve(UUID userId, String userName) {
        this.status = PlanStatus.APPROVED;
        this.approvedBy = userId;
        this.approvedByName = userName;
        this.approvedAt = Instant.now();
    }

    public void setStatus(PlanStatus status) {
        this.status = status;
    }

    public UUID getIncidentId() {
        return incidentId;
    }

    public int getVersion() {
        return version;
    }

    public PlanStatus getStatus() {
        return status;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public UUID getGeneratedBy() {
        return generatedBy;
    }

    public String getGeneratedByName() {
        return generatedByName;
    }

    public UUID getApprovedBy() {
        return approvedBy;
    }

    public String getApprovedByName() {
        return approvedByName;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public int getZonesCount() {
        return zonesCount;
    }

    public int getShortfallZones() {
        return shortfallZones;
    }

    public Double getAverageResponseMinutes() {
        return averageResponseMinutes;
    }

    public Double getWorstResponseMinutes() {
        return worstResponseMinutes;
    }

    public String getWarningsJson() {
        return warningsJson;
    }

    public UUID getSimulationId() {
        return simulationId;
    }

    public List<ResponsePlanItem> getItems() {
        return items;
    }
}
