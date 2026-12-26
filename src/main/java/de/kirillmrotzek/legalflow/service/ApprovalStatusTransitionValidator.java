package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import org.springframework.stereotype.Component;

@Component
public class ApprovalStatusTransitionValidator {

    public boolean isAllowed(
            ApprovalStatus currentStatus,
            ApprovalStatus targetStatus) {

        return switch (currentStatus) {

            case WAITING ->
                    targetStatus == ApprovalStatus.PENDING
                            || targetStatus == ApprovalStatus.CANCELLED;

            case PENDING ->
                    targetStatus == ApprovalStatus.ACCEPTED
                            || targetStatus == ApprovalStatus.CANCELLED;

            case ACCEPTED ->
                    targetStatus == ApprovalStatus.APPROVED
                            || targetStatus == ApprovalStatus.REJECTED
                            || targetStatus == ApprovalStatus.CANCELLED;

            case APPROVED, REJECTED, CANCELLED ->
                    false;
        };
    }
}
