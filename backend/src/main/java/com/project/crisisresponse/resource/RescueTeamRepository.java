package com.project.crisisresponse.resource;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface RescueTeamRepository extends JpaRepository<RescueTeam, UUID>, JpaSpecificationExecutor<RescueTeam> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);

    List<RescueTeam> findByStatus(ResourceStatus status);
}
