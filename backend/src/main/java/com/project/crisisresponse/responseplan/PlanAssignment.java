package com.project.crisisresponse.responseplan;

import com.project.crisisresponse.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/** One resource (or supply quantity) given to a zone by a plan. Names are snapshots. */
@Entity
@Table(name = "plan_assignments")
public class PlanAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private ResponsePlanItem item;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_type", nullable = false, length = 20)
    private AssignmentType type;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Column(nullable = false, length = 150)
    private String label;

    @Column(length = 100)
    private String detail;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "travel_minutes")
    private Double travelMinutes;

    private Double score;

    @Column(name = "allocation_round")
    private Integer allocationRound;

    protected PlanAssignment() {
    }

    public PlanAssignment(ResponsePlanItem item, AssignmentType type, UUID resourceId, String label, String detail,
                          int quantity, Double travelMinutes, Double score, Integer allocationRound) {
        this.item = item;
        this.type = type;
        this.resourceId = resourceId;
        this.label = label;
        this.detail = detail;
        this.quantity = quantity;
        this.travelMinutes = travelMinutes;
        this.score = score;
        this.allocationRound = allocationRound;
    }

    public ResponsePlanItem getItem() {
        return item;
    }

    public AssignmentType getType() {
        return type;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public String getLabel() {
        return label;
    }

    public String getDetail() {
        return detail;
    }

    public int getQuantity() {
        return quantity;
    }

    public Double getTravelMinutes() {
        return travelMinutes;
    }

    public Double getScore() {
        return score;
    }

    public Integer getAllocationRound() {
        return allocationRound;
    }
}
