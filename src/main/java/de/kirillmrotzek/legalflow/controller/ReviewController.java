package de.kirillmrotzek.legalflow.controller;

import de.kirillmrotzek.legalflow.dto.ContractResponse;
import de.kirillmrotzek.legalflow.exception.ErrorResponse;
import de.kirillmrotzek.legalflow.mapper.ContractMapper;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.service.ReviewWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "Review Workflow",
        description = "API for managing contract review workflow"
)
@RestController
@RequestMapping("/contracts")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewWorkflowService reviewWorkflowService;
    private final ContractMapper contractMapper;

    @PostMapping("/{id}/review/start")
    @Operation(
            summary = "Start contract review",
            description =
                    "Starts the legal review of a contract. "
                            + "The review must currently be in PENDING status.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Contract review started successfully"
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid review status transition",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(
                                            implementation = ErrorResponse.class
                                    )
                            )
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Contract not found",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(
                                            implementation = ErrorResponse.class
                                    )
                            )
                    )
            }
    )
    public ResponseEntity<ContractResponse> startReview(
            @Parameter(description = "Unique contract ID")
            @PathVariable Long id) {

        Contract updatedContract =
                reviewWorkflowService.startReview(id);

        return ResponseEntity.ok(
                contractMapper.toResponse(updatedContract)
        );
    }
}
