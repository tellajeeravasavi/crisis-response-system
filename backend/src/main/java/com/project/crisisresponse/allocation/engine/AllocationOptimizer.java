package com.project.crisisresponse.allocation.engine;

import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationInput;
import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationResult;
import com.project.crisisresponse.allocation.engine.AllocationModel.AmbulanceInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.FacilityChoice;
import com.project.crisisresponse.allocation.engine.AllocationModel.HospitalInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ResourceAssignment;
import com.project.crisisresponse.allocation.engine.AllocationModel.ShelterInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.SupplyAssignment;
import com.project.crisisresponse.allocation.engine.AllocationModel.SupplyInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.TeamInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneAllocation;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneDemand;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneInfo;
import com.project.crisisresponse.hospital.HospitalRanker;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.resource.AmbulanceType;
import com.project.crisisresponse.resource.RescueSpecialization;
import com.project.crisisresponse.resource.SupplyCategory;
import com.project.crisisresponse.route.graph.DijkstraRouter;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.route.graph.RoutingProfile;
import com.project.crisisresponse.route.graph.ShortestPathTree;
import com.project.crisisresponse.shelter.ShelterRanker;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Priority-ordered greedy allocation with a baseline-coverage guarantee.
 *
 * PROBLEM  Give limited ambulances, rescue teams and supplies, plus a hospital and a shelter, to several
 *          affected zones so that the most urgent zones are served first without leaving any zone with nothing.
 * OBJECTIVE  Maximise priority-weighted coverage of demand while keeping response times short.
 * CONSTRAINTS  A resource serves one zone; only AVAILABLE resources are used; a resource must have an open
 *          road path to the zone; supplies and hospital beds / shelter places cannot go below zero
 *          (hospital and shelter capacity is tracked while the plan is built, so one hospital is not
 *          assigned the same free beds twice).
 *
 * ALGORITHM
 *   0. Zones arrive sorted by priority score, highest first. Demand per zone comes from a DemandEstimator.
 *   1. Round 1 (baseline): in priority order each zone receives ONE ambulance and ONE rescue team if needed.
 *   2. Round 2 (surge): in priority order zones receive more until their estimated demand is met.
 *      Every pick chooses the best-scoring candidate, never simply the nearest:
 *        ambulance score = 60% travel time + 30% type suitability + 10% capacity
 *        team score      = 60% travel time + 40% specialization match
 *   3. Supplies (medical, food, water) are drawn in priority order from the biggest stock lines.
 *   4. Hospital and shelter come from HospitalRanker / ShelterRanker using the remaining capacity.
 *   5. Routes (responder to zone, zone to hospital) and response times come from Dijkstra.
 *
 * COMPLEXITY  R single-source Dijkstra runs, O(R (V + E) log V), plus O(Z (A + T)) scoring.
 * WHY GREEDY  It is deterministic, easy to explain and fast. It is not guaranteed optimal; an assignment
 *             solver (Hungarian algorithm / ILP) is the documented upgrade path.
 */
@Component
public class AllocationOptimizer {

    static final double DISPATCH_DELAY_MINUTES = 5.0;
    static final double TRAVEL_CUTOFF_MINUTES = 90.0;
    public static final String ALGORITHM = "PRIORITY_GREEDY_V1";

    private final DemandEstimator demandEstimator;
    private final HospitalRanker hospitalRanker;
    private final ShelterRanker shelterRanker;
    private final DijkstraRouter router;

    public AllocationOptimizer(DemandEstimator demandEstimator, HospitalRanker hospitalRanker,
                               ShelterRanker shelterRanker, DijkstraRouter router) {
        this.demandEstimator = demandEstimator;
        this.hospitalRanker = hospitalRanker;
        this.shelterRanker = shelterRanker;
        this.router = router;
    }

    public AllocationResult allocate(AllocationInput input) {
        if (input.graph().isEmpty()) {
            throw new IllegalArgumentException("The road graph is empty");
        }
        return new Run(input).execute();
    }

    private record Scored<T>(T item, double score, double minutes) {
    }

    /** Mutable state of one planning run. */
    private final class Run {

