package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.decision.DecisionSupport;
import de.kirillmrotzek.legalflow.enums.ApprovalHistoryAction;
import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.model.ApprovalAssignment;
import de.kirillmrotzek.legalflow.model.ApprovalHistory;
import de.kirillmrotzek.legalflow.model.ApprovalRecipient;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import de.kirillmrotzek.legalflow.repository.ApprovalAssignmentRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalHistoryRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalRecipientRepository;
import de.kirillmrotzek.legalflow.repository.ContractApprovalRepository;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import de.kirillmrotzek.legalflow.risk.RiskAssessment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalWorkflowServiceTest {

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private ContractApprovalRepository contractApprovalRepository;

    @Mock
    private ApprovalAssignmentRepository approvalAssignmentRepository;

    @Mock
    private ApprovalRecipientRepository approvalRecipientRepository;

    @Mock
    private ApprovalHistoryRepository approvalHistoryRepository;

    @Mock
    private RiskAssessmentService riskAssessmentService;

    @Mock
    private DecisionSupportService decisionSupportService;

    @InjectMocks
    private ApprovalWorkflowService approvalWorkflowService;

    private Contract contract;

    @BeforeEach
    void setUp() {
        contract = mock(Contract.class);
    }

    @Test
    void startWorkflow_shouldCreateStagesInCorrectOrder() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(contract.getReviewStatus())
                .thenReturn(ReviewStatus.IN_REVIEW);

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(), List.of());

        when(riskAssessmentService.assess(contract))
                .thenReturn(mock(RiskAssessment.class));

        when(decisionSupportService.generate(any(RiskAssessment.class)))
                .thenReturn(decisionSupport(
                        ApprovalRole.MANAGEMENT,
                        ApprovalRole.FINANCE,
                        ApprovalRole.LEGAL
                ));

        stubAssignment(ApprovalRole.LEGAL);
        stubAssignment(ApprovalRole.FINANCE);
        stubAssignment(ApprovalRole.MANAGEMENT);

        List<ContractApproval> savedApprovals = new ArrayList<>();

        when(contractApprovalRepository.save(any(ContractApproval.class)))
                .thenAnswer(invocation -> {
                    ContractApproval approval = invocation.getArgument(0);
                    savedApprovals.add(approval);
                    return approval;
                });

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(), savedApprovals);

        List<ContractApproval> result =
                approvalWorkflowService.startWorkflow(1L);

        assertThat(result).hasSize(3);

        assertThat(savedApprovals)
                .extracting(ContractApproval::getApprovalRole)
                .containsExactly(
                        ApprovalRole.LEGAL,
                        ApprovalRole.FINANCE,
                        ApprovalRole.MANAGEMENT
                );

        assertThat(savedApprovals)
                .extracting(ContractApproval::getSequenceOrder)
                .containsExactly(1, 2, 3);
    }

    @Test
    void startWorkflow_shouldSetCorrectInitialStatuses() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(contract.getReviewStatus())
                .thenReturn(ReviewStatus.IN_REVIEW);

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(), List.of());

        when(riskAssessmentService.assess(contract))
                .thenReturn(mock(RiskAssessment.class));

        when(decisionSupportService.generate(any(RiskAssessment.class)))
                .thenReturn(decisionSupport(
                        ApprovalRole.LEGAL,
                        ApprovalRole.FINANCE
                ));

        stubAssignment(ApprovalRole.LEGAL);
        stubAssignment(ApprovalRole.FINANCE);

        List<ContractApproval> savedApprovals = new ArrayList<>();

        when(contractApprovalRepository.save(any(ContractApproval.class)))
                .thenAnswer(invocation -> {
                    ContractApproval approval = invocation.getArgument(0);
                    savedApprovals.add(approval);
                    return approval;
                });

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(), savedApprovals);

        approvalWorkflowService.startWorkflow(1L);

        assertThat(savedApprovals)
                .extracting(ContractApproval::getStatus)
                .containsExactly(
                        ApprovalStatus.PENDING,
                        ApprovalStatus.WAITING
                );

        assertThat(savedApprovals.get(0).getRequestSentAt())
                .isNotNull();

        assertThat(savedApprovals.get(1).getRequestSentAt())
                .isNull();
    }

    @Test
    void startWorkflow_shouldCreateRecipientsAndHistory() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(contract.getReviewStatus())
                .thenReturn(ReviewStatus.IN_REVIEW);

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(), List.of());

        when(riskAssessmentService.assess(contract))
                .thenReturn(mock(RiskAssessment.class));

        when(decisionSupportService.generate(any(RiskAssessment.class)))
                .thenReturn(decisionSupport(ApprovalRole.LEGAL));

        ApprovalAssignment assignment = createAssignment(
                ApprovalRole.LEGAL,
                "legal-user"
        );

        when(approvalAssignmentRepository
                .findByApprovalRoleAndActiveTrue(ApprovalRole.LEGAL))
                .thenReturn(List.of(assignment));

        List<ContractApproval> savedApprovals = new ArrayList<>();

        when(contractApprovalRepository.save(any(ContractApproval.class)))
                .thenAnswer(invocation -> {
                    ContractApproval approval = invocation.getArgument(0);
                    savedApprovals.add(approval);
                    return approval;
                });

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(), savedApprovals);

        approvalWorkflowService.startWorkflow(1L);

        ArgumentCaptor<ApprovalRecipient> recipientCaptor =
                ArgumentCaptor.forClass(ApprovalRecipient.class);

        verify(approvalRecipientRepository)
                .save(recipientCaptor.capture());

        ApprovalRecipient recipient = recipientCaptor.getValue();

        assertThat(recipient.getPrincipalId()).isEqualTo("legal-user");
        assertThat(recipient.getIdentityProvider())
                .isEqualTo(IdentityProvider.LOCAL);
        assertThat(recipient.getApproval()).isSameAs(savedApprovals.get(0));

        ArgumentCaptor<ApprovalHistory> historyCaptor =
                ArgumentCaptor.forClass(ApprovalHistory.class);

        verify(approvalHistoryRepository, times(2))
                .save(historyCaptor.capture());

        assertThat(historyCaptor.getAllValues())
                .extracting(ApprovalHistory::getAction)
                .containsExactly(
                        ApprovalHistoryAction.APPROVAL_CREATED,
                        ApprovalHistoryAction.APPROVAL_ACTIVATED
                );

        assertThat(historyCaptor.getAllValues())
                .allSatisfy(history -> {
                    assertThat(history.getPerformedBy()).isEqualTo("SYSTEM");
                    assertThat(history.getIdentityProvider())
                            .isEqualTo(IdentityProvider.SYSTEM);
                });
    }

    @Test
    void startWorkflow_shouldRejectDuplicateWorkflow() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(contract.getReviewStatus())
                .thenReturn(ReviewStatus.IN_REVIEW);

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of(mock(ContractApproval.class)));

        assertThatThrownBy(() ->
                approvalWorkflowService.startWorkflow(1L)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already exists");

        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(decisionSupportService);
    }

    @Test
    void startWorkflow_shouldRejectRoleWithoutActiveApprovers() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(contract.getReviewStatus())
                .thenReturn(ReviewStatus.IN_REVIEW);

        when(contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(1L))
                .thenReturn(List.of());

        when(riskAssessmentService.assess(contract))
                .thenReturn(mock(RiskAssessment.class));

        when(decisionSupportService.generate(any(RiskAssessment.class)))
                .thenReturn(decisionSupport(ApprovalRole.LEGAL));

        when(approvalAssignmentRepository
                .findByApprovalRoleAndActiveTrue(ApprovalRole.LEGAL))
                .thenReturn(List.of());

        assertThatThrownBy(() ->
                approvalWorkflowService.startWorkflow(1L)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No active approvers");

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));
    }

    @Test
    void startWorkflow_shouldRejectContractNotFound() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                approvalWorkflowService.startWorkflow(1L)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Contract not found");

        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(decisionSupportService);
    }

    @Test
    void startWorkflow_shouldRejectContractNotInReview() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(contract.getReviewStatus())
                .thenReturn(ReviewStatus.PENDING);

        assertThatThrownBy(() ->
                approvalWorkflowService.startWorkflow(1L)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be IN_REVIEW");

        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(decisionSupportService);

        verify(contractApprovalRepository, never())
                .save(any(ContractApproval.class));

        verifyNoInteractions(approvalRecipientRepository);
        verifyNoInteractions(approvalHistoryRepository);
    }

    private DecisionSupport decisionSupport(ApprovalRole... roles) {
        return new DecisionSupport(
                "Test recommendation",
                "Test rationale",
                List.of(roles),
                null,
                "Proceed with approval"
        );
    }

    private void stubAssignment(ApprovalRole role) {
        when(approvalAssignmentRepository
                .findByApprovalRoleAndActiveTrue(role))
                .thenReturn(List.of(createAssignment(role, role.name().toLowerCase())));
    }

    private ApprovalAssignment createAssignment(
            ApprovalRole role,
            String principalId
    ) {
        ApprovalAssignment assignment = new ApprovalAssignment();
        assignment.setPrincipalId(principalId);
        assignment.setIdentityProvider(IdentityProvider.LOCAL);
        assignment.setUsername(principalId);
        assignment.setEmail(principalId + "@example.com");
        assignment.setApprovalRole(role);
        assignment.setActive(true);
        return assignment;
    }
}
