package de.kirillmrotzek.legalflow.controller;

import de.kirillmrotzek.legalflow.dto.ContractResponse;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.exception.ContractNotFoundException;
import de.kirillmrotzek.legalflow.exception.InvalidReviewStatusTransitionException;
import de.kirillmrotzek.legalflow.mapper.ContractMapper;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.service.ReviewWorkflowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewController.class)
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewWorkflowService reviewWorkflowService;

    @MockitoBean
    private ContractMapper contractMapper;

    @Test
    void startReview_shouldReturnBadRequestForInvalidTransition()
            throws Exception {

        when(reviewWorkflowService.startReview(1L))
                .thenThrow(
                        new InvalidReviewStatusTransitionException(
                                ReviewStatus.PENDING,
                                ReviewStatus.APPROVED
                        )
                );

        mockMvc.perform(
                        post("/contracts/1/review/start")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(
                        jsonPath("$.message").value(
                                "Invalid review status transition: PENDING -> APPROVED"
                        )
                );

        verify(reviewWorkflowService).startReview(1L);
    }

    @Test
    void startReview_shouldReturnNotFoundWhenContractDoesNotExist()
            throws Exception {

        when(reviewWorkflowService.startReview(999L))
                .thenThrow(new ContractNotFoundException(999L));

        mockMvc.perform(
                        post("/contracts/999/review/start")
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(
                        jsonPath("$.message").value(
                                "Contract with id 999 not found"
                        )
                );

        verify(reviewWorkflowService).startReview(999L);
    }

    @Test
    void startReview_shouldStartReviewSuccessfully()
            throws Exception {

        Contract contract = new Contract();
        contract.setId(1L);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);

        ContractResponse response = new ContractResponse();
        response.setId(1L);
        response.setReviewStatus(ReviewStatus.IN_REVIEW);

        when(reviewWorkflowService.startReview(1L))
                .thenReturn(contract);

        when(contractMapper.toResponse(contract))
                .thenReturn(response);

        mockMvc.perform(
                        post("/contracts/1/review/start")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(
                        jsonPath("$.reviewStatus").value("IN_REVIEW")
                );

        verify(reviewWorkflowService).startReview(1L);
        verify(contractMapper).toResponse(contract);
    }
}

