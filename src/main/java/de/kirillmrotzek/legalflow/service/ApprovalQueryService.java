package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.dto.ApprovalResponse;
import de.kirillmrotzek.legalflow.exception.ContractNotFoundException;
import de.kirillmrotzek.legalflow.mapper.ApprovalMapper;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import de.kirillmrotzek.legalflow.repository.ApprovalHistoryRepository;
import de.kirillmrotzek.legalflow.repository.ApprovalRecipientRepository;
import de.kirillmrotzek.legalflow.repository.ContractApprovalRepository;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApprovalQueryService {

    private final ContractRepository contractRepository;
    private final ContractApprovalRepository contractApprovalRepository;
    private final ApprovalRecipientRepository approvalRecipientRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final ApprovalMapper approvalMapper;

    @PreAuthorize("hasAuthority('CONTRACT_READ')")
    @Transactional(readOnly = true)
    public List<ApprovalResponse> getApprovalsByContractId(Long contractId) {

        contractRepository.findById(contractId)
                .orElseThrow(() -> new ContractNotFoundException(contractId));

        List<ContractApproval> approvals =
                contractApprovalRepository
                        .findByContractIdOrderBySequenceOrderAsc(contractId);

        return approvals.stream()
                .map(approval -> {

                    ApprovalResponse response =
                            approvalMapper.toResponse(approval);

                    response.setRecipients(
                            approvalRecipientRepository
                                    .findByApprovalId(approval.getId())
                                    .stream()
                                    .map(approvalMapper::toRecipientResponse)
                                    .toList()
                    );

                    response.setHistory(
                            approvalHistoryRepository
                                    .findByApprovalIdOrderByTimestampAsc(
                                            approval.getId()
                                    )
                                    .stream()
                                    .map(approvalMapper::toHistoryResponse)
                                    .toList()
                    );

                    return response;
                })
                .toList();
    }
}

