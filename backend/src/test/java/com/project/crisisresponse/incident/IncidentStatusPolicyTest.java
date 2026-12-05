package com.project.crisisresponse.incident;

import com.project.crisisresponse.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidentStatusPolicyTest {

    @Test
    void normalLifecycleIsAllowedStepByStep() {
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.REPORTED, IncidentStatus.ASSESSING)).isTrue();
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.ASSESSING, IncidentStatus.ACTIVE)).isTrue();
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.ACTIVE, IncidentStatus.RESPONSE_IN_PROGRESS)).isTrue();
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.RESPONSE_IN_PROGRESS, IncidentStatus.CONTAINED)).isTrue();
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.CONTAINED, IncidentStatus.RESOLVED)).isTrue();
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.RESOLVED, IncidentStatus.ARCHIVED)).isTrue();
    }

    @Test
    void skippingAheadIsRejected() {
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.REPORTED, IncidentStatus.RESOLVED)).isFalse();
        assertThatThrownBy(() -> IncidentStatusPolicy.assertTransition(IncidentStatus.REPORTED, IncidentStatus.RESOLVED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("REPORTED")
                .hasMessageContaining("RESOLVED");
    }

    @Test
    void archivedIsTerminal() {
        for (IncidentStatus target : IncidentStatus.values()) {
            assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.ARCHIVED, target)).isFalse();
        }
        assertThat(IncidentStatusPolicy.allowedFrom(IncidentStatus.ARCHIVED)).isEmpty();
    }

    @Test
    void responseInProgressCannotBeCancelledDirectly() {
        assertThat(IncidentStatusPolicy.canTransition(IncidentStatus.RESPONSE_IN_PROGRESS, IncidentStatus.ARCHIVED)).isFalse();
    }

    @Test
    void noStatusCanTransitionToItself() {
        for (IncidentStatus status : IncidentStatus.values()) {
            assertThat(IncidentStatusPolicy.canTransition(status, status)).isFalse();
        }
    }
}
