package com.project.crisisresponse.resource;

import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResourceStatusPolicyTest {

    private static final Set<Role> ADMIN = EnumSet.of(Role.ADMIN);
    private static final Set<Role> COORDINATOR = EnumSet.of(Role.RESPONSE_COORDINATOR);
    private static final Set<Role> OPERATOR = EnumSet.of(Role.FIELD_OPERATOR);
    private static final Set<Role> VIEWER = EnumSet.of(Role.VIEWER);

    @Test
    void adminsAndCoordinatorsMayUseAnyTransition() {
        for (ResourceStatus from : ResourceStatus.values()) {
            for (ResourceStatus to : ResourceStatus.values()) {
                assertThatCode(() -> ResourceStatusPolicy.assertAllowed(ADMIN, from, to)).doesNotThrowAnyException();
                assertThatCode(() -> ResourceStatusPolicy.assertAllowed(COORDINATOR, from, to)).doesNotThrowAnyException();
            }
        }
    }

    @Test
    void fieldOperatorsMayReportProgressOnResourcesOnAssignment() {
        assertThatCode(() -> ResourceStatusPolicy.assertAllowed(OPERATOR, ResourceStatus.ASSIGNED, ResourceStatus.IN_TRANSIT))
                .doesNotThrowAnyException();
        assertThatCode(() -> ResourceStatusPolicy.assertAllowed(OPERATOR, ResourceStatus.IN_TRANSIT, ResourceStatus.BUSY))
                .doesNotThrowAnyException();
        assertThatCode(() -> ResourceStatusPolicy.assertAllowed(OPERATOR, ResourceStatus.BUSY, ResourceStatus.AVAILABLE))
                .doesNotThrowAnyException();
    }

    @Test
    void fieldOperatorsCannotTakeResourcesOutOfServiceOrTouchIdleOnes() {
        assertThatThrownBy(() -> ResourceStatusPolicy.assertAllowed(OPERATOR, ResourceStatus.ASSIGNED, ResourceStatus.MAINTENANCE))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> ResourceStatusPolicy.assertAllowed(OPERATOR, ResourceStatus.AVAILABLE, ResourceStatus.BUSY))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> ResourceStatusPolicy.assertAllowed(OPERATOR, ResourceStatus.MAINTENANCE, ResourceStatus.AVAILABLE))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void viewersCannotChangeStatus() {
        assertThatThrownBy(() -> ResourceStatusPolicy.assertAllowed(VIEWER, ResourceStatus.ASSIGNED, ResourceStatus.BUSY))
                .isInstanceOf(AccessDeniedException.class);
    }
}
