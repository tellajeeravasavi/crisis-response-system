package com.project.crisisresponse.resource;

import com.project.crisisresponse.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "rescue_teams")
public class RescueTeam extends BaseEntity {

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RescueSpecialization specialization;

    @Column(nullable = false)
    private int members;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceStatus status = ResourceStatus.AVAILABLE;

    @Column(name = "current_zone_id")
    private UUID currentZoneId;

    protected RescueTeam() {
    }

    public RescueTeam(String name, RescueSpecialization specialization, int members,
                      double latitude, double longitude, ResourceStatus status) {
        apply(name, specialization, members, latitude, longitude, status);
    }

    public void apply(String name, RescueSpecialization specialization, int members,
                      double latitude, double longitude, ResourceStatus status) {
        this.name = name;
        this.specialization = specialization;
        this.members = members;
        this.latitude = latitude;
        this.longitude = longitude;
        changeStatus(status == null ? ResourceStatus.AVAILABLE : status);
    }

    public void changeStatus(ResourceStatus newStatus) {
        this.status = newStatus;
        if (!newStatus.isOnAssignment()) {
            this.currentZoneId = null;
        }
    }

    public void assignTo(UUID zoneId) {
        this.status = ResourceStatus.ASSIGNED;
        this.currentZoneId = zoneId;
    }

    public String getName() {
        return name;
    }

    public RescueSpecialization getSpecialization() {
        return specialization;
    }

    public int getMembers() {
        return members;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public UUID getCurrentZoneId() {
        return currentZoneId;
    }
}
