package com.project.crisisresponse.resource;

import com.project.crisisresponse.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "ambulances")
public class Ambulance extends BaseEntity {

    @Column(name = "vehicle_number", nullable = false, unique = true, length = 30)
    private String vehicleNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AmbulanceType type;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "medical_equipment", length = 500)
    private String medicalEquipment;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceStatus status = ResourceStatus.AVAILABLE;

    @Column(name = "current_zone_id")
    private UUID currentZoneId;

    protected Ambulance() {
    }

    public Ambulance(String vehicleNumber, AmbulanceType type, int capacity, String medicalEquipment,
                     double latitude, double longitude, ResourceStatus status) {
        apply(vehicleNumber, type, capacity, medicalEquipment, latitude, longitude, status);
    }

    public void apply(String vehicleNumber, AmbulanceType type, int capacity, String medicalEquipment,
                      double latitude, double longitude, ResourceStatus status) {
        this.vehicleNumber = vehicleNumber;
        this.type = type;
        this.capacity = capacity;
        this.medicalEquipment = medicalEquipment;
        this.latitude = latitude;
        this.longitude = longitude;
        changeStatus(status == null ? ResourceStatus.AVAILABLE : status);
    }

    /** Leaving an assignment state also clears the zone the resource was working on. */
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

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public AmbulanceType getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getMedicalEquipment() {
        return medicalEquipment;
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
