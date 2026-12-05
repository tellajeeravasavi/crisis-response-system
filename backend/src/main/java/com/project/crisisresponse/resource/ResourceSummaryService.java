package com.project.crisisresponse.resource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class ResourceSummaryService {

    public record Summary(
            Map<ResourceStatus, Long> ambulancesByStatus,
            Map<ResourceStatus, Long> rescueTeamsByStatus,
            long supplyLines,
            long lowStockLines,
            long medicalSupplyUnits
    ) {
    }

    private final AmbulanceRepository ambulanceRepository;
    private final RescueTeamRepository rescueTeamRepository;
    private final MedicalSupplyRepository supplyRepository;

    public ResourceSummaryService(AmbulanceRepository ambulanceRepository,
                                  RescueTeamRepository rescueTeamRepository,
                                  MedicalSupplyRepository supplyRepository) {
        this.ambulanceRepository = ambulanceRepository;
        this.rescueTeamRepository = rescueTeamRepository;
        this.supplyRepository = supplyRepository;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        Map<ResourceStatus, Long> ambulances = emptyCounts();
        ambulanceRepository.findAll().forEach(a -> ambulances.merge(a.getStatus(), 1L, Long::sum));
        Map<ResourceStatus, Long> teams = emptyCounts();
        rescueTeamRepository.findAll().forEach(t -> teams.merge(t.getStatus(), 1L, Long::sum));

        List<MedicalSupply> supplies = supplyRepository.findAll();
        long lowStock = supplies.stream().filter(MedicalSupply::isLowStock).count();
        long medicalUnits = supplies.stream()
                .filter(s -> s.getCategory().isMedical())
                .mapToLong(MedicalSupply::getQuantity)
                .sum();
        return new Summary(ambulances, teams, supplies.size(), lowStock, medicalUnits);
    }

    private Map<ResourceStatus, Long> emptyCounts() {
        Map<ResourceStatus, Long> counts = new EnumMap<>(ResourceStatus.class);
        for (ResourceStatus status : ResourceStatus.values()) {
            counts.put(status, 0L);
        }
        return counts;
    }
}
