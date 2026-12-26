package de.kirillmrotzek.legalflow.security;

import de.kirillmrotzek.legalflow.service.ContractApprovalService;
import de.kirillmrotzek.legalflow.service.ReviewWorkflowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ReviewWorkflowMethodSecurityTest {

    @Autowired
    private ReviewWorkflowService reviewWorkflowService;

    @Autowired
    private ContractApprovalService contractApprovalService;

    @Test
    @WithMockUser(authorities = "REVIEW_APPROVE")
    void userWithoutReviewStartAuthority_shouldNotStartReview() {

        assertThatThrownBy(() ->
                reviewWorkflowService.startReview(999L)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(authorities = "REVIEW_START")
    void userWithoutApprovalAcceptAuthority_shouldNotAcceptApproval() {

        assertThatThrownBy(() ->
                contractApprovalService.accept(999L)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithAnonymousUser
    void anonymousUser_shouldNotApproveApproval() {

        assertThatThrownBy(() ->
                contractApprovalService.approve(999L, "Approved")
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithAnonymousUser
    void anonymousUser_shouldNotRejectApproval() {

        assertThatThrownBy(() ->
                contractApprovalService.reject(999L, "Rejected")
        ).isInstanceOf(AccessDeniedException.class);
    }
}

