# Zone priority scoring

Every affected zone gets a score from 0 to 100 and a class. The score is **deterministic** (same input, same
output) and **explainable** (the points of each factor are stored with the zone).

| Factor | Max | Rule | Why it matters |
|---|---|---|---|
| Severity | 30 | LOW 5, MODERATE 12, HIGH 21, CRITICAL 30 | How bad conditions are on the ground |
| Population exposed | 20 | `20 * min(1, ln(1+pop) / ln(1+10000))` | More people at risk; log scale so 10,000 people is not "twice as urgent" as 5,000 |
| Vulnerable share | 25 | `25 * min(1, (vulnerable/population) / 0.30)` | Children, elderly, disabled and injured cannot self-evacuate. The SHARE is used so a large zone is not penalised just for being large; it saturates at 30% |
| Access difficulty | 15 | GOOD 0, LIMITED 5, POOR 10, CUT_OFF 15 | Hard-to-reach zones need earlier planning because response takes longer |
| Facility scarcity | 10 | no hospital nearby 6, one 3, two or more 0; no shelter 4, one 2, two or more 0 | Few nearby hospitals/shelters means fewer fallback options |

Classes: **CRITICAL >= 75**, **HIGH >= 55**, **MEDIUM >= 35**, otherwise **LOW**.

Worked example (Zone with HIGH severity, 3,200 people of whom 540 are vulnerable, POOR roads, 1 hospital, 1 shelter):

    severity       21.00
    population     17.53   (ln 3201 / ln 10001 = 0.876 -> x 20)
    vulnerability  14.06   (540/3200 = 16.9% -> 0.5625 of 30% -> x 25)
    access         10.00
    facility        5.00   (3 + 2)
    ------------------------
    total          67.59   -> HIGH

Limitations (be honest about them in the evaluation):
- The weights are expert-chosen, not learned from data. Phase 9 adds an ML model that is shown *beside* this score.
- "Facility scarcity" uses counts entered by the coordinator. Phase 8 replaces it with real resource availability.
