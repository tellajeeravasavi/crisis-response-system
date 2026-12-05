package com.project.crisisresponse.hospital;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface HospitalRepository extends JpaRepository<Hospital, UUID>, JpaSpecificationExecutor<Hospital> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);
}
