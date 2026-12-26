package de.kirillmrotzek.legalflow.controller;

import de.kirillmrotzek.legalflow.dto.ApprovalDecisionRequest;
import de.kirillmrotzek.legalflow.dto.ApprovalResponse;
import de.kirillmrotzek.legalflow.mapper.ApprovalMapper;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import de.kirillmrotzek.legalflow.service.ApprovalQueryService;
import de.kirillmrotzek.legalflow.service.ContractApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class ApprovalController {

    private final ContractApprovalService contractApprovalService;
    private final ApprovalQueryService approvalQueryService;
    private final ApprovalMapper approvalMapper;

    @PostMapping("/approvals/{id}/accept")
    public ResponseEntity<ApprovalResponse> accept(
            @PathVariable Long id
    ) {

        ContractApproval approval =
                contractApprovalService.accept(id);

        return ResponseEntity.ok(
                approvalMapper.toResponse(approval)
        );
    }

    @PostMapping("/approvals/{id}/approve")
    public ResponseEntity<ApprovalResponse> approve(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDecisionRequest request
    ) {

        ContractApproval approval =
                contractApprovalService.approve(
                        id,
                        request.getComment()
                );

        return ResponseEntity.ok(
                approvalMapper.toResponse(approval)
        );
    }

    @PostMapping("/approvals/{id}/reject")
    public ResponseEntity<ApprovalResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDecisionRequest request
    ) {

        ContractApproval approval =
                contractApprovalService.reject(
                        id,
                        request.getComment()
                );

        return ResponseEntity.ok(
                approvalMapper.toResponse(approval)
        );
    }

    @GetMapping("/contracts/{id}/approvals")
    public ResponseEntity<List<ApprovalResponse>> getApprovals(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                approvalQueryService.getApprovalsByContractId(id)
        );
    }
}

