package com.project.crisisresponse.resource;

public enum SupplyCategory {
    MEDICINE,
    FIRST_AID,
    EQUIPMENT,
    FOOD,
    WATER;

    /** Categories counted as "medical supply units" in demand estimation. */
    public boolean isMedical() {
        return this == MEDICINE || this == FIRST_AID || this == EQUIPMENT;
    }
}
