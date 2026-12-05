package com.project.crisisresponse.route;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoadNodeRepository extends JpaRepository<RoadNode, UUID> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);
}
