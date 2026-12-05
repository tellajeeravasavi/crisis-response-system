package com.project.crisisresponse.route;

import com.project.crisisresponse.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "roads")
public class Road extends BaseEntity {

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(length = 150)
    private String name;

    @Column(name = "source_node_id", nullable = false)
    private UUID sourceNodeId;

    @Column(name = "destination_node_id", nullable = false)
    private UUID destinationNodeId;

    @Column(name = "distance_km", nullable = false)
    private double distanceKm;

    @Column(name = "base_travel_minutes", nullable = false)
    private double baseTravelMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RoadStatus status = RoadStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 10)
    private RiskLevel riskLevel = RiskLevel.LOW;

    @Column(nullable = false)
    private boolean bidirectional = true;

    protected Road() {
    }

    public Road(String code, String name, UUID sourceNodeId, UUID destinationNodeId, double distanceKm,
                double baseTravelMinutes, RoadStatus status, RiskLevel riskLevel, boolean bidirectional) {
        apply(code, name, sourceNodeId, destinationNodeId, distanceKm, baseTravelMinutes,
                status, riskLevel, bidirectional);
    }

    public void apply(String code, String name, UUID sourceNodeId, UUID destinationNodeId, double distanceKm,
                      double baseTravelMinutes, RoadStatus status, RiskLevel riskLevel, boolean bidirectional) {
        this.code = code;
        this.name = name;
        this.sourceNodeId = sourceNodeId;
        this.destinationNodeId = destinationNodeId;
        this.distanceKm = distanceKm;
        this.baseTravelMinutes = baseTravelMinutes;
        this.status = status;
        this.riskLevel = riskLevel;
        this.bidirectional = bidirectional;
    }

    public void setStatus(RoadStatus status) {
        this.status = status;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public UUID getSourceNodeId() {
        return sourceNodeId;
    }

    public UUID getDestinationNodeId() {
        return destinationNodeId;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public double getBaseTravelMinutes() {
        return baseTravelMinutes;
    }

    public RoadStatus getStatus() {
        return status;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public boolean isBidirectional() {
        return bidirectional;
    }
}
