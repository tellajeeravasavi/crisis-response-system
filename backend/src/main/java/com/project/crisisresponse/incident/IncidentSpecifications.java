package com.project.crisisresponse.incident;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/** Builds the WHERE clause for the incident list from optional filters. */
public final class IncidentSpecifications {

    private IncidentSpecifications() {
    }

    public static Specification<Incident> filter(IncidentStatus status, DisasterType disasterType,
                                                 Severity severity, String search, boolean includeArchived) {
        Specification<Incident> spec = (root, query, cb) -> cb.conjunction();

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        } else if (!includeArchived) {
            spec = spec.and((root, query, cb) -> cb.notEqual(root.get("status"), IncidentStatus.ARCHIVED));
        }
        if (disasterType != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("disasterType"), disasterType));
        }
        if (severity != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("severity"), severity));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.<String>get("title")), pattern, '\\'),
                    cb.like(cb.lower(root.<String>get("description")), pattern, '\\')));
        }
        return spec;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
