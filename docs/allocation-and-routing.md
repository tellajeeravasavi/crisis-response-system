# Routing, hospital/shelter ranking and resource allocation (Phases 5-8)

All numbers below are implemented in plain Java classes with unit tests. Data is simulated.

## 1. Route recommendation: Dijkstra

* The road network is a weighted graph: nodes are junctions/towns, roads are edges. A road marked BLOCKED is
  left out of the graph, so every route found is feasible by construction.
* Edge weight = base travel minutes x risk multiplier.
  Ambulances: LOW 1.0, MEDIUM 1.3, HIGH 2.0. Rescue teams: LOW 1.0, MEDIUM 1.15, HIGH 1.4
  (ambulances carry patients, so they avoid risky roads more strongly).
* Algorithm: Dijkstra with a binary-heap priority queue, **O((V + E) log V)**.
  One run from a source gives travel times to every node, which the optimizer reuses.
* Why not A*? The graph is small, and a straight-line heuristic is not reliable for risk-adjusted time.
  Why not Bellman-Ford? Weights are never negative, so its extra cost is not needed.
* Coordinates (zones, ambulances, hospitals...) are snapped to the nearest node with the haversine distance.
  A real map provider can replace the simulated network later without changing the algorithm.

## 2. Hospital score (out of 100)

| Factor | Points | Rule |
|---|---|---|
| Capacity | 30 | free beds compared with expected patients |
| ICU | 20 | free ICU beds compared with expected ICU need (10% of patients, only for HIGH/CRITICAL zones) |
| Distance | 25 | 25 x (1 - travel minutes / 60), never below 0 |
| Accessibility | 10 | ambulances can reach the entrance |
| Specialization | 15 | exact match for the disaster (fire: burns, quake/cyclone/landslide: trauma) 100%, general 60%, other 20% |

A LIMITED hospital keeps 70% of its capacity and ICU points. Closed or full hospitals, hospitals with no free
beds and unreachable hospitals are not candidates.

## 3. Shelter score (out of 100)

Distance 35, capacity 35, road accessibility 15 (GOOD 15, LIMITED 10, POOR 5, CUT_OFF excluded),
essential facilities 15 (water, food, medical, sanitation, power). Full/closed/unreachable shelters are excluded.

## 4. Demand estimate (rule based, replaced/augmented by ML in Phase 9)

| Need | Assumption |
|---|---|
| Patients | max(entered medical requirement, 10% of vulnerable people, 0.5% of population) |
| Ambulances | 1 per 25 patients (at least 1) |
| Rescue teams | 1 per 40 people needing rescue |
| Medical supply units | 1 per 5 patients |
| People needing shelter | max(vulnerable people, 30% of population) |
| Food / water | the quantities entered for the zone |

## 5. Resource allocation: priority-ordered greedy with a baseline guarantee

**Problem.** Give limited ambulances, rescue teams and supplies, plus a hospital and a shelter, to several zones
so the most urgent zones are served first without leaving any zone with nothing.

**Objective.** Maximise priority-weighted coverage of demand while keeping response times short.

**Constraints.** A resource serves one zone; only AVAILABLE resources are used; a resource needs an open road
path to the zone; supplies, hospital beds and shelter places never go below zero (they are tracked while the
plan is built, so two zones cannot be given the same free beds).

**Algorithm.**
1. Sort zones by priority score (highest first); estimate each zone's demand.
2. *Round 1 (baseline):* in priority order, every zone gets one ambulance and one team if it needs them.
3. *Round 2 (surge):* in priority order, zones get more until their estimated demand is met.
   Each pick takes the best-scoring candidate, not simply the nearest:
   ambulance score = 60% travel time + 30% type suitability + 10% capacity;
   team score = 60% travel time + 40% specialization match.
   Advanced ambulances are matched to serious zones so they are not wasted on minor ones.
4. Supplies (medical, food, water) are drawn in priority order from the largest stock lines.
5. Hospital and shelter come from the rankers using the *remaining* capacity.
6. Routes and response times come from Dijkstra. Estimated response = travel time of the fastest responder + 5 minutes dispatch.

**Complexity.** R Dijkstra runs, O(R (V + E) log V), plus O(Z (A + T)) scoring, with Z zones, A ambulances,
T teams. Instant at this scale.

**Why greedy?** It is deterministic, easy to explain and test. It is not guaranteed optimal. The upgrade path is
an assignment solver (Hungarian algorithm) or integer linear programming, which can be dropped in behind the same
`AllocationOptimizer` input and output.

## 6. Plans

* Generating a plan creates a new **DRAFT version** and reserves nothing. Older drafts become SUPERSEDED.
* **Approve** re-checks every resource and supply (the situation may have changed), then marks ambulances and teams
  ASSIGNED to their zones and deducts the supplies. Only one APPROVED plan per incident is allowed.
* **Cancel** an approved plan releases the resources and returns the supplies.
* **Explain Plan** is built from the stored decision facts (scores, counts, runner-ups). No number is invented.

## Limitations to state honestly

* The weights and ratios are documented assumptions, not learned from real data.
* Hospital beds and shelter places are tracked while a plan is built but are not reserved when it is approved.
* Resource locations are snapped to the nearest network node; there is no live traffic.
* Field operators may update the status of resources that are on assignment, but there is no per-user assignment yet.