        private final AllocationInput in;
        private final RoadGraph graph;
        private final Map<UUID, AmbulanceInfo> ambulancePool = new LinkedHashMap<>();
        private final Map<UUID, TeamInfo> teamPool = new LinkedHashMap<>();
        private final Map<UUID, Integer> supplyRemaining = new LinkedHashMap<>();
        private final Map<UUID, Integer> hospitalBeds = new HashMap<>();
        private final Map<UUID, Integer> hospitalIcu = new HashMap<>();
        private final Map<UUID, Integer> shelterPlaces = new HashMap<>();
        private final Map<String, ShortestPathTree> trees = new HashMap<>();
        private final int maxAmbulanceCapacity;
        private final List<ZoneState> states = new ArrayList<>();

        Run(AllocationInput in) {
            this.in = in;
            this.graph = in.graph();
            in.ambulances().stream().sorted(Comparator.comparing(AmbulanceInfo::label))
                    .forEach(a -> ambulancePool.put(a.id(), a));
            in.teams().stream().sorted(Comparator.comparing(TeamInfo::label))
                    .forEach(t -> teamPool.put(t.id(), t));
            in.supplies().forEach(s -> supplyRemaining.put(s.id(), s.quantity()));
            in.hospitals().forEach(h -> {
                hospitalBeds.put(h.id(), h.availableBeds());
                hospitalIcu.put(h.id(), h.availableIcuBeds());
            });
            in.shelters().forEach(s -> shelterPlaces.put(s.id(), s.availableCapacity()));
            this.maxAmbulanceCapacity = in.ambulances().stream().mapToInt(AmbulanceInfo::capacity).max().orElse(1);
            for (ZoneInfo zone : in.zones()) {
                states.add(new ZoneState(zone, demandEstimator.estimate(zone),
                        graph.nearestNode(zone.latitude(), zone.longitude()).orElseThrow().id()));
            }
        }

        AllocationResult execute() {
            // Round 1: baseline coverage, one responder of each needed kind per zone.
            for (ZoneState state : states) {
                if (state.demand.ambulances() > 0 && state.ambulances.isEmpty()) {
                    assignAmbulance(state, 1);
                }
                if (state.demand.rescueTeams() > 0 && state.teams.isEmpty()) {
                    assignTeam(state, 1);
                }
            }
            // Round 2: surge coverage up to the estimated demand, highest priority first.
            for (ZoneState state : states) {
                while (state.ambulances.size() < state.demand.ambulances() && assignAmbulance(state, 2)) {
                    // keep assigning
                }
                while (state.teams.size() < state.demand.rescueTeams() && assignTeam(state, 2)) {
                    // keep assigning
                }
                if (state.ambulances.size() < state.demand.ambulances()) {
                    state.shortage("Ambulance shortfall: needs " + state.demand.ambulances()
                            + ", assigned " + state.ambulances.size());
                }
                if (state.teams.size() < state.demand.rescueTeams()) {
                    state.shortage("Rescue team shortfall: needs " + state.demand.rescueTeams()
                            + ", assigned " + state.teams.size());
                }
            }
            for (ZoneState state : states) {
                drawSupplies(state);
                chooseHospital(state);
                chooseShelter(state);
                buildRoutesAndTiming(state);
            }
            return finish();
        }

        // ---------------- ambulances / teams ----------------

        private boolean assignAmbulance(ZoneState state, int round) {
            List<Scored<AmbulanceInfo>> candidates = new ArrayList<>();
            for (AmbulanceInfo a : ambulancePool.values()) {
                ShortestPathTree tree = treeFrom(nodeOf(a.latitude(), a.longitude()), RoutingProfile.AMBULANCE);
                if (!tree.reachable(state.node)) {
                    continue;
                }
                double minutes = tree.minutesTo(state.node);
                double timeScore = 1.0 - Math.min(1.0, minutes / TRAVEL_CUTOFF_MINUTES);
                double score = 100.0 * (0.6 * timeScore
                        + 0.3 * typeSuitability(a.type(), state.zone.severity())
                        + 0.1 * ((double) a.capacity() / maxAmbulanceCapacity));
                candidates.add(new Scored<>(a, score, minutes));
            }
            candidates.sort((x, y) -> compare(x, y, x.item().label(), y.item().label()));
            if (candidates.isEmpty()) {
                return false;
            }
            Scored<AmbulanceInfo> best = candidates.get(0);
            ambulancePool.remove(best.item().id());
            state.ambulances.add(new ResourceAssignment(best.item().id(), best.item().label(),
                    best.item().type().name(), round1(best.minutes()), round1(best.score()), round));
            String note = String.format(Locale.US,
                    "Ambulance %s (%s) assigned in round %d (%s): %.1f min away, score %.1f",
                    best.item().label(), best.item().type(), round, roundMeaning(round),
                    best.minutes(), best.score());
            if (candidates.size() > 1) {
                Scored<AmbulanceInfo> next = candidates.get(1);
                note += String.format(Locale.US, ", chosen over %s (score %.1f)", next.item().label(), next.score());
            }
            state.notes.add(note);
            return true;
        }

