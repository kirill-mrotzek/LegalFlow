package de.kirillmrotzek.legalflow.dto;

import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import lombok.Data;

@Data
public class ApprovalRecipientResponse {

    private String principalId;

    private IdentityProvider identityProvider;

    private String username;

    private String email;
}

