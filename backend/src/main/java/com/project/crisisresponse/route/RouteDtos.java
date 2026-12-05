package com.project.crisisresponse.route;

import com.project.crisisresponse.route.graph.RoutingProfile;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class RouteDtos {

    private RouteDtos() {
    }

    public record Point(UUID id, String name, double latitude, double longitude) {
    }

    public record Segment(String roadCode, String from, String to, double distanceKm,
                          double minutes, RiskLevel riskLevel) {
    }

    public record RouteRequest(
            @NotNull(message = "From latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
            Double fromLatitude,

            @NotNull(message = "From longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
            Double fromLongitude,

            @NotNull(message = "To latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
            Double toLatitude,

            @NotNull(message = "To longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
            Double toLongitude,

            /** Defaults to AMBULANCE. */
            RoutingProfile vehicleType
    ) {
    }

    public record RouteResponse(
            boolean feasible,
            String message,
            RoutingProfile vehicleType,
            String algorithm,
            Point sourceNode,
            Point destinationNode,
            List<Point> points,
            List<Segment> segments,
            Double totalDistanceKm,
            Double totalMinutes
    ) {
    }

    // ----- network management -----

    public record NodeRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 120, message = "Name must be at most 120 characters")
            String name,

            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
            Double latitude,

            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
            Double longitude
    ) {
    }

    public record NodeResponse(UUID id, String name, double latitude, double longitude) {
        public static NodeResponse from(RoadNode n) {
            return new NodeResponse(n.getId(), n.getName(), n.getLatitude(), n.getLongitude());
        }
    }

    /** distanceKm and baseTravelMinutes are optional: when missing they are calculated from the node coordinates. */
    public record RoadRequest(
            @NotBlank(message = "Road code is required")
            @Size(max = 20, message = "Road code must be at most 20 characters")
            String code,

            @Size(max = 150, message = "Name must be at most 150 characters")
            String name,

            @NotNull(message = "Source node is required")
            UUID sourceNodeId,

            @NotNull(message = "Destination node is required")
            UUID destinationNodeId,

            @DecimalMin(value = "0.01", message = "Distance must be greater than 0")
            Double distanceKm,

            @DecimalMin(value = "0.1", message = "Travel time must be greater than 0")
            Double baseTravelMinutes,

            RoadStatus status,
            RiskLevel riskLevel,
            Boolean bidirectional
    ) {
    }

    public record RoadResponse(
            UUID id,
            String code,
            String name,
            UUID sourceNodeId,
            String sourceNodeName,
            UUID destinationNodeId,
            String destinationNodeName,
            double distanceKm,
            double baseTravelMinutes,
            RoadStatus status,
            RiskLevel riskLevel,
            boolean bidirectional
    ) {
    }

    public record NetworkResponse(List<NodeResponse> nodes, List<RoadResponse> roads) {
    }

    public record RoadStatusRequest(@NotNull(message = "Status is required") RoadStatus status) {
    }
}
