package com.project.crisisresponse.simulation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SimulationRepository extends JpaRepository<Simulation, UUID> {
    List<Simulation> findByIncidentIdOrderByCreatedAtDesc(UUID incidentId);
}
