package de.kirillmrotzek.legalflow.dto;

import de.kirillmrotzek.legalflow.enums.ApprovalHistoryAction;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ApprovalHistoryResponse {

    private Long id;

    private ApprovalHistoryAction action;

    private String performedBy;

    private IdentityProvider identityProvider;

    private String comment;

    private LocalDateTime timestamp;
}

