package com.project.crisisresponse.dashboard;

import com.project.crisisresponse.hospital.Hospital;
import com.project.crisisresponse.hospital.HospitalRepository;
import com.project.crisisresponse.incident.Incident;
import com.project.crisisresponse.incident.IncidentRepository;
import com.project.crisisresponse.incident.IncidentStatus;
import com.project.crisisresponse.resource.Ambulance;
import com.project.crisisresponse.resource.AmbulanceRepository;
import com.project.crisisresponse.resource.MedicalSupply;
import com.project.crisisresponse.resource.MedicalSupplyRepository;
import com.project.crisisresponse.resource.RescueTeam;
import com.project.crisisresponse.resource.RescueTeamRepository;
import com.project.crisisresponse.resource.ResourceStatus;
import com.project.crisisresponse.responseplan.ResponsePlan;
import com.project.crisisresponse.responseplan.ResponsePlanRepository;
import com.project.crisisresponse.route.RoadNetworkService;
import com.project.crisisresponse.route.RoadNode;
import com.project.crisisresponse.route.RoadNodeRepository;
import com.project.crisisresponse.route.RoadRepository;
import com.project.crisisresponse.shelter.Shelter;
import com.project.crisisresponse.shelter.ShelterRepository;
import com.project.crisisresponse.zone.AffectedZone;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.ZoneRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DashboardService {

    private final IncidentRepository incidentRepository;
    private final ZoneRepository zoneRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final RescueTeamRepository rescueTeamRepository;
    private final MedicalSupplyRepository supplyRepository;
    private final HospitalRepository hospitalRepository;
    private final ShelterRepository shelterRepository;
    private final ResponsePlanRepository planRepository;
    private final RoadNodeRepository nodeRepository;
    private final RoadRepository roadRepository;

    public DashboardService(IncidentRepository incidentRepository,
                            ZoneRepository zoneRepository,
                            AmbulanceRepository ambulanceRepository,
                            RescueTeamRepository rescueTeamRepository,
                            MedicalSupplyRepository supplyRepository,
                            HospitalRepository hospitalRepository,
                            ShelterRepository shelterRepository,
                            ResponsePlanRepository planRepository,
                            RoadNodeRepository nodeRepository,
                            RoadRepository roadRepository) {
        this.incidentRepository = incidentRepository;
        this.zoneRepository = zoneRepository;
        this.ambulanceRepository = ambulanceRepository;
        this.rescueTeamRepository = rescueTeamRepository;
        this.supplyRepository = supplyRepository;
        this.hospitalRepository = hospitalRepository;
        this.shelterRepository = shelterRepository;
        this.planRepository = planRepository;
        this.nodeRepository = nodeRepository;
        this.roadRepository = roadRepository;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.Summary getSummary() {
        long activeIncidents = incidentRepository.findAll().stream()
                .filter(i -> i.getStatus() != IncidentStatus.ARCHIVED && i.getStatus() != IncidentStatus.RESOLVED)
                .count();

        List<AffectedZone> zones = zoneRepository.findAll();
        long totalZones = zones.size();
        long criticalZones = zones.stream().filter(z -> z.getPriorityClass() == PriorityClass.CRITICAL).count();

        List<Ambulance> ambulances = ambulanceRepository.findAll();
        long totalAmbulances = ambulances.size();
        long availableAmbulances = ambulances.stream().filter(a -> a.getStatus() == ResourceStatus.AVAILABLE).count();

        List<RescueTeam> teams = rescueTeamRepository.findAll();
        long totalTeams = teams.size();
        long availableTeams = teams.stream().filter(t -> t.getStatus() == ResourceStatus.AVAILABLE).count();

        long operationalHospitals = hospitalRepository.findAll().stream()
                .filter(h -> h.getStatus().name().equals("OPERATIONAL")).count();
        long openShelters = shelterRepository.findAll().stream()
                .filter(s -> s.getStatus().name().equals("OPERATIONAL")).count();

        double avgResponse = planRepository.findAll().stream()
                .filter(p -> p.getAverageResponseMinutes() != null)
                .mapToDouble(ResponsePlan::getAverageResponseMinutes)
                .average().orElse(12.0);

        return new DashboardDtos.Summary(
                activeIncidents, totalZones, criticalZones, availableAmbulances, totalAmbulances,
                availableTeams, totalTeams, operationalHospitals, openShelters,
                Math.round(avgResponse * 10.0) / 10.0
        );
    }

    @Transactional(readOnly = true)
    public DashboardDtos.Charts getCharts() {
        Map<String, Long> incBySev = new HashMap<>();
        for (Incident inc : incidentRepository.findAll()) {
            incBySev.merge(inc.getSeverity().name(), 1L, Long::sum);
        }

        Map<String, Long> zonesByClass = new HashMap<>();
        for (AffectedZone z : zoneRepository.findAll()) {
            zonesByClass.merge(z.getPriorityClass().name(), 1L, Long::sum);
        }

        Map<String, Long> ambByStatus = new HashMap<>();
        for (Ambulance a : ambulanceRepository.findAll()) {
            ambByStatus.merge(a.getStatus().name(), 1L, Long::sum);
        }

        Map<String, Long> suppliesByCat = new HashMap<>();
        for (MedicalSupply s : supplyRepository.findAll()) {
            suppliesByCat.merge(s.getCategory().name(), (long) s.getQuantity(), Long::sum);
        }

        return new DashboardDtos.Charts(incBySev, zonesByClass, ambByStatus, suppliesByCat);
    }

    @Transactional(readOnly = true)
    public DashboardDtos.MapData getMapData() {
        List<DashboardDtos.MapPoint> points = new ArrayList<>();

        for (Incident inc : incidentRepository.findAll()) {
            points.add(new DashboardDtos.MapPoint(
                    inc.getId(), "INCIDENT", inc.getTitle(), inc.getLatitude(), inc.getLongitude(),
                    inc.getStatus().name(), "Severity: " + inc.getSeverity()
            ));
        }

        for (AffectedZone z : zoneRepository.findAll()) {
            points.add(new DashboardDtos.MapPoint(
                    z.getId(), "ZONE", z.getName(), z.getLatitude(), z.getLongitude(),
                    z.getPriorityClass().name(), "Score: " + z.getPriorityScore() + " | Pop: " + z.getPopulation()
            ));
        }

        for (Hospital h : hospitalRepository.findAll()) {
            points.add(new DashboardDtos.MapPoint(
                    h.getId(), "HOSPITAL", h.getName(), h.getLatitude(), h.getLongitude(),
                    h.getStatus().name(), "Beds: " + h.getAvailableBeds() + "/" + h.getTotalBeds()
            ));
        }

        for (Shelter s : shelterRepository.findAll()) {
            points.add(new DashboardDtos.MapPoint(
                    s.getId(), "SHELTER", s.getName(), s.getLatitude(), s.getLongitude(),
                    s.getStatus().name(), "Cap: " + s.getAvailableCapacity() + "/" + s.getTotalCapacity()
            ));
        }

        for (Ambulance a : ambulanceRepository.findAll()) {
            points.add(new DashboardDtos.MapPoint(
                    a.getId(), "AMBULANCE", a.getVehicleNumber(), a.getLatitude(), a.getLongitude(),
                    a.getStatus().name(), "Type: " + a.getType()
            ));
        }

        int nodes = (int) nodeRepository.count();
        int roads = (int) roadRepository.count();

        return new DashboardDtos.MapData(points, nodes, roads);
    }
}
