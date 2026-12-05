package com.project.crisisresponse.route;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoadRepository extends JpaRepository<Road, UUID> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, UUID id);

    boolean existsBySourceNodeIdAndDestinationNodeId(UUID sourceNodeId, UUID destinationNodeId);

    boolean existsBySourceNodeIdOrDestinationNodeId(UUID sourceNodeId, UUID destinationNodeId);
}
