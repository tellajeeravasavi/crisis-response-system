package com.project.crisisresponse.zone;

import com.project.crisisresponse.common.BaseEntity;
import com.project.crisisresponse.incident.Incident;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.scoring.PriorityResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "affected_zones")
public class AffectedZone extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false)
    private int population;

    @Column(name = "vulnerable_population", nullable = false)
    private int vulnerablePopulation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "road_accessibility", nullable = false, length = 20)
    private RoadAccessibility roadAccessibility;

    @Column(name = "nearby_hospitals", nullable = false)
    private int nearbyHospitals;

    @Column(name = "nearby_shelters", nullable = false)
    private int nearbyShelters;

    @Column(name = "medical_requirement", nullable = false)
    private int medicalRequirement;

    @Column(name = "rescue_requirement", nullable = false)
    private int rescueRequirement;

    @Column(name = "food_requirement", nullable = false)
    private int foodRequirement;

    @Column(name = "water_requirement", nullable = false)
    private int waterRequirement;

    @Column(name = "severity_points", nullable = false)
    private double severityPoints;

    @Column(name = "population_points", nullable = false)
    private double populationPoints;

    @Column(name = "vulnerability_points", nullable = false)
    private double vulnerabilityPoints;

    @Column(name = "accessibility_points", nullable = false)
    private double accessibilityPoints;

    @Column(name = "facility_points", nullable = false)
    private double facilityPoints;

    @Column(name = "priority_score", nullable = false)
    private double priorityScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_class", nullable = false, length = 10)
    private PriorityClass priorityClass = PriorityClass.LOW;

    protected AffectedZone() {
    }

    public AffectedZone(Incident incident) {
        this.incident = incident;
    }

    public void applyAssessment(String name, double latitude, double longitude, int population,
                                int vulnerablePopulation, Severity severity, RoadAccessibility roadAccessibility,
                                int nearbyHospitals, int nearbyShelters, int medicalRequirement,
                                int rescueRequirement, int foodRequirement, int waterRequirement) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.population = population;
        this.vulnerablePopulation = vulnerablePopulation;
        this.severity = severity;
        this.roadAccessibility = roadAccessibility;
        this.nearbyHospitals = nearbyHospitals;
        this.nearbyShelters = nearbyShelters;
        this.medicalRequirement = medicalRequirement;
        this.rescueRequirement = rescueRequirement;
        this.foodRequirement = foodRequirement;
        this.waterRequirement = waterRequirement;
    }

    public void applyScore(PriorityResult result) {
        this.severityPoints = result.severityPoints();
        this.populationPoints = result.populationPoints();
        this.vulnerabilityPoints = result.vulnerabilityPoints();
        this.accessibilityPoints = result.accessibilityPoints();
        this.facilityPoints = result.facilityPoints();
        this.priorityScore = result.totalScore();
        this.priorityClass = result.priorityClass();
    }

    public Incident getIncident() {
        return incident;
    }

    public String getName() {
        return name;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public int getPopulation() {
        return population;
    }

    public int getVulnerablePopulation() {
        return vulnerablePopulation;
    }

    public Severity getSeverity() {
        return severity;
    }

    public RoadAccessibility getRoadAccessibility() {
        return roadAccessibility;
    }

    public int getNearbyHospitals() {
        return nearbyHospitals;
    }

    public int getNearbyShelters() {
        return nearbyShelters;
    }

    public int getMedicalRequirement() {
        return medicalRequirement;
    }

    public int getRescueRequirement() {
        return rescueRequirement;
    }

    public int getFoodRequirement() {
        return foodRequirement;
    }

    public int getWaterRequirement() {
        return waterRequirement;
    }

    public double getSeverityPoints() {
        return severityPoints;
    }

    public double getPopulationPoints() {
        return populationPoints;
    }

    public double getVulnerabilityPoints() {
        return vulnerabilityPoints;
    }

    public double getAccessibilityPoints() {
        return accessibilityPoints;
    }

    public double getFacilityPoints() {
        return facilityPoints;
    }

    public double getPriorityScore() {
        return priorityScore;
    }

    public PriorityClass getPriorityClass() {
        return priorityClass;
    }
}
