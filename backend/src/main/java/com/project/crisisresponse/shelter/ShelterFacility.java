package com.project.crisisresponse.shelter;

import java.util.EnumSet;
import java.util.Set;

public enum ShelterFacility {
    WATER,
    FOOD,
    MEDICAL,
    SANITATION,
    POWER,
    BEDDING,
    CHILD_CARE;

    /** The facilities that matter most when ranking shelters. */
    public static final Set<ShelterFacility> ESSENTIAL =
            EnumSet.of(WATER, FOOD, MEDICAL, SANITATION, POWER);
}
