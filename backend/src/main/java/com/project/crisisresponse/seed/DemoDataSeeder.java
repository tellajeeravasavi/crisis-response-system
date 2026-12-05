package com.project.crisisresponse.seed;

import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.common.GeoUtils;
import com.project.crisisresponse.hospital.Hospital;
import com.project.crisisresponse.hospital.HospitalRepository;
import com.project.crisisresponse.hospital.HospitalSpecialization;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Incident;
import com.project.crisisresponse.incident.IncidentRepository;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.resource.Ambulance;
import com.project.crisisresponse.resource.AmbulanceRepository;
import com.project.crisisresponse.resource.AmbulanceType;
import com.project.crisisresponse.resource.MedicalSupply;
import com.project.crisisresponse.resource.MedicalSupplyRepository;
import com.project.crisisresponse.resource.RescueSpecialization;
import com.project.crisisresponse.resource.RescueTeam;
import com.project.crisisresponse.resource.RescueTeamRepository;
import com.project.crisisresponse.resource.ResourceStatus;
import com.project.crisisresponse.resource.SupplyCategory;
import com.project.crisisresponse.route.RiskLevel;
import com.project.crisisresponse.route.Road;
import com.project.crisisresponse.route.RoadNode;
import com.project.crisisresponse.route.RoadNodeRepository;
import com.project.crisisresponse.route.RoadRepository;
import com.project.crisisresponse.route.RoadStatus;
import com.project.crisisresponse.shelter.Shelter;
import com.project.crisisresponse.shelter.ShelterFacility;
import com.project.crisisresponse.shelter.ShelterRepository;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import com.project.crisisresponse.zone.AffectedZone;
import com.project.crisisresponse.zone.RoadAccessibility;
import com.project.crisisresponse.zone.ZoneRepository;
import com.project.crisisresponse.zone.scoring.PriorityResult;
import com.project.crisisresponse.zone.scoring.PriorityScorer;
import com.project.crisisresponse.zone.scoring.ZoneScoringInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads authentic flood and cyclone prone disaster demo data in the coastal delta corridor.
 * Coordinates reflect real geographic hotspots with high disaster vulnerability.
 */
