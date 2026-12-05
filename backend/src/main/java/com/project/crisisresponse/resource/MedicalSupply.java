package com.project.crisisresponse.resource;

import com.project.crisisresponse.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** One stock line of relief supplies at a location. */
@Entity
@Table(name = "medical_supplies")
public class MedicalSupply extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SupplyCategory category;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "location_name", nullable = false, length = 120)
    private String locationName;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "min_threshold", nullable = false)
    private int minThreshold;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    protected MedicalSupply() {
    }

    public MedicalSupply(String name, SupplyCategory category, int quantity, String unit, String locationName,
                         double latitude, double longitude, int minThreshold, LocalDate expiryDate) {
        apply(name, category, quantity, unit, locationName, latitude, longitude, minThreshold, expiryDate);
    }

    public void apply(String name, SupplyCategory category, int quantity, String unit, String locationName,
                      double latitude, double longitude, int minThreshold, LocalDate expiryDate) {
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.unit = unit;
        this.locationName = locationName;
        this.latitude = latitude;
        this.longitude = longitude;
        this.minThreshold = minThreshold;
        this.expiryDate = expiryDate;
    }

    public void adjustQuantity(int delta) {
        this.quantity += delta;
    }

    public boolean isLowStock() {
        return quantity < minThreshold;
    }

    public boolean isExpired(LocalDate today) {
        return expiryDate != null && expiryDate.isBefore(today);
    }

    public String getName() {
        return name;
    }

    public SupplyCategory getCategory() {
        return category;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public String getLocationName() {
        return locationName;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public int getMinThreshold() {
        return minThreshold;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
