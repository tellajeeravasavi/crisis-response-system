package com.project.crisisresponse.responseplan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResponsePlanRepository extends JpaRepository<ResponsePlan, UUID> {

    Optional<ResponsePlan> findTopByIncidentIdOrderByVersionDesc(UUID incidentId);

    List<ResponsePlan> findByIncidentIdOrderByVersionDesc(UUID incidentId);

    List<ResponsePlan> findByIncidentIdAndStatus(UUID incidentId, PlanStatus status);

    boolean existsByIncidentIdAndStatus(UUID incidentId, PlanStatus status);
}