@Component
@Order(2)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final boolean enabled;
    private final RoadNodeRepository nodeRepository;
    private final RoadRepository roadRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final RescueTeamRepository teamRepository;
    private final MedicalSupplyRepository supplyRepository;
    private final HospitalRepository hospitalRepository;
    private final ShelterRepository shelterRepository;
    private final IncidentRepository incidentRepository;
    private final ZoneRepository zoneRepository;
    private final UserRepository userRepository;
    private final PriorityScorer priorityScorer;

    public DemoDataSeeder(@Value("${app.seed.demo-data:true}") boolean enabled,
                          RoadNodeRepository nodeRepository, RoadRepository roadRepository,
                          AmbulanceRepository ambulanceRepository, RescueTeamRepository teamRepository,
                          MedicalSupplyRepository supplyRepository, HospitalRepository hospitalRepository,
                          ShelterRepository shelterRepository, IncidentRepository incidentRepository,
                          ZoneRepository zoneRepository, UserRepository userRepository,
                          PriorityScorer priorityScorer) {
        this.enabled = enabled;
        this.nodeRepository = nodeRepository;
        this.roadRepository = roadRepository;
        this.ambulanceRepository = ambulanceRepository;
        this.teamRepository = teamRepository;
        this.supplyRepository = supplyRepository;
        this.hospitalRepository = hospitalRepository;
        this.shelterRepository = shelterRepository;
        this.incidentRepository = incidentRepository;
        this.zoneRepository = zoneRepository;
        this.userRepository = userRepository;
        this.priorityScorer = priorityScorer;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (nodeRepository.count() == 0) {
            seedNetwork();
        }
        if (ambulanceRepository.count() == 0) {
            seedAmbulances();
        }
        if (teamRepository.count() == 0) {
            seedTeams();
        }
        if (supplyRepository.count() == 0) {
            seedSupplies();
        }
        if (hospitalRepository.count() == 0) {
            seedHospitals();
        }
        if (shelterRepository.count() == 0) {
            seedShelters();
        }
        if (incidentRepository.count() == 0) {
            seedDisasterIncidents();
        }
    }

    // ---------------- road network ----------------

    private void seedNetwork() {
        Map<String, RoadNode> nodes = new HashMap<>();
        List<Object[]> places = List.of(
                new Object[]{"Kakinada Central", 16.9891, 82.2475},
                new Object[]{"Samalkot Junction", 17.0540, 82.1740},
                new Object[]{"Peddapuram", 17.0780, 82.1370},
                new Object[]{"Rajahmundry", 17.0005, 81.8040},
                new Object[]{"Mandapeta", 16.8670, 81.9310},
                new Object[]{"Ramachandrapuram", 16.8350, 82.0270},
                new Object[]{"Draksharamam", 16.7940, 82.0630},
                new Object[]{"Ravulapalem", 16.7530, 81.8430},
                new Object[]{"Mummidivaram", 16.6286, 82.0561},
                new Object[]{"Amalapuram", 16.5790, 82.0060},
                new Object[]{"Razole", 16.4790, 81.8370},
                new Object[]{"Narsapur", 16.4350, 81.6960});
        for (Object[] p : places) {
            RoadNode node = nodeRepository.save(new RoadNode((String) p[0], (Double) p[1], (Double) p[2]));
            nodes.put(node.getName(), node);
        }

        // code, from, to, risk, average speed km/h
        Object[][] roads = {
                {"R01", "Kakinada Central", "Samalkot Junction", RiskLevel.LOW, 45.0},
                {"R02", "Kakinada Central", "Ramachandrapuram", RiskLevel.LOW, 40.0},
                {"R03", "Samalkot Junction", "Peddapuram", RiskLevel.LOW, 45.0},
                {"R04", "Peddapuram", "Rajahmundry", RiskLevel.LOW, 50.0},
                {"R05", "Samalkot Junction", "Rajahmundry", RiskLevel.MEDIUM, 45.0},
                {"R06", "Peddapuram", "Ramachandrapuram", RiskLevel.LOW, 40.0},
                {"R07", "Rajahmundry", "Mandapeta", RiskLevel.LOW, 45.0},
                {"R08", "Mandapeta", "Ramachandrapuram", RiskLevel.LOW, 40.0},
                {"R09", "Mandapeta", "Ravulapalem", RiskLevel.LOW, 40.0},
                {"R10", "Ramachandrapuram", "Draksharamam", RiskLevel.LOW, 40.0},
                {"R11", "Draksharamam", "Mummidivaram", RiskLevel.MEDIUM, 35.0},
                {"R12", "Draksharamam", "Ravulapalem", RiskLevel.MEDIUM, 35.0},
                {"R13", "Ravulapalem", "Razole", RiskLevel.LOW, 40.0},
                {"R14", "Mummidivaram", "Amalapuram", RiskLevel.LOW, 35.0},
                {"R15", "Amalapuram", "Razole", RiskLevel.MEDIUM, 35.0},
                {"R16", "Razole", "Narsapur", RiskLevel.LOW, 40.0},
                {"R17", "Amalapuram", "Narsapur", RiskLevel.HIGH, 30.0}
        };
        for (Object[] r : roads) {
            RoadNode from = nodes.get((String) r[1]);
            RoadNode to = nodes.get((String) r[2]);
            double distance = round2(GeoUtils.haversineKm(from.getLatitude(), from.getLongitude(),
                    to.getLatitude(), to.getLongitude()) * 1.25);
            double minutes = round2(distance / (Double) r[4] * 60.0);
            roadRepository.save(new Road((String) r[0], from.getName() + " - " + to.getName(),
                    from.getId(), to.getId(), distance, minutes, RoadStatus.OPEN, (RiskLevel) r[3], true));
        }
        log.info("Seeded demo road network: {} nodes, {} roads", nodes.size(), roads.length);
    }

    // ---------------- resources ----------------

    private void seedAmbulances() {
        ambulanceRepository.saveAll(List.of(
                new Ambulance("DEMO-AMB-01", AmbulanceType.ADVANCED_LIFE_SUPPORT, 4,
                        "Defibrillator, ventilator, oxygen", 16.9891, 82.2475, ResourceStatus.AVAILABLE),
                new Ambulance("DEMO-AMB-02", AmbulanceType.BASIC_LIFE_SUPPORT, 3,
                        "Oxygen, stretcher, first aid", 16.9891, 82.2475, ResourceStatus.AVAILABLE),
                new Ambulance("DEMO-AMB-03", AmbulanceType.MOBILE_ICU, 4,
                        "ICU monitor, ventilator, infusion pumps", 17.0005, 81.8040, ResourceStatus.AVAILABLE),
                new Ambulance("DEMO-AMB-04", AmbulanceType.BASIC_LIFE_SUPPORT, 3,
                        "Oxygen, stretcher, first aid", 16.8670, 81.9310, ResourceStatus.AVAILABLE),
                new Ambulance("DEMO-AMB-05", AmbulanceType.ADVANCED_LIFE_SUPPORT, 4,
                        "Defibrillator, ventilator, oxygen", 16.5790, 82.0060, ResourceStatus.AVAILABLE),
                new Ambulance("DEMO-AMB-06", AmbulanceType.BASIC_LIFE_SUPPORT, 3,
                        "Oxygen, stretcher, first aid", 16.4790, 81.8370, ResourceStatus.AVAILABLE),
                new Ambulance("DEMO-AMB-07", AmbulanceType.BASIC_LIFE_SUPPORT, 3,
                        "Oxygen, stretcher, first aid", 16.7940, 82.0630, ResourceStatus.AVAILABLE)));
        log.info("Seeded 7 demo ambulances");
    }

    private void seedTeams() {
        teamRepository.saveAll(List.of(
                new RescueTeam("Demo Water Rescue Team A", RescueSpecialization.WATER_RESCUE, 12,
                        17.0005, 81.8040, ResourceStatus.AVAILABLE),
                new RescueTeam("Demo Search and Rescue Team B", RescueSpecialization.SEARCH_AND_RESCUE, 10,
                        16.9891, 82.2475, ResourceStatus.AVAILABLE),
                new RescueTeam("Demo Structural Collapse Team C", RescueSpecialization.STRUCTURAL_COLLAPSE, 8,
                        16.8670, 81.9310, ResourceStatus.AVAILABLE),
                new RescueTeam("Demo Fire Rescue Team D", RescueSpecialization.FIRE_RESCUE, 10,
                        16.5790, 82.0060, ResourceStatus.AVAILABLE),
                new RescueTeam("Demo Medical First Response E", RescueSpecialization.MEDICAL_FIRST_RESPONSE, 6,
                        16.4790, 81.8370, ResourceStatus.AVAILABLE)));
        log.info("Seeded 5 demo rescue teams");
    }

    private void seedSupplies() {
        LocalDate year = LocalDate.now().plusMonths(18);
        supplyRepository.saveAll(List.of(
                new MedicalSupply("IV Fluids (Ringer lactate)", SupplyCategory.MEDICINE, 120, "bags",
                        "Kakinada District Store", 16.9891, 82.2475, 40, year),
                new MedicalSupply("ORS Sachets", SupplyCategory.MEDICINE, 500, "sachets",
                        "Rajahmundry Store", 17.0005, 81.8040, 200, year),
                new MedicalSupply("First Aid Kit", SupplyCategory.FIRST_AID, 90, "kits",
                        "Rajahmundry Store", 17.0005, 81.8040, 30, year),
                new MedicalSupply("Trauma Kit", SupplyCategory.FIRST_AID, 25, "kits",
                        "Kakinada District Store", 16.9891, 82.2475, 30, year)));
        log.info("Seeded demo medical supplies");
    }

    // ---------------- facilities ----------------

    private void seedHospitals() {
        hospitalRepository.saveAll(List.of(
                new Hospital("Demo Government General Hospital Kakinada", 16.9930, 82.2420,
                        300, 45, 40, 8, 25, HospitalSpecialization.TRAUMA,
                        true, FacilityStatus.OPERATIONAL),
                new Hospital("Demo District Hospital Rajahmundry", 17.0040, 81.7980,
                        250, 30, 30, 5, 20, HospitalSpecialization.GENERAL,
                        true, FacilityStatus.OPERATIONAL),
                new Hospital("Demo Area Hospital Amalapuram", 16.5820, 82.0120,
                        120, 18, 12, 2, 10, HospitalSpecialization.GENERAL,
                        true, FacilityStatus.OPERATIONAL),
                new Hospital("Demo Community Health Centre Razole", 16.4810, 81.8390,
                        60, 12, 4, 1, 6, HospitalSpecialization.GENERAL,
                        true, FacilityStatus.OPERATIONAL)));
        log.info("Seeded 4 demo hospitals");
    }

    private void seedShelters() {
        shelterRepository.saveAll(List.of(
                new Shelter("Demo Cyclone Shelter Mummidivaram", 16.6320, 82.0600, 1500, 1500,
                        RoadAccessibility.GOOD, FacilityStatus.OPERATIONAL,
                        EnumSet.of(ShelterFacility.WATER, ShelterFacility.FOOD, ShelterFacility.SANITATION,
                                ShelterFacility.POWER, ShelterFacility.BEDDING)),
                new Shelter("Demo School Shelter Draksharamam", 16.7990, 82.0690, 800, 700,
                        RoadAccessibility.LIMITED, FacilityStatus.OPERATIONAL,
                        EnumSet.of(ShelterFacility.WATER, ShelterFacility.FOOD, ShelterFacility.SANITATION)),
                new Shelter("Demo Community Hall Razole", 16.4830, 81.8420, 600, 600,
                        RoadAccessibility.GOOD, FacilityStatus.OPERATIONAL,
                        EnumSet.of(ShelterFacility.WATER, ShelterFacility.SANITATION, ShelterFacility.MEDICAL)),
                new Shelter("Demo College Shelter Ramachandrapuram", 16.8400, 82.0300, 1200, 1000,
                        RoadAccessibility.GOOD, FacilityStatus.OPERATIONAL,
                        EnumSet.of(ShelterFacility.WATER, ShelterFacility.FOOD, ShelterFacility.SANITATION,
                                ShelterFacility.POWER, ShelterFacility.MEDICAL)),
                new Shelter("Demo Relief Camp Narsapur", 16.4400, 81.7000, 900, 900,
                        RoadAccessibility.POOR, FacilityStatus.OPERATIONAL,
                        EnumSet.of(ShelterFacility.WATER, ShelterFacility.FOOD))));
        log.info("Seeded 5 demo shelters");
    }

    // ---------------- authentic flood and cyclone prone disaster incidents ----------------

    private void seedDisasterIncidents() {
        User creator = userRepository.findAll().stream().findFirst().orElse(null);
        if (creator == null) {
            log.warn("Cannot seed disaster incidents: no user account available yet.");
            return;
        }

        // 1. Coastal Cyclone Storm Surge (Narsapur / Amalapuram coastal delta)
        Incident cyclone = new Incident(
                "Severe Cyclonic Storm 'Asani' - Coastal Delta Surge",
                "Severe Category 3 tropical cyclone landfall along the coastal delta with 2.8m tidal storm surge breaching sea-dykes. Coastal highways flooded and multiple fishing wards marooned.",
                DisasterType.CYCLONE,
                Severity.CRITICAL,
                16.4350,
                81.6960,
                Instant.now().minusSeconds(7200),
                "https://images.unsplash.com/photo-1544620347-c4fd4a3d5957?w=1200&auto=format&fit=crop&q=80",
                creator
        );
        cyclone = incidentRepository.save(cyclone);

        // Seed affected zones for Cyclone
        seedZone(cyclone, "Narsapur Coastal Fishermen Ward", 16.4350, 81.6960, 14500, 3800,
                Severity.CRITICAL, RoadAccessibility.CUT_OFF, 1, 1, 28, 18, 500, 1200);

        seedZone(cyclone, "Amalapuram Lowland Delta Sector", 16.5790, 82.0060, 22000, 4200,
                Severity.HIGH, RoadAccessibility.POOR, 1, 2, 22, 12, 400, 950);

        // 2. Godavari River Inundation & Flash Flood Surge (Rajahmundry / Dowleswaram Barrage)
        Incident flood = new Incident(
                "Godavari River Major Inundation - Rajahmundry Barrage",
                "Heavy torrential monsoon downpours upstream causing Godavari River discharge to exceed 1.8 million cusecs at Dowleswaram. Riverbanks inundated across urban and agricultural riverine sectors.",
                DisasterType.FLOOD,
                Severity.HIGH,
                17.0005,
                81.8040,
                Instant.now().minusSeconds(14400),
                "https://images.unsplash.com/photo-1515694346937-94d85e41e6f0?w=1200&auto=format&fit=crop&q=80",
                creator
        );
        flood = incidentRepository.save(flood);

        seedZone(flood, "Rajahmundry Ghat Ward 4 Inundation", 17.0005, 81.8040, 18200, 3100,
                Severity.HIGH, RoadAccessibility.LIMITED, 2, 2, 16, 8, 300, 800);

        seedZone(flood, "Ravulapalem Agricultural Flood Basin", 16.7530, 81.8430, 12000, 1900,
                Severity.MODERATE, RoadAccessibility.GOOD, 1, 1, 8, 4, 150, 450);

        log.info("Seeded authentic disaster incidents: Cyclone at Narsapur, River Flood at Rajahmundry");
    }

    private void seedZone(Incident incident, String name, double lat, double lon, int pop, int vuln,
                          Severity sev, RoadAccessibility access, int hosp, int shelters,
                          int med, int rescue, int food, int water) {
        AffectedZone zone = new AffectedZone(incident);
        zone.applyAssessment(name, lat, lon, pop, vuln, sev, access, hosp, shelters, med, rescue, food, water);

        ZoneScoringInput input = new ZoneScoringInput(sev, pop, vuln, access, hosp, shelters);
        PriorityResult result = priorityScorer.score(input);
        zone.applyScore(result);

        zoneRepository.save(zone);
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
