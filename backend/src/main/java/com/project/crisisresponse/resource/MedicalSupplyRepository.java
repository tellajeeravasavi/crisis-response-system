package com.project.crisisresponse.resource;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface MedicalSupplyRepository extends JpaRepository<MedicalSupply, UUID>, JpaSpecificationExecutor<MedicalSupply> {

    boolean existsByNameAndLocationName(String name, String locationName);

    boolean existsByNameAndLocationNameAndIdNot(String name, String locationName, UUID id);

    @Query("select s from MedicalSupply s where s.quantity < s.minThreshold order by s.name")
    List<MedicalSupply> findLowStock();
}