        private boolean assignTeam(ZoneState state, int round) {
            List<Scored<TeamInfo>> candidates = new ArrayList<>();
            for (TeamInfo t : teamPool.values()) {
                ShortestPathTree tree = treeFrom(nodeOf(t.latitude(), t.longitude()), RoutingProfile.RESCUE_TEAM);
                if (!tree.reachable(state.node)) {
                    continue;
                }
                double minutes = tree.minutesTo(state.node);
                double timeScore = 1.0 - Math.min(1.0, minutes / TRAVEL_CUTOFF_MINUTES);
                double score = 100.0 * (0.6 * timeScore
                        + 0.4 * specializationMatch(t.specialization(), state.zone.disasterType()));
                candidates.add(new Scored<>(t, score, minutes));
            }
            candidates.sort((x, y) -> compare(x, y, x.item().label(), y.item().label()));
            if (candidates.isEmpty()) {
                return false;
            }
            Scored<TeamInfo> best = candidates.get(0);
            teamPool.remove(best.item().id());
            state.teams.add(new ResourceAssignment(best.item().id(), best.item().label(),
                    best.item().specialization().name(), round1(best.minutes()), round1(best.score()), round));
            String note = String.format(Locale.US,
                    "Rescue team %s (%s) assigned in round %d (%s): %.1f min away, score %.1f",
                    best.item().label(), best.item().specialization(), round, roundMeaning(round),
                    best.minutes(), best.score());
            if (candidates.size() > 1) {
                Scored<TeamInfo> next = candidates.get(1);
                note += String.format(Locale.US, ", chosen over %s (score %.1f)", next.item().label(), next.score());
            }
            state.notes.add(note);
            return true;
        }

        private <T> int compare(Scored<T> x, Scored<T> y, String labelX, String labelY) {
            int byScore = Double.compare(y.score(), x.score());
            if (byScore != 0) {
                return byScore;
            }
            int byTime = Double.compare(x.minutes(), y.minutes());
            return byTime != 0 ? byTime : labelX.compareTo(labelY);
        }

        /** Serious zones need advanced ambulances; low-severity zones should not waste them. */
        private double typeSuitability(AmbulanceType type, Severity severity) {
            return switch (severity) {
                case HIGH, CRITICAL -> switch (type) {
                    case MOBILE_ICU -> 1.0;
                    case ADVANCED_LIFE_SUPPORT -> 0.85;
                    case BASIC_LIFE_SUPPORT -> 0.5;
                };
                case MODERATE -> switch (type) {
                    case BASIC_LIFE_SUPPORT -> 1.0;
                    case ADVANCED_LIFE_SUPPORT -> 0.8;
                    case MOBILE_ICU -> 0.6;
                };
                case LOW -> switch (type) {
                    case BASIC_LIFE_SUPPORT -> 1.0;
                    case ADVANCED_LIFE_SUPPORT -> 0.7;
                    case MOBILE_ICU -> 0.4;
                };
            };
        }

