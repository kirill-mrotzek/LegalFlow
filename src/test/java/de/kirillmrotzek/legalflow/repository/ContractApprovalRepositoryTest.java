package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.ApprovalStatus;
import de.kirillmrotzek.legalflow.enums.ContractStatus;
import de.kirillmrotzek.legalflow.enums.ContractType;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.enums.ReviewType;
import de.kirillmrotzek.legalflow.enums.RiskLevel;
import de.kirillmrotzek.legalflow.integration.IntegrationTestBase;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.model.ContractApproval;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ContractApprovalRepositoryTest extends IntegrationTestBase {

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private ContractApprovalRepository contractApprovalRepository;

    @Test
    void shouldSaveAndLoadContractApproval() {

        Contract contract = createTestContract();

        ContractApproval approval = createApproval(contract, 1);
        approval.setStatus(ApprovalStatus.PENDING);

        ContractApproval savedApproval =
                contractApprovalRepository.save(approval);

        ContractApproval loadedApproval =
                contractApprovalRepository.findById(savedApproval.getId())
                        .orElseThrow();

        assertThat(loadedApproval.getApprovalRole())
                .isEqualTo(ApprovalRole.LEGAL);

        assertThat(loadedApproval.getStatus())
                .isEqualTo(ApprovalStatus.PENDING);

        assertThat(loadedApproval.getContract().getId())
                .isEqualTo(contract.getId());
    }

    @Test
    void shouldFindApprovalsByContractInSequenceOrder() {

        Contract contract = createTestContract();

        ContractApproval second = createApproval(contract, 2);
        ContractApproval first = createApproval(contract, 1);

        contractApprovalRepository.save(second);
        contractApprovalRepository.save(first);

        List<ContractApproval> approvals =
                contractApprovalRepository
                        .findByContractIdOrderBySequenceOrderAsc(
                                contract.getId()
                        );

        assertThat(approvals)
                .extracting(ContractApproval::getSequenceOrder)
                .containsExactly(1, 2);
    }

    @Test
    void shouldFindFirstApprovalAfterGivenSequenceOrder() {

        Contract contract = createTestContract();

        contractApprovalRepository.save(createApproval(contract, 1));
        contractApprovalRepository.save(createApproval(contract, 2));
        contractApprovalRepository.save(createApproval(contract, 3));

        var nextApproval = contractApprovalRepository
                .findFirstByContractIdAndSequenceOrderGreaterThanOrderBySequenceOrderAsc(
                        contract.getId(),
                        1
                );

        assertThat(nextApproval).isPresent();

        assertThat(nextApproval.get().getSequenceOrder())
                .isEqualTo(2);
    }

    @Test
    void shouldFindApprovalWithPessimisticWriteLock() {

        Contract contract = createTestContract();

        ContractApproval approval = createApproval(contract, 1);

        ContractApproval savedApproval =
                contractApprovalRepository.saveAndFlush(approval);

        ContractApproval lockedApproval =
                contractApprovalRepository
                        .findByIdWithLock(savedApproval.getId())
                        .orElseThrow();

        assertThat(lockedApproval.getId())
                .isEqualTo(savedApproval.getId());

        assertThat(lockedApproval.getSequenceOrder())
                .isEqualTo(1);
    }

    private Contract createTestContract() {

        Contract contract = new Contract();

        contract.setTitle("Repository Test Contract");
        contract.setContractNumber("REPO-" + System.nanoTime());
        contract.setContractType(ContractType.SERVICE);
        contract.setContractStatus(ContractStatus.DRAFT);
        contract.setReviewStatus(ReviewStatus.IN_REVIEW);
        contract.setRiskLevel(RiskLevel.LOW);
        contract.setStartDate(LocalDate.now());
        contract.setEndDate(LocalDate.now().plusYears(1));
        contract.setAutoRenewal(false);
        contract.setUnlimitedLiability(false);
        contract.setCounterparty("Repository Test Counterparty");
        contract.setGoverningLaw("German law");
        contract.setContractValue(BigDecimal.valueOf(1000));
        contract.setLegalReviewType(ReviewType.STANDARD);
        contract.setLegalReviewReason("Repository integration test");

        return contractRepository.save(contract);
    }

    private ContractApproval createApproval(
            Contract contract,
            int sequenceOrder
    ) {

        ContractApproval approval = new ContractApproval();

        approval.setContract(contract);
        approval.setApprovalRole(ApprovalRole.LEGAL);
        approval.setStatus(ApprovalStatus.WAITING);
        approval.setSequenceOrder(sequenceOrder);

        return approval;
    }
}
