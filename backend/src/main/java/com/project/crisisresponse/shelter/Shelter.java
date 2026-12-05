package com.project.crisisresponse.shelter;

import com.project.crisisresponse.common.BaseEntity;
import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.zone.RoadAccessibility;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "shelters")
public class Shelter extends BaseEntity {

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "total_capacity", nullable = false)
    private int totalCapacity;

    @Column(name = "available_capacity", nullable = false)
    private int availableCapacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "road_accessibility", nullable = false, length = 20)
    private RoadAccessibility roadAccessibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FacilityStatus status = FacilityStatus.OPERATIONAL;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shelter_facilities", joinColumns = @JoinColumn(name = "shelter_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "facility", nullable = false, length = 30)
    @BatchSize(size = 50)
    private Set<ShelterFacility> facilities = new HashSet<>();

    protected Shelter() {
    }

    public Shelter(String name, double latitude, double longitude, int totalCapacity, int availableCapacity,
                   RoadAccessibility roadAccessibility, FacilityStatus status, Set<ShelterFacility> facilities) {
        apply(name, latitude, longitude, totalCapacity, availableCapacity, roadAccessibility, status, facilities);
    }

    public void apply(String name, double latitude, double longitude, int totalCapacity, int availableCapacity,
                      RoadAccessibility roadAccessibility, FacilityStatus status, Set<ShelterFacility> facilities) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.totalCapacity = totalCapacity;
        this.availableCapacity = availableCapacity;
        this.roadAccessibility = roadAccessibility;
        this.status = status == null ? FacilityStatus.OPERATIONAL : status;
        this.facilities.clear();
        this.facilities.addAll(facilities);
    }

    public void updateCapacity(int availableCapacity, FacilityStatus newStatus) {
        this.availableCapacity = availableCapacity;
        if (newStatus != null) {
            this.status = newStatus;
        }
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

    public int getTotalCapacity() {
        return totalCapacity;
    }

    public int getAvailableCapacity() {
        return availableCapacity;
    }

    public RoadAccessibility getRoadAccessibility() {
        return roadAccessibility;
    }

    public FacilityStatus getStatus() {
        return status;
    }

    public Set<ShelterFacility> getFacilities() {
        return facilities;
    }
}
