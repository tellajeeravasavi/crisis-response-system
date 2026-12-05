package com.project.crisisresponse.zone;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ZoneRepository extends JpaRepository<AffectedZone, UUID> {

    List<AffectedZone> findByIncidentIdOrderByPriorityScoreDesc(UUID incidentId);

    boolean existsByIncidentIdAndNameIgnoreCase(UUID incidentId, String name);

    boolean existsByIncidentIdAndNameIgnoreCaseAndIdNot(UUID incidentId, String name, UUID id);
}
