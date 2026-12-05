package com.project.crisisresponse.resource;

import com.project.crisisresponse.user.Role;
import org.springframework.security.access.AccessDeniedException;

import java.util.EnumSet;
import java.util.Set;

/**
 * Who may move a resource to which status.
 * - Admins and coordinators: any status.
 * - Field operators: only resources that are already on assignment, and only to
 *   IN_TRANSIT, BUSY or AVAILABLE (they report progress, they do not take resources out of service).
 */
public final class ResourceStatusPolicy {

    private static final Set<ResourceStatus> OPERATOR_TARGETS =
            EnumSet.of(ResourceStatus.IN_TRANSIT, ResourceStatus.BUSY, ResourceStatus.AVAILABLE);

    private ResourceStatusPolicy() {
    }

    public static void assertAllowed(Set<Role> roles, ResourceStatus current, ResourceStatus target) {
        if (roles.contains(Role.ADMIN) || roles.contains(Role.RESPONSE_COORDINATOR)) {
            return;
        }
        if (roles.contains(Role.FIELD_OPERATOR)
                && current.isOnAssignment() && OPERATOR_TARGETS.contains(target)) {
            return;
        }
        throw new AccessDeniedException("Not allowed to change the status from " + current + " to " + target);
    }
}
