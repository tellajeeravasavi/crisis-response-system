package com.project.crisisresponse.incident;

import com.project.crisisresponse.exception.BusinessRuleException;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.project.crisisresponse.incident.IncidentStatus.ACTIVE;
import static com.project.crisisresponse.incident.IncidentStatus.ARCHIVED;
import static com.project.crisisresponse.incident.IncidentStatus.ASSESSING;
import static com.project.crisisresponse.incident.IncidentStatus.CONTAINED;
import static com.project.crisisresponse.incident.IncidentStatus.REPORTED;
import static com.project.crisisresponse.incident.IncidentStatus.RESOLVED;
import static com.project.crisisresponse.incident.IncidentStatus.RESPONSE_IN_PROGRESS;

/**
 * The incident lifecycle as a small state machine. All transition rules live here,
 * so they are easy to read, test and change.
 *
 * REPORTED -> ASSESSING -> ACTIVE -> RESPONSE_IN_PROGRESS -> CONTAINED -> RESOLVED -> ARCHIVED
 * An incident can be cancelled (ARCHIVED) before the response starts, or after it is resolved.
 */
public final class IncidentStatusPolicy {

    private static final Map<IncidentStatus, Set<IncidentStatus>> ALLOWED = new EnumMap<>(IncidentStatus.class);

    static {
        ALLOWED.put(REPORTED, EnumSet.of(ASSESSING, ACTIVE, ARCHIVED));
        ALLOWED.put(ASSESSING, EnumSet.of(ACTIVE, ARCHIVED));
        ALLOWED.put(ACTIVE, EnumSet.of(RESPONSE_IN_PROGRESS, CONTAINED, ARCHIVED));
        ALLOWED.put(RESPONSE_IN_PROGRESS, EnumSet.of(CONTAINED, RESOLVED));
        ALLOWED.put(CONTAINED, EnumSet.of(RESPONSE_IN_PROGRESS, RESOLVED));
        ALLOWED.put(RESOLVED, EnumSet.of(ARCHIVED));
        ALLOWED.put(ARCHIVED, EnumSet.noneOf(IncidentStatus.class));
    }

    private IncidentStatusPolicy() {
    }

    public static Set<IncidentStatus> allowedFrom(IncidentStatus from) {
        return Collections.unmodifiableSet(ALLOWED.get(from));
    }

    public static boolean canTransition(IncidentStatus from, IncidentStatus to) {
        return ALLOWED.get(from).contains(to);
    }

    public static void assertTransition(IncidentStatus from, IncidentStatus to) {
        if (!canTransition(from, to)) {
            throw new BusinessRuleException("Cannot change incident status from " + from + " to " + to
                    + ". Allowed next statuses: " + allowedFrom(from));
        }
    }
}
