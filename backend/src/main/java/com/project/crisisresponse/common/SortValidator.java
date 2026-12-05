package com.project.crisisresponse.common;

import com.project.crisisresponse.exception.InvalidRequestException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;
import java.util.TreeSet;

/** Only allow sorting by known columns, so clients cannot make the database sort by arbitrary fields. */
public final class SortValidator {

    private SortValidator() {
    }

    public static void validate(Pageable pageable, Set<String> allowedProperties) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowedProperties.contains(order.getProperty())) {
                throw new InvalidRequestException("sort", "Cannot sort by '" + order.getProperty()
                        + "'. Allowed: " + new TreeSet<>(allowedProperties));
            }
        }
    }
}
