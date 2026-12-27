package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.enums.ApprovalHistoryAction;
import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import de.kirillmrotzek.legalflow.enums.AuditAction;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.enums.SecurityAuthority;
import de.kirillmrotzek.legalflow.lifecycle.ReviewStatusTransitionValidator;
import de.kirillmrotzek.legalflow.model.ApprovalHistory;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import de.kirillmrotzek.legalflow.repository.ApprovalAssignmentRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalHistoryRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalRecipientRepository;
import de.kirillmrotzek.legalflow.repository.ContractApprovalRepository;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import de.kirillmrotzek.legalflow.security.CurrentUserProvider;
import de.kirillmrotzek.legalflow.exception.ApprovalStateConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContractApprovalService {

    private final ContractApprovalRepository contractApprovalRepository;
    private final ContractRepository contractRepository;
    private final ApprovalStatusTransitionValidator transitionValidator;
    private final ReviewStatusTransitionValidator reviewStatusTransitionValidator;
    private final ApprovalAssignmentRepository approvalAssignmentRepository;
    private final ApprovalRecipientRepository approvalRecipientRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditService auditService;

    @PreAuthorize("hasAuthority('APPROVAL_ACCEPT')")
    @Transactional
    public ContractApproval accept(Long approvalId) {

        ContractApproval approval = findByIdWithLock(approvalId);

        if (approval.getStatus() != ApprovalStatus.PENDING) {
            throw new ApprovalStateConflictException(
                    "Only PENDING approvals can be accepted"
            );
        }

        CurrentUserProvider.CurrentUser currentUser =
                currentUserProvider.getCurrentUser();

        validateActiveAssignment(approval, currentUser);
        validateRecipient(approval, currentUser);

        if (!transitionValidator.isAllowed(
                approval.getStatus(),
                ApprovalStatus.ACCEPTED
        )) {
            throw new IllegalStateException(
                    "Invalid approval status transition"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        approval.setStatus(ApprovalStatus.ACCEPTED);
        approval.setAcceptedBy(currentUser.principalId());
        approval.setAcceptedAt(now);

        contractApprovalRepository.save(approval);

        recordHistory(
                approval,
                ApprovalHistoryAction.APPROVAL_ACCEPTED,
                currentUser.username(),
                currentUser.identityProvider(),
                null,
                now
        );

        return approval;
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ContractApproval approve(
            Long approvalId,
            String comment
    ) {

        ContractApproval approval = findByIdWithLock(approvalId);

        CurrentUserProvider.CurrentUser currentUser =
                currentUserProvider.getCurrentUser();

        validateDecisionAccess(approval, currentUser);

        if (approval.getStatus() != ApprovalStatus.ACCEPTED) {
            throw new ApprovalStateConflictException(
                    "Only ACCEPTED approvals can be approved"
            );
        }

        validateDecisionAuthority(approval.getApprovalRole(), false);

        if (!transitionValidator.isAllowed(
                approval.getStatus(),
                ApprovalStatus.APPROVED
        )) {
            throw new IllegalStateException(
                    "Invalid approval status transition"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        approval.setStatus(ApprovalStatus.APPROVED);
        approval.setDecidedBy(currentUser.principalId());
        approval.setDecidedAt(now);
        approval.setDecisionComment(normalizeComment(comment));

        contractApprovalRepository.save(approval);

        recordHistory(
                approval,
                ApprovalHistoryAction.APPROVAL_APPROVED,
                currentUser.username(),
                currentUser.identityProvider(),
                approval.getDecisionComment(),
                now
        );

        activateNextStageOrComplete(approval, currentUser, now);

        return approval;
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ContractApproval reject(
            Long approvalId,
            String comment
    ) {

        ContractApproval approval = findByIdWithLock(approvalId);

        CurrentUserProvider.CurrentUser currentUser =
                currentUserProvider.getCurrentUser();

        validateDecisionAccess(approval, currentUser);

        if (approval.getStatus() != ApprovalStatus.ACCEPTED) {
            throw new ApprovalStateConflictException(
                    "Only ACCEPTED approvals can be rejected"
            );
        }

        validateDecisionAuthority(approval.getApprovalRole(), true);

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException(
                    "A rejection comment is required"
            );
        }

        String normalizedComment = normalizeComment(comment);

        if (!transitionValidator.isAllowed(
                approval.getStatus(),
                ApprovalStatus.REJECTED
        )) {
            throw new IllegalStateException(
                    "Invalid approval status transition"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        approval.setStatus(ApprovalStatus.REJECTED);
        approval.setDecidedBy(currentUser.principalId());
        approval.setDecidedAt(now);
        approval.setDecisionComment(normalizedComment);

        contractApprovalRepository.save(approval);

        recordHistory(
                approval,
                ApprovalHistoryAction.APPROVAL_REJECTED,
                currentUser.username(),
                currentUser.identityProvider(),
                normalizedComment,
                now
        );

        cancelRemainingStages(
                approval,
                currentUser,
                now
        );

        Contract contract = approval.getContract();

        changeContractReviewStatus(
                contract,
                ReviewStatus.REJECTED
        );

        auditService.log(
                AuditAction.REVIEW_REJECTED,
                "Contract",
                contract.getId()
        );

        return approval;
    }

    private void activateNextStageOrComplete(
            ContractApproval currentApproval,
            CurrentUserProvider.CurrentUser currentUser,
            LocalDateTime now
    ) {

        Long contractId = currentApproval.getContract().getId();

        var nextApproval =
                contractApprovalRepository
                        .findFirstByContractIdAndSequenceOrderGreaterThanOrderBySequenceOrderAsc(
                                contractId,
                                currentApproval.getSequenceOrder()
                        );

        if (nextApproval.isPresent()) {

            ContractApproval next = nextApproval.get();

            if (next.getStatus() != ApprovalStatus.WAITING) {
                throw new IllegalStateException(
                        "Next approval stage must be WAITING"
                );
            }

            if (!transitionValidator.isAllowed(
                    next.getStatus(),
                    ApprovalStatus.PENDING
            )) {
                throw new IllegalStateException(
                        "Cannot activate next approval stage"
                );
            }

            next.setStatus(ApprovalStatus.PENDING);

            contractApprovalRepository.save(next);

            recordHistory(
                    next,
                    ApprovalHistoryAction.APPROVAL_ACTIVATED,
                    "SYSTEM",
                    IdentityProvider.SYSTEM,
                    null,
                    now
            );

            return;
        }

        Contract contract = currentApproval.getContract();

        changeContractReviewStatus(
                contract,
                ReviewStatus.APPROVED
        );

        auditService.log(
                AuditAction.REVIEW_APPROVED,
                "Contract",
                contract.getId()
        );
    }

    private void cancelRemainingStages(
            ContractApproval rejectedApproval,
            CurrentUserProvider.CurrentUser currentUser,
            LocalDateTime now
    ) {

        Long contractId = rejectedApproval.getContract().getId();

        List<ContractApproval> approvals =
                contractApprovalRepository
                        .findByContractIdOrderBySequenceOrderAsc(contractId);

        for (ContractApproval remaining : approvals) {

            if (remaining.getSequenceOrder()
                    <= rejectedApproval.getSequenceOrder()) {
                continue;
            }

            ApprovalStatus status = remaining.getStatus();

            if (status == ApprovalStatus.WAITING
                    || status == ApprovalStatus.PENDING
                    || status == ApprovalStatus.ACCEPTED) {

                if (!transitionValidator.isAllowed(
                        status,
                        ApprovalStatus.CANCELLED
                )) {
                    throw new IllegalStateException(
                            "Cannot cancel approval stage: "
                                    + remaining.getId()
                    );
                }

                remaining.setStatus(ApprovalStatus.CANCELLED);

                contractApprovalRepository.save(remaining);

                recordHistory(
                        remaining,
                        ApprovalHistoryAction.APPROVAL_CANCELLED,
                        currentUser.username(),
                        currentUser.identityProvider(),
                        "Cancelled because a previous approval stage was rejected",
                        now
                );
            }
        }
    }

    private void validateDecisionAccess(
            ContractApproval approval,
            CurrentUserProvider.CurrentUser currentUser
    ) {

        if (!currentUser.principalId().equals(approval.getAcceptedBy())) {
            throw new AccessDeniedException(
                    "Only the user who accepted this approval can decide it"
            );
        }

        validateActiveAssignment(approval, currentUser);
        validateRecipient(approval, currentUser);
    }

    private void validateActiveAssignment(
            ContractApproval approval,
            CurrentUserProvider.CurrentUser currentUser
    ) {

        boolean activeAssignment =
                approvalAssignmentRepository
                        .existsByPrincipalIdAndIdentityProviderAndApprovalRoleAndActiveTrue(
                                currentUser.principalId(),
                                currentUser.identityProvider(),
                                approval.getApprovalRole()
                        );

        if (!activeAssignment) {
            throw new AccessDeniedException(
                    "User is not actively assigned to role: "
                            + approval.getApprovalRole()
            );
        }
    }

    private void validateRecipient(
            ContractApproval approval,
            CurrentUserProvider.CurrentUser currentUser
    ) {

        boolean isRecipient =
                approvalRecipientRepository
                        .findByApprovalId(approval.getId())
                        .stream()
                        .anyMatch(recipient ->
                                recipient.getPrincipalId().equals(
                                        currentUser.principalId()
                                )
                                        && recipient.getIdentityProvider()
                                        == currentUser.identityProvider()
                        );

        if (!isRecipient) {
            throw new AccessDeniedException(
                    "User is not a recipient of this approval"
            );
        }
    }

    private void validateDecisionAuthority(
            ApprovalRole approvalRole,
            boolean rejection
    ) {

        SecurityAuthority requiredAuthority = switch (approvalRole) {
            case LEGAL -> {
                if (rejection) {
                    yield SecurityAuthority.REVIEW_REJECT;
                }
                yield SecurityAuthority.REVIEW_APPROVE;
            }

            case FINANCE -> SecurityAuthority.FINANCIAL_APPROVE;
            case COMPLIANCE -> SecurityAuthority.COMPLIANCE_REVIEW;
            case MANAGEMENT -> SecurityAuthority.MANAGEMENT_APPROVE;
        };

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        boolean hasRequiredAuthority =
                authentication != null
                        && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                requiredAuthority.name().equals(
                                        authority.getAuthority()
                                )
                        );

        if (!hasRequiredAuthority) {
            throw new AccessDeniedException(
                    "Missing authority for approval role: "
                            + approvalRole
                            + ", required: "
                            + requiredAuthority
            );
        }
    }

    private void changeContractReviewStatus(
            Contract contract,
            ReviewStatus targetStatus
    ) {

        ReviewStatus currentStatus = contract.getReviewStatus();

        if (!reviewStatusTransitionValidator.isAllowed(
                currentStatus,
                targetStatus
        )) {
            throw new IllegalStateException(
                    "Invalid contract review status transition: "
                            + currentStatus
                            + " -> "
                            + targetStatus
            );
        }

        contract.setReviewStatus(targetStatus);
        contractRepository.save(contract);
    }

    private void recordHistory(
            ContractApproval approval,
            ApprovalHistoryAction action,
            String performedBy,
            IdentityProvider identityProvider,
            String comment,
            LocalDateTime timestamp
    ) {

        ApprovalHistory history = new ApprovalHistory();

        history.setApproval(approval);
        history.setAction(action);
        history.setPerformedBy(performedBy);
        history.setIdentityProvider(identityProvider);
        history.setComment(comment);
        history.setTimestamp(timestamp);

        approvalHistoryRepository.save(history);
    }

    private String normalizeComment(String comment) {

        if (comment == null || comment.isBlank()) {
            return null;
        }

        String normalized = comment.trim();

        if (normalized.length() > 2000) {
            throw new IllegalArgumentException(
                    "Comment cannot exceed 2000 characters"
            );
        }

        return normalized;
    }

    private ContractApproval findByIdWithLock(Long approvalId) {

        Long contractId = contractApprovalRepository
                .findContractIdByApprovalId(approvalId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Approval not found: " + approvalId
                        ));

        contractRepository.findByIdWithLock(contractId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Contract not found for approval: " + approvalId
                        ));

        return contractApprovalRepository.findByIdWithLock(approvalId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Approval not found: " + approvalId
                        ));
    }
}
