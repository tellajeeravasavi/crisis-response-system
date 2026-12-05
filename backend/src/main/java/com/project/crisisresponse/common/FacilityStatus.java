package com.project.crisisresponse.common;

/** Operating state of a hospital or shelter. */
public enum FacilityStatus {
    OPERATIONAL,
    LIMITED,
    FULL,
    CLOSED;

    /** FULL and CLOSED facilities can not receive more people. */
    public boolean canReceivePeople() {
        return this == OPERATIONAL || this == LIMITED;
    }
}
