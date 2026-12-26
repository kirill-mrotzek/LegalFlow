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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApprovalWorkflowService {

    private static final List<ApprovalRole> APPROVAL_ORDER = List.of(
            ApprovalRole.LEGAL,
            ApprovalRole.FINANCE,
            ApprovalRole.COMPLIANCE,
            ApprovalRole.MANAGEMENT
    );

    private final ContractRepository contractRepository;
    private final ContractApprovalRepository contractApprovalRepository;
    private final ApprovalAssignmentRepository approvalAssignmentRepository;
    private final ApprovalRecipientRepository approvalRecipientRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final RiskAssessmentService riskAssessmentService;
    private final DecisionSupportService decisionSupportService;

    @Transactional
    public List<ContractApproval> startWorkflow(Long contractId) {

        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Contract not found: " + contractId
                ));

        if (contract.getReviewStatus() != ReviewStatus.IN_REVIEW) {
            throw new IllegalStateException(
                    "Contract must be IN_REVIEW to start approval workflow"
            );
        }

        if (!contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(contractId)
                .isEmpty()) {
            throw new IllegalStateException(
                    "Approval workflow already exists for contract: " + contractId
            );
        }

        RiskAssessment assessment = riskAssessmentService.assess(contract);

        DecisionSupport decisionSupport =
                decisionSupportService.generate(assessment);

        List<ApprovalRole> orderedRoles =
                decisionSupport.getRequiredApprovals().stream()
                        .distinct()
                        .sorted(Comparator.comparingInt(APPROVAL_ORDER::indexOf))
                        .toList();

        if (orderedRoles.isEmpty()) {
            throw new IllegalStateException(
                    "No approval roles were defined for the workflow"
            );
        }

        Map<ApprovalRole, List<ApprovalAssignment>> assignmentsByRole =
                orderedRoles.stream()
                        .collect(Collectors.toMap(
                                Function.identity(),
                                approvalAssignmentRepository
                                        ::findByApprovalRoleAndActiveTrue
                        ));

        for (ApprovalRole role : orderedRoles) {
            if (assignmentsByRole.get(role).isEmpty()) {
                throw new IllegalStateException(
                        "No active approvers assigned to role: " + role
                );
            }
        }

        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < orderedRoles.size(); i++) {

            ApprovalRole role = orderedRoles.get(i);

            ContractApproval approval = new ContractApproval();
            approval.setContract(contract);
            approval.setApprovalRole(role);
            approval.setSequenceOrder(i + 1);

            boolean firstStage = (i == 0);

            if (firstStage) {
                approval.setStatus(ApprovalStatus.PENDING);
            } else {
                approval.setStatus(ApprovalStatus.WAITING);
            }

            if (firstStage) {
                approval.setRequestSentAt(now);
            }

            approval = contractApprovalRepository.save(approval);

            for (ApprovalAssignment assignment
                    : assignmentsByRole.get(role)) {

                ApprovalRecipient recipient = new ApprovalRecipient();
                recipient.setApproval(approval);
                recipient.setPrincipalId(assignment.getPrincipalId());
                recipient.setIdentityProvider(
                        assignment.getIdentityProvider()
                );
                recipient.setUsername(assignment.getUsername());
                recipient.setEmail(assignment.getEmail());

                approvalRecipientRepository.save(recipient);
            }

            saveHistory(
                    approval,
                    ApprovalHistoryAction.APPROVAL_CREATED,
                    now
            );

            if (firstStage) {
                saveHistory(
                        approval,
                        ApprovalHistoryAction.APPROVAL_ACTIVATED,
                        now
                );
            }
        }

        return contractApprovalRepository
                .findByContractIdOrderBySequenceOrderAsc(contractId);
    }

    private void saveHistory(
            ContractApproval approval,
            ApprovalHistoryAction action,
            LocalDateTime timestamp) {

        ApprovalHistory history = new ApprovalHistory();
        history.setApproval(approval);
        history.setAction(action);
        history.setPerformedBy("SYSTEM");
        history.setIdentityProvider(IdentityProvider.SYSTEM);
        history.setTimestamp(timestamp);

        approvalHistoryRepository.save(history);
    }
}
