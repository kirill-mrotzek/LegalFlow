package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalStatusTransitionValidatorTest {

    private final ApprovalStatusTransitionValidator validator =
            new ApprovalStatusTransitionValidator();

    @Test
    void pendingToAccepted_shouldBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.PENDING,
                        ApprovalStatus.ACCEPTED
                )
        ).isTrue();
    }

    @Test
    void pendingToApproved_shouldNotBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.PENDING,
                        ApprovalStatus.APPROVED
                )
        ).isFalse();
    }

    @Test
    void pendingToRejected_shouldNotBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.PENDING,
                        ApprovalStatus.REJECTED
                )
        ).isFalse();
    }

    @Test
    void acceptedToApproved_shouldBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.ACCEPTED,
                        ApprovalStatus.APPROVED
                )
        ).isTrue();
    }

    @Test
    void acceptedToRejected_shouldBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.ACCEPTED,
                        ApprovalStatus.REJECTED
                )
        ).isTrue();
    }

    @Test
    void approvedToRejected_shouldNotBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.APPROVED,
                        ApprovalStatus.REJECTED
                )
        ).isFalse();
    }

    @Test
    void rejectedToApproved_shouldNotBeAllowed() {
        assertThat(
                validator.isAllowed(
                        ApprovalStatus.REJECTED,
                        ApprovalStatus.APPROVED
                )
        ).isFalse();
    }
}