        private double specializationMatch(RescueSpecialization specialization, DisasterType disaster) {
            if (specialization == RescueSpecialization.MEDICAL_FIRST_RESPONSE) {
                return 0.4;
            }
            return switch (disaster) {
                case FLOOD -> specialization == RescueSpecialization.WATER_RESCUE ? 1.0
                        : specialization == RescueSpecialization.SEARCH_AND_RESCUE ? 0.7 : 0.3;
                case CYCLONE -> specialization == RescueSpecialization.SEARCH_AND_RESCUE ? 1.0
                        : specialization == RescueSpecialization.WATER_RESCUE ? 0.7 : 0.3;
                case EARTHQUAKE, LANDSLIDE -> specialization == RescueSpecialization.STRUCTURAL_COLLAPSE ? 1.0
                        : specialization == RescueSpecialization.SEARCH_AND_RESCUE ? 0.8 : 0.3;
                case FIRE -> specialization == RescueSpecialization.FIRE_RESCUE ? 1.0
                        : specialization == RescueSpecialization.SEARCH_AND_RESCUE ? 0.6 : 0.3;
                case OTHER -> specialization == RescueSpecialization.SEARCH_AND_RESCUE ? 0.8 : 0.5;
            };
        }

        private String roundMeaning(int round) {
            return round == 1 ? "baseline coverage" : "additional capacity";
        }

        // ---------------- supplies ----------------

        private void drawSupplies(ZoneState state) {
            draw(state, c -> c.isMedical(), state.demand.medicalSupplyUnits(), "medical supply");
            draw(state, c -> c == SupplyCategory.FOOD, state.demand.foodUnits(), "food");
            draw(state, c -> c == SupplyCategory.WATER, state.demand.waterUnits(), "water");
        }

        private void draw(ZoneState state, Predicate<SupplyCategory> categories, int needed, String label) {
            if (needed <= 0) {
                return;
            }
            int remainingNeed = needed;
            List<SupplyInfo> lines = new ArrayList<>(in.supplies().stream()
                    .filter(s -> categories.test(s.category()))
                    .toList());
            lines.sort(Comparator.<SupplyInfo>comparingInt(s -> -supplyRemaining.get(s.id()))
                    .thenComparing(SupplyInfo::name));
            for (SupplyInfo line : lines) {
                if (remainingNeed == 0) {
                    break;
                }
                int available = supplyRemaining.get(line.id());
                int take = Math.min(available, remainingNeed);
                if (take <= 0) {
                    continue;
                }
                supplyRemaining.put(line.id(), available - take);
                state.supplies.add(new SupplyAssignment(line.id(), line.name(), line.category(), take, line.unit()));
                remainingNeed -= take;
            }
            if (remainingNeed > 0) {
                state.shortage("Shortage of " + label + ": needs " + needed + ", only " + (needed - remainingNeed)
                        + " available");
            }
        }

        // ---------------- hospital / shelter ----------------

        private void chooseHospital(ZoneState state) {
            ShortestPathTree tree = treeFrom(state.node, RoutingProfile.AMBULANCE);
            List<HospitalRanker.Candidate> candidates = new ArrayList<>();
            Map<UUID, UUID> nodeByHospital = new HashMap<>();
            for (HospitalInfo h : in.hospitals()) {
                UUID node = nodeOf(h.latitude(), h.longitude());
                if (!tree.reachable(node)) {
                    continue;
                }
                nodeByHospital.put(h.id(), node);
                candidates.add(new HospitalRanker.Candidate(h.id(), h.name(), hospitalBeds.get(h.id()),
                        hospitalIcu.get(h.id()), h.specialization(), h.ambulanceAccessible(), h.status(),
                        tree.minutesTo(node)));
            }
            int patients = state.demand.patients();
            List<HospitalRanker.Ranked> ranked = hospitalRanker.rank(
                    new HospitalRanker.Need(state.zone.disasterType(), state.zone.severity(), patients), candidates);
            if (ranked.isEmpty()) {
                state.warnings.add("No reachable hospital with free beds is available");
                return;
            }
            HospitalRanker.Ranked best = ranked.get(0);
            UUID id = best.candidate().id();
            int beds = hospitalBeds.get(id);
            int placed = Math.min(patients, beds);
            hospitalBeds.put(id, beds - placed);
            int icuNeeded = HospitalRanker.icuNeeded(state.zone.severity(), patients);
            hospitalIcu.put(id, hospitalIcu.get(id) - Math.min(icuNeeded, hospitalIcu.get(id)));
            int coverage = (int) Math.min(100, Math.round(100.0 * beds / patients));

            Map<String, Double> breakdown = new LinkedHashMap<>();
            breakdown.put("capacity", best.capacityPoints());
            breakdown.put("icu", best.icuPoints());
            breakdown.put("distance", best.distancePoints());
            breakdown.put("accessibility", best.accessibilityPoints());
            breakdown.put("specialization", best.specializationPoints());
            state.hospital = new FacilityChoice(id, best.candidate().name(), best.totalScore(),
                    round1(best.candidate().travelMinutes()), round1(tree.distanceKmTo(nodeByHospital.get(id))),
                    coverage, breakdown);
            state.hospitalNode = nodeByHospital.get(id);

            String note = String.format(Locale.US,
                    "Hospital %s selected (score %.1f): %d free beds for %d expected patients, %.1f min away",
                    best.candidate().name(), best.totalScore(), beds, patients, best.candidate().travelMinutes());
            if (ranked.size() > 1) {
                note += String.format(Locale.US, "; runner-up %s (score %.1f)",
                        ranked.get(1).candidate().name(), ranked.get(1).totalScore());
            }
            state.notes.add(note);
            if (coverage < 100) {
                state.warnings.add("Hospital beds cover only " + coverage + "% of the expected patients");
            }
        }

