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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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

    @InjectMocks
    private ReviewWorkflowService reviewWorkflowService;

    @Test
    void shouldChangeStatusFromPendingToInReview() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.PENDING);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result = reviewWorkflowService.changeStatus(
                1L,
                ReviewStatus.IN_REVIEW
        );

        assertEquals(
                ReviewStatus.IN_REVIEW,
                result.getReviewStatus()
        );

        verify(contractRepository).save(contract);
        verify(transitionValidator).isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        );
        verify(auditService).log(
                AuditAction.STATUS_CHANGED,
                "Contract",
                contract.getId()
        );
    }

    @Test
    void shouldChangeStatusFromInReviewToApproved() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.APPROVED
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result = reviewWorkflowService.changeStatus(
                1L,
                ReviewStatus.APPROVED
        );

        assertEquals(
                ReviewStatus.APPROVED,
                result.getReviewStatus()
        );

        verify(contractRepository).save(contract);
        verify(transitionValidator).isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.APPROVED
        );
        verify(auditService).log(
                AuditAction.STATUS_CHANGED,
                "Contract",
                contract.getId()
        );
    }

    @Test
    void shouldChangeStatusFromInReviewToRejected() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.REJECTED
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result = reviewWorkflowService.changeStatus(
                1L,
                ReviewStatus.REJECTED
        );

        assertEquals(
                ReviewStatus.REJECTED,
                result.getReviewStatus()
        );

        verify(contractRepository).save(contract);
        verify(transitionValidator).isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.REJECTED
        );
        verify(auditService).log(
                AuditAction.STATUS_CHANGED,
                "Contract",
                contract.getId()
        );
    }

    @Test
    void shouldRejectPendingToApproved() {

        Contract contract = new Contract();
        contract.setReviewStatus(ReviewStatus.PENDING);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.APPROVED
        )).thenReturn(false);

        assertThrows(
                InvalidReviewStatusTransitionException.class,
                () -> reviewWorkflowService.changeStatus(
                        1L,
                        ReviewStatus.APPROVED
                )
        );
        verify(contractRepository, never()).save(contract);
        verify(auditService, never()).log(
                any(AuditAction.class),
                anyString(),
                anyLong()
        );
    }

    @Test
    void shouldThrowContractNotFoundExceptionWhenContractDoesNotExist() {

        when(contractRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ContractNotFoundException.class,
                () -> reviewWorkflowService.changeStatus(
                        1L,
                        ReviewStatus.PENDING
                )
        );
        verify(transitionValidator, never()).isAllowed(
                any(ReviewStatus.class),
                any(ReviewStatus.class)
        );
        verify(auditService, never()).log(
                any(AuditAction.class),
                anyString(),
                anyLong()
        );
    }

    @Test
    void startReview_shouldMovePendingToInReview() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.PENDING);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result =
                reviewWorkflowService.startReview(1L);

        assertSame(contract, result);

        assertEquals(
                ReviewStatus.IN_REVIEW,
                contract.getReviewStatus()
        );

        verify(contractRepository).findById(1L);
        verify(contractRepository).save(contract);

        verify(transitionValidator).isAllowed(
                ReviewStatus.PENDING,
                ReviewStatus.IN_REVIEW
        );
        verify(auditService).log(
                AuditAction.REVIEW_STARTED,
                "Contract",
                contract.getId()
        );
    }

    @Test
    void approveReview_shouldMoveInReviewToApproved() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.APPROVED
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result =
                reviewWorkflowService.approveReview(1L);

        assertSame(contract, result);

        assertEquals(
                ReviewStatus.APPROVED,
                contract.getReviewStatus()
        );

        verify(contractRepository).findById(1L);
        verify(contractRepository).save(contract);

        verify(transitionValidator).isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.APPROVED
        );
        verify(auditService).log(
                AuditAction.REVIEW_APPROVED,
                "Contract",
                contract.getId()
        );
    }

    @Test
    void rejectReview_shouldMoveInReviewToRejected() {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);

        when(contractRepository.findById(1L))
                .thenReturn(Optional.of(contract));

        when(transitionValidator.isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.REJECTED
        )).thenReturn(true);

        when(contractRepository.save(contract))
                .thenReturn(contract);

        Contract result =
                reviewWorkflowService.rejectReview(1L);

        assertSame(contract, result);

        assertEquals(
                ReviewStatus.REJECTED,
                contract.getReviewStatus()
        );

        verify(contractRepository).findById(1L);
        verify(contractRepository).save(contract);

        verify(transitionValidator).isAllowed(
                ReviewStatus.IN_REVIEW,
                ReviewStatus.REJECTED
        );
        verify(auditService).log(
                AuditAction.REVIEW_REJECTED,
                "Contract",
                contract.getId()
        );
    }
}
