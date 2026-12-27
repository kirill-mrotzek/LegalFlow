package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.exception.ApprovalStateConflictException;
import de.kirillmrotzek.legalflow.lifecycle.ReviewStatusTransitionValidator;
import de.kirillmrotzek.legalflow.model.ApprovalHistory;
import de.kirillmrotzek.legalflow.model.ApprovalRecipient;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import de.kirillmrotzek.legalflow.repository.ApprovalAssignmentRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalHistoryRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalRecipientRepository;
import de.kirillmrotzek.legalflow.repository.ContractApprovalRepository;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import de.kirillmrotzek.legalflow.security.CurrentUserProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContractApprovalServiceTest {

    private static final Long APPROVAL_ID = 10L;
    private static final Long CONTRACT_ID = 1L;
    private static final String USERNAME = "kirill";

    private static final CurrentUserProvider.CurrentUser CURRENT_USER =
            new CurrentUserProvider.CurrentUser(
                    USERNAME,
                    IdentityProvider.LOCAL,
                    USERNAME,
                    null
            );

    @Mock
    private ContractApprovalRepository contractApprovalRepository;

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private ApprovalStatusTransitionValidator transitionValidator;

    @Mock
    private ReviewStatusTransitionValidator reviewStatusTransitionValidator;

    @Mock
    private ApprovalAssignmentRepository approvalAssignmentRepository;

    @Mock
    private ApprovalRecipientRepository approvalRecipientRepository;

    @Mock
    private ApprovalHistoryRepository approvalHistoryRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private ContractApprovalService contractApprovalService;

    private Contract contract;

    @BeforeEach
    void setUp() {
        contract = new Contract();
        contract.setId(CONTRACT_ID);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void accept_shouldAcceptPendingApproval() {

        ContractApproval approval = createApproval(
                ApprovalStatus.PENDING
        );

        authenticate("APPROVAL_ACCEPT");
        mockCurrentUser();
        mockRecipient(approval);
        mockActiveAssignment();
        mockApprovalLocks(approval);

        when(transitionValidator.isAllowed(
                ApprovalStatus.PENDING,
                ApprovalStatus.ACCEPTED
        )).thenReturn(true);

        ContractApproval result =
                contractApprovalService.accept(APPROVAL_ID);

        assertThat(result.getStatus())
                .isEqualTo(ApprovalStatus.ACCEPTED);

        assertThat(result.getAcceptedBy())
                .isEqualTo(USERNAME);

        assertThat(result.getAcceptedAt())
                .isNotNull();

        verify(approvalHistoryRepository)
                .save(any(ApprovalHistory.class));

        verifyLockOrder();
    }

    @Test
    void approve_shouldApproveAcceptedApproval() {

        ContractApproval approval = createApproval(
                ApprovalStatus.ACCEPTED
        );
        approval.setAcceptedBy(USERNAME);

        authenticate("REVIEW_APPROVE");
        mockCurrentUser();
        mockRecipient(approval);
        mockActiveAssignment();
        mockApprovalLocks(approval);

        when(transitionValidator.isAllowed(
                ApprovalStatus.ACCEPTED,
                ApprovalStatus.APPROVED
        )).thenReturn(true);

        when(reviewStatusTransitionValidator.isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.APPROVED
        )).thenReturn(true);

        ContractApproval result =
                contractApprovalService.approve(
                        APPROVAL_ID,
                        "Approved in unit test"
                );

        assertThat(result.getStatus())
                .isEqualTo(ApprovalStatus.APPROVED);

        assertThat(result.getDecidedBy())
                .isEqualTo(USERNAME);

        assertThat(result.getDecidedAt())
                .isNotNull();

        assertThat(result.getDecisionComment())
                .isEqualTo("Approved in unit test");

        assertThat(approval.getContract().getReviewStatus())
                .isEqualTo(ReviewStatus.APPROVED);

        verify(contractRepository).save(contract);
        verify(approvalHistoryRepository)
                .save(any(ApprovalHistory.class));

        verifyLockOrder();
    }

    @Test
    void reject_shouldRejectAcceptedApproval() {

        ContractApproval approval = createApproval(
                ApprovalStatus.ACCEPTED
        );
        approval.setAcceptedBy(USERNAME);

        authenticate("REVIEW_REJECT", "REVIEW_APPROVE");
        mockCurrentUser();
        mockRecipient(approval);
        mockActiveAssignment();
        mockApprovalLocks(approval);

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(CONTRACT_ID))
                .thenReturn(List.of(approval));

        when(transitionValidator.isAllowed(
                ApprovalStatus.ACCEPTED,
                ApprovalStatus.REJECTED
        )).thenReturn(true);

        when(reviewStatusTransitionValidator.isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.REJECTED
        )).thenReturn(true);

        ContractApproval result =
                contractApprovalService.reject(
                        APPROVAL_ID,
                        "Rejected in unit test"
                );

        assertThat(result.getStatus())
                .isEqualTo(ApprovalStatus.REJECTED);

        assertThat(result.getDecidedBy())
                .isEqualTo(USERNAME);

        assertThat(result.getDecidedAt())
                .isNotNull();

        assertThat(result.getDecisionComment())
                .isEqualTo("Rejected in unit test");

        assertThat(approval.getContract().getReviewStatus())
                .isEqualTo(ReviewStatus.REJECTED);

        verify(contractRepository).save(contract);
        verify(approvalHistoryRepository)
                .save(any(ApprovalHistory.class));

        verifyLockOrder();
    }

    @Test
    void approve_shouldThrowWhenUserDidNotAcceptApproval() {

        ContractApproval approval = createApproval(
                ApprovalStatus.PENDING
        );

        approval.setAcceptedBy(null);

        authenticate("REVIEW_APPROVE");
        mockCurrentUser();
        mockApprovalLocks(approval);

        assertThatThrownBy(() ->
                contractApprovalService.approve(
                        APPROVAL_ID,
                        "Approved"
                )
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining(
                        "Only the user who accepted this approval can decide it"
                );

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));
    }

    @Test
    void accept_shouldThrowWhenApprovalIsNotPending() {

        ContractApproval approval = createApproval(
                ApprovalStatus.ACCEPTED
        );

        mockApprovalLocks(approval);

        assertThatThrownBy(() ->
                contractApprovalService.accept(APPROVAL_ID)
        )
                .isInstanceOf(ApprovalStateConflictException.class)
                .hasMessageContaining(
                        "Only PENDING approvals can be accepted"
                );

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));
    }

    @Test
    void reject_shouldRequireComment() {

        ContractApproval approval = createApproval(
                ApprovalStatus.ACCEPTED
        );
        approval.setAcceptedBy(USERNAME);

        authenticate("REVIEW_REJECT", "REVIEW_APPROVE");
        mockCurrentUser();
        mockRecipient(approval);
        mockActiveAssignment();
        mockApprovalLocks(approval);

        assertThatThrownBy(() ->
                contractApprovalService.reject(
                        APPROVAL_ID,
                        "   "
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "A rejection comment is required"
                );

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));
    }

    @Test
    void approve_shouldThrowWhenApprovalDoesNotExist() {

        when(contractApprovalRepository.findContractIdByApprovalId(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                contractApprovalService.approve(999L, "Approved")
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Approval not found: 999");

        verify(contractRepository, never())
                .findByIdWithLock(any());

        verify(contractApprovalRepository, never())
                .findByIdWithLock(any());

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));
    }

    @Test
    void accept_shouldThrowWhenUserHasNoActiveAssignment() {

        ContractApproval approval = createApproval(
                ApprovalStatus.PENDING
        );

        authenticate("APPROVAL_ACCEPT");
        mockCurrentUser();
        mockApprovalLocks(approval);

        when(approvalAssignmentRepository
                .existsByPrincipalIdAndIdentityProviderAndApprovalRoleAndActiveTrue(
                        USERNAME,
                        IdentityProvider.LOCAL,
                        ApprovalRole.LEGAL
                )).thenReturn(false);

        assertThatThrownBy(() ->
                contractApprovalService.accept(APPROVAL_ID)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining(
                        "User is not actively assigned to role"
                );

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));
    }

    @Test
    void approve_shouldThrowConflictWhenApprovalWasAlreadyApproved() {

        ContractApproval approval = createApproval(
                ApprovalStatus.APPROVED
        );
        approval.setAcceptedBy(USERNAME);

        authenticate("REVIEW_APPROVE");
        mockCurrentUser();
        mockRecipient(approval);
        mockActiveAssignment();
        mockApprovalLocks(approval);

        assertThatThrownBy(() ->
                contractApprovalService.approve(
                        APPROVAL_ID,
                        "Approved again"
                )
        )
                .isInstanceOf(ApprovalStateConflictException.class)
                .hasMessageContaining(
                        "Only ACCEPTED approvals can be approved"
                );

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));

        verify(approvalHistoryRepository, never())
                .save(any(ApprovalHistory.class));
    }

    @Test
    void reject_shouldThrowConflictWhenApprovalWasAlreadyRejected() {

        ContractApproval approval = createApproval(
                ApprovalStatus.REJECTED
        );
        approval.setAcceptedBy(USERNAME);

        authenticate("REVIEW_REJECT", "REVIEW_APPROVE");
        mockCurrentUser();
        mockRecipient(approval);
        mockActiveAssignment();
        mockApprovalLocks(approval);

        assertThatThrownBy(() ->
                contractApprovalService.reject(
                        APPROVAL_ID,
                        "Rejected again"
                )
        )
                .isInstanceOf(ApprovalStateConflictException.class)
                .hasMessageContaining(
                        "Only ACCEPTED approvals can be rejected"
                );

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));

        verify(approvalHistoryRepository, never())
                .save(any(ApprovalHistory.class));
    }

    private ContractApproval createApproval(ApprovalStatus status) {

        ContractApproval approval = new ContractApproval();
        approval.setId(APPROVAL_ID);
        approval.setContract(contract);
        approval.setApprovalRole(ApprovalRole.LEGAL);
        approval.setStatus(status);
        approval.setSequenceOrder(1);

        return approval;
    }

    private void mockApprovalLocks(ContractApproval approval) {

        when(contractApprovalRepository.findContractIdByApprovalId(APPROVAL_ID))
                .thenReturn(Optional.of(CONTRACT_ID));

        when(contractRepository.findByIdWithLock(CONTRACT_ID))
                .thenReturn(Optional.of(contract));

        when(contractApprovalRepository.findByIdWithLock(APPROVAL_ID))
                .thenReturn(Optional.of(approval));
    }

    private void verifyLockOrder() {

        InOrder inOrder = inOrder(
                contractRepository,
                contractApprovalRepository
        );

        inOrder.verify(contractApprovalRepository)
                .findContractIdByApprovalId(APPROVAL_ID);

        inOrder.verify(contractRepository)
                .findByIdWithLock(CONTRACT_ID);

        inOrder.verify(contractApprovalRepository)
                .findByIdWithLock(APPROVAL_ID);
    }

    private void mockCurrentUser() {
        when(currentUserProvider.getCurrentUser())
                .thenReturn(CURRENT_USER);
    }

    private void mockActiveAssignment() {
        when(approvalAssignmentRepository
                .existsByPrincipalIdAndIdentityProviderAndApprovalRoleAndActiveTrue(
                        USERNAME,
                        IdentityProvider.LOCAL,
                        ApprovalRole.LEGAL
                )).thenReturn(true);
    }

    private void mockRecipient(ContractApproval approval) {

        ApprovalRecipient recipient = new ApprovalRecipient();
        recipient.setApproval(approval);
        recipient.setPrincipalId(USERNAME);
        recipient.setIdentityProvider(IdentityProvider.LOCAL);
        recipient.setUsername(USERNAME);

        when(approvalRecipientRepository.findByApprovalId(APPROVAL_ID))
                .thenReturn(List.of(recipient));
    }

    private void authenticate(String... authorities) {

        var grantedAuthorities = Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        USERNAME,
                        "password",
                        grantedAuthorities
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }
}
