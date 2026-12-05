package com.project.crisisresponse.hospital;

import com.project.crisisresponse.common.BaseEntity;
import com.project.crisisresponse.common.FacilityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "hospitals")
public class Hospital extends BaseEntity {

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "total_beds", nullable = false)
    private int totalBeds;

    @Column(name = "available_beds", nullable = false)
    private int availableBeds;

    @Column(name = "icu_beds", nullable = false)
    private int icuBeds;

    @Column(name = "available_icu_beds", nullable = false)
    private int availableIcuBeds;

    @Column(name = "emergency_capacity", nullable = false)
    private int emergencyCapacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private HospitalSpecialization specialization;

    @Column(name = "ambulance_accessible", nullable = false)
    private boolean ambulanceAccessible = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FacilityStatus status = FacilityStatus.OPERATIONAL;

    protected Hospital() {
    }

    public Hospital(String name, double latitude, double longitude, int totalBeds, int availableBeds,
                    int icuBeds, int availableIcuBeds, int emergencyCapacity,
                    HospitalSpecialization specialization, boolean ambulanceAccessible, FacilityStatus status) {
        apply(name, latitude, longitude, totalBeds, availableBeds, icuBeds, availableIcuBeds,
                emergencyCapacity, specialization, ambulanceAccessible, status);
    }

    public void apply(String name, double latitude, double longitude, int totalBeds, int availableBeds,
                      int icuBeds, int availableIcuBeds, int emergencyCapacity,
                      HospitalSpecialization specialization, boolean ambulanceAccessible, FacilityStatus status) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.totalBeds = totalBeds;
        this.availableBeds = availableBeds;
        this.icuBeds = icuBeds;
        this.availableIcuBeds = availableIcuBeds;
        this.emergencyCapacity = emergencyCapacity;
        this.specialization = specialization;
        this.ambulanceAccessible = ambulanceAccessible;
        this.status = status == null ? FacilityStatus.OPERATIONAL : status;
    }

    public void updateCapacity(int availableBeds, int availableIcuBeds, FacilityStatus newStatus) {
        this.availableBeds = availableBeds;
        this.availableIcuBeds = availableIcuBeds;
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

    public int getTotalBeds() {
        return totalBeds;
    }

    public int getAvailableBeds() {
        return availableBeds;
    }

    public int getIcuBeds() {
        return icuBeds;
    }

    public int getAvailableIcuBeds() {
        return availableIcuBeds;
    }

    public int getEmergencyCapacity() {
        return emergencyCapacity;
    }

    public HospitalSpecialization getSpecialization() {
        return specialization;
    }

    public boolean isAmbulanceAccessible() {
        return ambulanceAccessible;
    }

    public FacilityStatus getStatus() {
        return status;
    }
}
