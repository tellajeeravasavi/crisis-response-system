package com.project.crisisresponse.incident;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface IncidentRepository extends JpaRepository<Incident, UUID>, JpaSpecificationExecutor<Incident> {

    /** Fetch the creator in the same query so listing N incidents does not run N extra queries. */
    @Override
    @EntityGraph(attributePaths = "createdBy")
    Page<Incident> findAll(Specification<Incident> spec, Pageable pageable);
}