        private void chooseShelter(ZoneState state) {
            ShortestPathTree tree = treeFrom(state.node, RoutingProfile.AMBULANCE);
            List<ShelterRanker.Candidate> candidates = new ArrayList<>();
            Map<UUID, UUID> nodeByShelter = new HashMap<>();
            for (ShelterInfo s : in.shelters()) {
                UUID node = nodeOf(s.latitude(), s.longitude());
                if (!tree.reachable(node)) {
                    continue;
                }
                nodeByShelter.put(s.id(), node);
                candidates.add(new ShelterRanker.Candidate(s.id(), s.name(), shelterPlaces.get(s.id()),
                        s.accessibility(), s.facilities(), s.status(), tree.minutesTo(node)));
            }
            int people = state.demand.displaced();
            List<ShelterRanker.Ranked> ranked = shelterRanker.rank(people, candidates);
            if (ranked.isEmpty()) {
                state.warnings.add("No reachable shelter with free places is available");
                return;
            }
            ShelterRanker.Ranked best = ranked.get(0);
            UUID id = best.candidate().id();
            int places = shelterPlaces.get(id);
            shelterPlaces.put(id, places - Math.min(people, places));
            int coverage = (int) Math.min(100, Math.round(100.0 * places / Math.max(1, people)));

            Map<String, Double> breakdown = new LinkedHashMap<>();
            breakdown.put("distance", best.distancePoints());
            breakdown.put("capacity", best.capacityPoints());
            breakdown.put("accessibility", best.accessibilityPoints());
            breakdown.put("facilities", best.facilityPoints());
            state.shelter = new FacilityChoice(id, best.candidate().name(), best.totalScore(),
                    round1(best.candidate().travelMinutes()), round1(tree.distanceKmTo(nodeByShelter.get(id))),
                    coverage, breakdown);

            state.notes.add(String.format(Locale.US,
                    "Shelter %s selected (score %.1f): %d free places for %d displaced people, %.1f min away",
                    best.candidate().name(), best.totalScore(), places, people, best.candidate().travelMinutes()));
            if (coverage < 100) {
                state.warnings.add("Shelter places cover only " + coverage + "% of the displaced population");
            }
        }

        // ---------------- routes / timing ----------------

        private void buildRoutesAndTiming(ZoneState state) {
            double fastest = Double.POSITIVE_INFINITY;
            ResourceAssignment first = null;
            RoutingProfile firstProfile = RoutingProfile.AMBULANCE;
            for (ResourceAssignment a : state.ambulances) {
                if (a.travelMinutes() < fastest) {
                    fastest = a.travelMinutes();
                    first = a;
                    firstProfile = RoutingProfile.AMBULANCE;
                }
            }
            for (ResourceAssignment t : state.teams) {
                if (t.travelMinutes() < fastest) {
                    fastest = t.travelMinutes();
                    first = t;
                    firstProfile = RoutingProfile.RESCUE_TEAM;
                }
            }
            if (first == null) {
                state.warnings.add("No responder could be assigned to this zone");
                state.shortfall = true;
                return;
            }
            state.estimatedResponse = round1(fastest + DISPATCH_DELAY_MINUTES);

            // Route of the fastest responder to the zone.
            UUID responderNode = responderNode(first.resourceId(), firstProfile);
            if (responderNode != null) {
                treeFrom(responderNode, firstProfile).pathTo(state.node)
                        .ifPresent(path -> state.responderRoute.addAll(path.nodeIds()));
            }
            // Evacuation route from the zone to the chosen hospital.
            if (state.hospitalNode != null) {
                treeFrom(state.node, RoutingProfile.AMBULANCE).pathTo(state.hospitalNode)
                        .ifPresent(path -> state.evacuationRoute.addAll(path.nodeIds()));
            }
        }

