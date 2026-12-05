package com.project.crisisresponse.allocation.engine;

/**
 * Estimates what a zone needs. The rule-based version is used now; Phase 9 adds a
 * machine-learning implementation behind the same interface.
 */
public interface DemandEstimator {

    AllocationModel.ZoneDemand estimate(AllocationModel.ZoneInfo zone);
}
