package com.project.crisisresponse.simulation;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "simulations")
public class Simulation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "incident_id", nullable = false)
    private UUID incidentId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SimulationStatus status = SimulationStatus.CREATED;

    @Column(name = "base_plan_id")
    private UUID basePlanId;

    @Column(name = "result_plan_id")
    private UUID resultPlanId;

    @Column(name = "comparison_json", columnDefinition = "TEXT")
    private String comparisonJson;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_by_name", length = 150)
    private String createdByName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "simulation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SimulationChange> changes = new ArrayList<>();

    public Simulation() {
    }

    public Simulation(UUID incidentId, String name, String description, UUID createdBy, String createdByName) {
        this.incidentId = incidentId;
        this.name = name;
        this.description = description;
        this.createdBy = createdBy;
        this.createdByName = createdByName;
        this.status = SimulationStatus.CREATED;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(UUID incidentId) {
        this.incidentId = incidentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public SimulationStatus getStatus() {
        return status;
    }

    public void setStatus(SimulationStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public UUID getBasePlanId() {
        return basePlanId;
    }

    public void setBasePlanId(UUID basePlanId) {
        this.basePlanId = basePlanId;
    }

    public UUID getResultPlanId() {
        return resultPlanId;
    }

    public void setResultPlanId(UUID resultPlanId) {
        this.resultPlanId = resultPlanId;
    }

    public String getComparisonJson() {
        return comparisonJson;
    }

    public void setComparisonJson(String comparisonJson) {
        this.comparisonJson = comparisonJson;
        this.updatedAt = Instant.now();
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<SimulationChange> getChanges() {
        return changes;
    }

    public void addChange(SimulationChange change) {
        changes.add(change);
        change.setSimulation(this);
    }
}
