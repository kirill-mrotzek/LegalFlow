package de.kirillmrotzek.legalflow.integration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import de.kirillmrotzek.legalflow.enums.AuditAction;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.model.AuditEvent;
import de.kirillmrotzek.legalflow.repository.AuditEventRepository;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PowerAutomateEndToEndTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Test
    void shouldCompleteContractReviewWorkflowThroughHttpApi()
            throws Exception {

        String contractNumber = "E2E-" + UUID.randomUUID();

        String requestJson = """
                {
                    "title": "End-to-End Service Agreement",
                    "contractNumber": "%s",
                    "counterparty": "Test Company",
                    "contractType": "SERVICE",
                    "startDate": "%s",
                    "endDate": "%s",
                    "governingLaw": "German law",
                    "contractValue": 1000,
                    "autoRenewal": false,
                    "unlimitedLiability": false
                }
                """.formatted(
                contractNumber,
                LocalDate.now(),
                LocalDate.now().plusYears(1)
        );

        // 1. Create contract
        MvcResult createResult = mockMvc.perform(
                        post("/contracts")
                                .with(httpBasic("kirill", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contractNumber")
                        .value(contractNumber))
                .andReturn();

        String location = createResult.getResponse()
                .getHeader("Location");

        assertThat(location).isNotBlank();

        Long contractId = Long.valueOf(
                location.substring(location.lastIndexOf("/") + 1)
        );

        // 2. Verify contract persistence
        assertThat(contractRepository.findById(contractId))
                .isPresent();

        // 3. Risk Assessment
        mockMvc.perform(
                        get("/contracts/{id}/risk-assessment", contractId)
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").exists());

        // 4. Decision Support
        mockMvc.perform(
                        get("/contracts/{id}/decision-support", contractId)
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requiredApprovals").isArray())
                .andExpect(jsonPath("$.requiredApprovals.length()")
                        .value(1))
                .andExpect(jsonPath("$.requiredApprovals[0]")
                        .value("LEGAL"));

        // 5. Start Review
        mockMvc.perform(
                        post("/contracts/{id}/review/start", contractId)
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewStatus")
                        .value("IN_REVIEW"));

        // 6. Retrieve Approval Workflow
        MvcResult approvalsResult = mockMvc.perform(
                        get("/contracts/{id}/approvals", contractId)
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].approvalRole")
                        .value("LEGAL"))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"))
                .andReturn();

        JsonNode approvals = objectMapper.readTree(
                approvalsResult.getResponse().getContentAsString()
        );

        Long approvalId = approvals.get(0).get("id").asLong();

        // 7. Accept Approval
        mockMvc.perform(
                        post("/approvals/{id}/accept", approvalId)
                                .with(httpBasic("kirill", "password"))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("ACCEPTED"));

        // 8. Approve
        mockMvc.perform(
                        post("/approvals/{id}/approve", approvalId)
                                .with(httpBasic("kirill", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "comment": "Approved in end-to-end test"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPROVED"));

        // 9. Verify final contract status
        assertThat(contractRepository.findById(contractId))
                .isPresent()
                .get()
                .extracting(contract -> contract.getReviewStatus())
                .isEqualTo(ReviewStatus.APPROVED);

        // 10. Verify Audit Trail
        List<AuditEvent> contractEvents =
                auditEventRepository.findAll()
                        .stream()
                        .filter(event ->
                                "Contract".equals(event.getEntityType())
                                        && contractId.equals(
                                        event.getEntityId()
                                )
                        )
                        .toList();

        assertThat(contractEvents)
                .extracting(AuditEvent::getAction)
                .contains(
                        AuditAction.CONTRACT_CREATED,
                        AuditAction.REVIEW_STARTED,
                        AuditAction.REVIEW_APPROVED
                );

        assertThat(contractEvents)
                .allSatisfy(event ->
                        assertThat(event.getTimestamp()).isNotNull()
                );
    }
}