        private UUID responderNode(UUID resourceId, RoutingProfile profile) {
            if (profile == RoutingProfile.AMBULANCE) {
                return in.ambulances().stream().filter(a -> a.id().equals(resourceId)).findFirst()
                        .map(a -> nodeOf(a.latitude(), a.longitude())).orElse(null);
            }
            return in.teams().stream().filter(t -> t.id().equals(resourceId)).findFirst()
                    .map(t -> nodeOf(t.latitude(), t.longitude())).orElse(null);
        }

        // ---------------- finish ----------------

        private AllocationResult finish() {
            List<String> warnings = new ArrayList<>();
            for (SupplyInfo s : in.supplies()) {
                int left = supplyRemaining.get(s.id());
                if (left < s.minThreshold() && left < s.quantity()) {
                    warnings.add("Stock of " + s.name() + " would fall to " + left + " " + s.unit()
                            + " (minimum " + s.minThreshold() + ")");
                }
            }
            List<ZoneAllocation> zones = new ArrayList<>();
            double weighted = 0;
            double weights = 0;
            double worst = 0;
            boolean anyTime = false;
            int shortfalls = 0;
            for (ZoneState s : states) {
                if (s.shortfall) {
                    shortfalls++;
                }
                if (s.estimatedResponse != null) {
                    anyTime = true;
                    weighted += s.zone.priorityScore() * s.estimatedResponse;
                    weights += s.zone.priorityScore();
                    worst = Math.max(worst, s.estimatedResponse);
                }
                List<String> allWarnings = new ArrayList<>(s.warnings);
                zones.add(new ZoneAllocation(s.zone, s.demand, List.copyOf(s.ambulances), List.copyOf(s.teams),
                        List.copyOf(s.supplies), s.hospital, s.shelter, List.copyOf(s.responderRoute),
                        List.copyOf(s.evacuationRoute), s.estimatedResponse, List.copyOf(s.notes),
                        allWarnings, s.shortfall));
            }
            Double average = anyTime && weights > 0 ? round1(weighted / weights) : null;
            return new AllocationResult(zones, warnings, average, anyTime ? round1(worst) : null, shortfalls);
        }

        // ---------------- helpers ----------------

        private UUID nodeOf(double latitude, double longitude) {
            return graph.nearestNode(latitude, longitude).orElseThrow().id();
        }

        private ShortestPathTree treeFrom(UUID node, RoutingProfile profile) {
            return trees.computeIfAbsent(profile.name() + ":" + node, key -> router.computeFrom(graph, node, profile));
        }

        private double round1(double value) {
            return Math.round(value * 10.0) / 10.0;
        }
    }

    /** Working data for one zone while the plan is being built. */
    private static final class ZoneState {
        final ZoneInfo zone;
        final ZoneDemand demand;
        final UUID node;
        final List<ResourceAssignment> ambulances = new ArrayList<>();
        final List<ResourceAssignment> teams = new ArrayList<>();
        final List<SupplyAssignment> supplies = new ArrayList<>();
        final List<UUID> responderRoute = new ArrayList<>();
        final List<UUID> evacuationRoute = new ArrayList<>();
        final List<String> notes = new ArrayList<>();
        final List<String> warnings = new ArrayList<>();
        FacilityChoice hospital;
        FacilityChoice shelter;
        UUID hospitalNode;
        Double estimatedResponse;
        boolean shortfall;

        ZoneState(ZoneInfo zone, ZoneDemand demand, UUID node) {
            this.zone = zone;
            this.demand = demand;
            this.node = node;
        }

        void shortage(String message) {
            warnings.add(message);
            shortfall = true;
        }
    }
}
