package com.project.crisisresponse.incident;

import com.project.crisisresponse.common.BaseEntity;
import com.project.crisisresponse.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "incidents")
public class Incident extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "disaster_type", nullable = false, length = 20)
    private DisasterType disasterType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private IncidentStatus status;

    @Column(name = "reported_at", nullable = false)
    private Instant reportedAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    protected Incident() {
    }

    public Incident(String title, String description, DisasterType disasterType, Severity severity,
                    double latitude, double longitude, Instant startedAt, User createdBy) {
        this(title, description, disasterType, severity, latitude, longitude, startedAt, null, createdBy);
    }

    public Incident(String title, String description, DisasterType disasterType, Severity severity,
                    double latitude, double longitude, Instant startedAt, String imageUrl, User createdBy) {
        this.title = title;
        this.description = description;
        this.disasterType = disasterType;
        this.severity = severity;
        this.latitude = latitude;
        this.longitude = longitude;
        this.startedAt = startedAt;
        this.imageUrl = imageUrl;
        this.createdBy = createdBy;
        this.status = IncidentStatus.REPORTED;
        this.reportedAt = Instant.now();
    }

    public void applyUpdate(String title, String description, DisasterType disasterType, Severity severity,
                            double latitude, double longitude, Instant startedAt) {
        this.title = title;
        this.description = description;
        this.disasterType = disasterType;
        this.severity = severity;
        this.latitude = latitude;
        this.longitude = longitude;
        this.startedAt = startedAt;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public DisasterType getDisasterType() {
        return disasterType;
    }

    public Severity getSeverity() {
        return severity;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public User getCreatedBy() {
        return createdBy;
    }
}
