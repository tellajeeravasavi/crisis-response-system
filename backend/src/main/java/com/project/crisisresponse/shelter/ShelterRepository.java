package com.project.crisisresponse.shelter;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface ShelterRepository extends JpaRepository<Shelter, UUID>, JpaSpecificationExecutor<Shelter> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);
}
