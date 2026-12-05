package com.project.crisisresponse.common;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/** Small helpers to build optional filters; a null result means "no filter" and is ignored by and(). */
public final class SpecUtils {

    private SpecUtils() {
    }

    public static <T> Specification<T> equal(String field, Object value) {
        if (value == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get(field), value);
    }

    public static <T> Specification<T> containsIgnoreCase(String field, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = "%" + text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.<String>get(field)), pattern, '\\');
    }
}
