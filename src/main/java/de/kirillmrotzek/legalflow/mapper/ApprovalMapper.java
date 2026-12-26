package de.kirillmrotzek.legalflow.mapper;

import de.kirillmrotzek.legalflow.dto.ApprovalHistoryResponse;
import de.kirillmrotzek.legalflow.dto.ApprovalRecipientResponse;
import de.kirillmrotzek.legalflow.dto.ApprovalResponse;
import de.kirillmrotzek.legalflow.model.ApprovalHistory;
import de.kirillmrotzek.legalflow.model.ApprovalRecipient;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ApprovalMapper {

    @Mapping(target = "contractId", source = "contract.id")
    @Mapping(target = "recipients", ignore = true)
    @Mapping(target = "history", ignore = true)
    ApprovalResponse toResponse(ContractApproval approval);

    ApprovalRecipientResponse toRecipientResponse(
            ApprovalRecipient recipient
    );

    ApprovalHistoryResponse toHistoryResponse(
            ApprovalHistory history
    );
}

