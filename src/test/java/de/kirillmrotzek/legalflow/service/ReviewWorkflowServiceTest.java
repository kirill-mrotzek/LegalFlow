package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.enums.AuditAction;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.exception.ContractNotFoundException;
import de.kirillmrotzek.legalflow.exception.InvalidReviewStatusTransitionException;
import de.kirillmrotzek.legalflow.lifecycle.ReviewStatusTransitionValidator;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewWorkflowServiceTest {

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private ReviewStatusTransitionValidator transitionValidator;

    @Mock
    private AuditService auditService;

    @Mock
    private ApprovalWorkflowService approvalWorkflowService;

    @InjectMocks
    private ReviewWorkflowService reviewWorkflowService;

    @Test
    void startReview_shouldMovePendingToInReviewAndStartApprovalWorkflow() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.PENDING);

        when(contractRepository.findByIdWithLock(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result = reviewWorkflowService.startReview(1L);

        assertSame(contract, result);
        assertEquals(ReviewStatus.IN_REVIEW, result.getReviewStatus());

        verify(contractRepository).findByIdWithLock(1L);
        verify(transitionValidator).isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        );
        verify(contractRepository).save(contract);

        verify(approvalWorkflowService).startWorkflow(1L);

        verify(auditService).log(
                AuditAction.REVIEW_STARTED,
                "Contract",
                1L
        );
    }

    @Test
    void startReview_shouldRejectInvalidStatusTransition() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.APPROVED);

        when(contractRepository.findByIdWithLock(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.APPROVED,
                ReviewStatus.IN_REVIEW
        )).thenReturn(false);

        assertThrows(
                InvalidReviewStatusTransitionException.class,
                () -> reviewWorkflowService.startReview(1L)
        );

        verify(contractRepository, never()).save(contract);
        verify(approvalWorkflowService, never()).startWorkflow(1L);
        verify(auditService, never()).log(
                AuditAction.REVIEW_STARTED,
                "Contract",
                1L
        );
    }

    @Test
    void startReview_shouldThrowWhenContractDoesNotExist() {

        when(contractRepository.findByIdWithLock(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ContractNotFoundException.class,
                () -> reviewWorkflowService.startReview(1L)
        );

        verify(transitionValidator, never()).isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        );

        verify(contractRepository, never()).save(
                org.mockito.ArgumentMatchers.any(Contract.class)
        );

        verify(approvalWorkflowService, never()).startWorkflow(1L);

        verify(auditService, never()).log(
                AuditAction.REVIEW_STARTED,
                "Contract",
                1L
        );
    }
}
