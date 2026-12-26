package de.kirillmrotzek.legalflow.dto;

import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ApprovalResponse {

    private Long id;

    private Long contractId;

    private ApprovalRole approvalRole;

    private ApprovalStatus status;

    private Integer sequenceOrder;

    private LocalDateTime requestSentAt;

    private String acceptedBy;

    private LocalDateTime acceptedAt;

    private String decidedBy;

    private LocalDateTime decidedAt;

    private String decisionComment;

    private List<ApprovalRecipientResponse> recipients;

    private List<ApprovalHistoryResponse> history;
}

