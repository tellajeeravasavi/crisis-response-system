package com.project.crisisresponse.simulation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SimulationDtos {

    private SimulationDtos() {
    }

    public record ChangeItem(
            @NotNull ChangeType changeType,
            UUID targetId,
            String targetName,
            Map<String, Object> parameters
    ) {
    }

    public record CreateRequest(
            @NotNull UUID incidentId,
            @NotBlank @Size(max = 150) String name,
            String description,
            @NotNull List<ChangeItem> changes
    ) {
    }

    public record DiffMetric(
            String metric,
            Object before,
            Object after,
            String delta,
            String impact
    ) {
    }

    public record Response(
            UUID id,
            UUID incidentId,
            String name,
            String description,
            SimulationStatus status,
            UUID basePlanId,
            UUID resultPlanId,
            List<ChangeItem> changes,
            List<DiffMetric> comparison,
            String createdByName,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
