package de.kirillmrotzek.legalflow.security;

import com.fasterxml.jackson.databind.JsonNode;
import de.kirillmrotzek.legalflow.enums.ContractStatus;
import de.kirillmrotzek.legalflow.enums.ContractType;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.enums.ReviewType;
import de.kirillmrotzek.legalflow.enums.RiskLevel;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewApprovalSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ContractRepository contractRepository;

    @Test
    void userWithReviewApproveAuthority_shouldApproveContractReview()
            throws Exception {

        Contract contract = createContractWithStartedReview();
        Long approvalId = getLegalApprovalId(contract);

        mockMvc.perform(
                        post("/approvals/{id}/accept", approvalId)
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        post("/approvals/{id}/approve", approvalId)
                                .with(httpBasic("kirill", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "comment": "Approved after legal review"
                                        }
                                        """)
                )
                .andExpect(status().isOk());

        Contract updatedContract = contractRepository
                .findById(contract.getId())
                .orElseThrow();

        assertThat(updatedContract.getReviewStatus())
                .isEqualTo(ReviewStatus.APPROVED);
    }

    @Test
    void reviewerWithoutReviewApproveAuthority_shouldBeForbidden()
            throws Exception {

        Contract contract = createContractWithStartedReview();
        Long approvalId = getLegalApprovalId(contract);

        mockMvc.perform(
                        post("/approvals/{id}/approve", approvalId)
                                .with(httpBasic("reviewer", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "comment": "Attempted approval"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void financeUser_shouldNotApproveLegalReview()
            throws Exception {

        Contract contract = createContractWithStartedReview();
        Long approvalId = getLegalApprovalId(contract);

        mockMvc.perform(
                        post("/approvals/{id}/approve", approvalId)
                                .with(httpBasic("finance", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "comment": "Attempted approval"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void managementUser_shouldNotApproveLegalReview()
            throws Exception {

        Contract contract = createContractWithStartedReview();
        Long approvalId = getLegalApprovalId(contract);

        mockMvc.perform(
                        post("/approvals/{id}/approve", approvalId)
                                .with(httpBasic("management", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "comment": "Attempted approval"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUser_shouldBeUnauthorized()
            throws Exception {

        Contract contract = createContractWithStartedReview();
        Long approvalId = getLegalApprovalId(contract);

        mockMvc.perform(
                        post("/approvals/{id}/approve", approvalId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "comment": "Attempted approval"
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());
    }

    private Contract createContractWithStartedReview() throws Exception {

        Contract contract = new Contract();

        contract.setTitle("RBAC Test Contract");
        contract.setContractNumber("RBAC-" + System.nanoTime());
        contract.setContractType(ContractType.SERVICE);
        contract.setContractStatus(ContractStatus.DRAFT);
        contract.setReviewStatus(ReviewStatus.PENDING);
        contract.setRiskLevel(RiskLevel.LOW);

        contract.setStartDate(LocalDate.now());
        contract.setEndDate(LocalDate.now().plusYears(1));

        contract.setAutoRenewal(false);
        contract.setUnlimitedLiability(false);

        contract.setCounterparty("RBAC Test Counterparty");
        contract.setGoverningLaw("German law");

        contract.setContractValue(BigDecimal.valueOf(1000));

        contract.setLegalReviewType(ReviewType.STANDARD);
        contract.setLegalReviewReason("RBAC integration test");

        contract = contractRepository.save(contract);

        mockMvc.perform(
                        post("/contracts/{id}/review/start", contract.getId())
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk());

        return contract;
    }

    private Long getLegalApprovalId(Contract contract) throws Exception {

        String response = mockMvc.perform(
                        get("/contracts/{id}/approvals", contract.getId())
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode approvals = com.fasterxml.jackson.databind.json.JsonMapper
                .builder()
                .build()
                .readTree(response);

        assertThat(approvals.isArray()).isTrue();
        assertThat(approvals.isEmpty()).isFalse();

        return approvals.get(0).get("id").asLong();
    }
}

