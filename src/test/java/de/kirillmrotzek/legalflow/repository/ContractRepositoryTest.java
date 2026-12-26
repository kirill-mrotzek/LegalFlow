package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.enums.ContractStatus;
import de.kirillmrotzek.legalflow.enums.ContractType;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.enums.ReviewType;
import de.kirillmrotzek.legalflow.enums.RiskLevel;
import de.kirillmrotzek.legalflow.integration.IntegrationTestBase;
import de.kirillmrotzek.legalflow.model.Contract;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ContractRepositoryTest extends IntegrationTestBase {

    @Autowired
    private ContractRepository contractRepository;

    @Test
    void save_shouldPersistContract() {

        Contract contract = new Contract();

        contract.setTitle("NDA");
        contract.setContractNumber("NDA-001");
        contract.setContractType(ContractType.NDA);
        contract.setContractStatus(ContractStatus.DRAFT);
        contract.setReviewStatus(ReviewStatus.PENDING);
        contract.setLegalReviewType(ReviewType.STANDARD);
        contract.setLegalReviewReason("Standard legal review required");
        contract.setRiskLevel(RiskLevel.LOW);
        contract.setStartDate(LocalDate.of(2026, 1, 1));
        contract.setEndDate(LocalDate.of(2026, 12, 31));
        contract.setCounterparty("Google");

        Contract savedContract = contractRepository.save(contract);

        assertNotNull(savedContract.getId());

        Optional<Contract> result =
                contractRepository.findById(savedContract.getId());

        assertTrue(result.isPresent());

        assertEquals("NDA", result.get().getTitle());
        assertEquals("NDA-001", result.get().getContractNumber());
        assertEquals(ContractType.NDA, result.get().getContractType());
        assertEquals(ContractStatus.DRAFT, result.get().getContractStatus());
        assertEquals(ReviewStatus.PENDING, result.get().getReviewStatus());
        assertEquals(RiskLevel.LOW, result.get().getRiskLevel());
        assertEquals(
                LocalDate.of(2026, 1, 1),
                result.get().getStartDate()
        );
        assertEquals(
                LocalDate.of(2026, 12, 31),
                result.get().getEndDate()
        );
        assertEquals("Google", result.get().getCounterparty());
        assertEquals(
                ReviewType.STANDARD,
                result.get().getLegalReviewType()
        );
    }

    @Test
    void findAll_shouldReturnContracts() {

        Contract contract1 = new Contract();
        contract1.setTitle("NDA");
        contract1.setContractNumber("NDA-001");
        contract1.setContractType(ContractType.NDA);
        contract1.setContractStatus(ContractStatus.DRAFT);
        contract1.setReviewStatus(ReviewStatus.PENDING);
        contract1.setLegalReviewType(ReviewType.STANDARD);
        contract1.setLegalReviewReason("Standard legal review required");
        contract1.setRiskLevel(RiskLevel.LOW);
        contract1.setStartDate(LocalDate.of(2026, 1, 1));
        contract1.setEndDate(LocalDate.of(2026, 12, 31));
        contract1.setCounterparty("Google");

        Contract contract2 = new Contract();
        contract2.setTitle("Service Agreement");
        contract2.setContractNumber("SA-001");
        contract2.setContractType(ContractType.SERVICE);
        contract2.setContractStatus(ContractStatus.ACTIVE);
        contract2.setReviewStatus(ReviewStatus.PENDING);
        contract2.setLegalReviewType(ReviewType.STANDARD);
        contract2.setLegalReviewReason("Standard legal review required");
        contract2.setRiskLevel(RiskLevel.MEDIUM);
        contract2.setStartDate(LocalDate.of(2026, 2, 1));
        contract2.setEndDate(LocalDate.of(2027, 1, 31));
        contract2.setCounterparty("Microsoft");

        contractRepository.save(contract1);
        contractRepository.save(contract2);

        List<Contract> result = contractRepository.findAll();

        assertEquals(2, result.size());
        assertEquals("NDA", result.get(0).getTitle());
        assertEquals("Service Agreement", result.get(1).getTitle());
    }

    @Test
    void save_shouldRejectDuplicateContractNumber() {

        Contract contract1 = new Contract();

        contract1.setTitle("NDA");
        contract1.setContractNumber("NDA-001");
        contract1.setContractType(ContractType.NDA);
        contract1.setContractStatus(ContractStatus.DRAFT);
        contract1.setReviewStatus(ReviewStatus.PENDING);
        contract1.setLegalReviewType(ReviewType.STANDARD);
        contract1.setLegalReviewReason("Standard legal review required");
        contract1.setRiskLevel(RiskLevel.LOW);
        contract1.setStartDate(LocalDate.of(2026, 1, 1));
        contract1.setEndDate(LocalDate.of(2026, 12, 31));
        contract1.setCounterparty("Google");

        Contract contract2 = new Contract();

        contract2.setTitle("Another NDA");
        contract2.setContractNumber("NDA-001");
        contract2.setContractType(ContractType.NDA);
        contract2.setContractStatus(ContractStatus.DRAFT);
        contract2.setReviewStatus(ReviewStatus.PENDING);
        contract2.setLegalReviewType(ReviewType.STANDARD);
        contract2.setLegalReviewReason("Standard legal review required");
        contract2.setRiskLevel(RiskLevel.LOW);
        contract2.setStartDate(LocalDate.of(2026, 2, 1));
        contract2.setEndDate(LocalDate.of(2026, 12, 31));
        contract2.setCounterparty("Microsoft");

        contractRepository.save(contract1);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> contractRepository.saveAndFlush(contract2)
        );
    }

    @Test
    void findByIdWithLock_shouldReturnContract() {

        Contract contract = new Contract();

        contract.setTitle("Lock Test NDA");
        contract.setContractNumber("NDA-LOCK-001");
        contract.setContractType(ContractType.NDA);
        contract.setContractStatus(ContractStatus.DRAFT);
        contract.setReviewStatus(ReviewStatus.PENDING);
        contract.setLegalReviewType(ReviewType.STANDARD);
        contract.setLegalReviewReason("Standard legal review required");
        contract.setRiskLevel(RiskLevel.LOW);
        contract.setStartDate(LocalDate.of(2026, 1, 1));
        contract.setEndDate(LocalDate.of(2026, 12, 31));
        contract.setCounterparty("Test Company");

        Contract savedContract = contractRepository.saveAndFlush(contract);

        Optional<Contract> result =
                contractRepository.findByIdWithLock(savedContract.getId());

        assertTrue(result.isPresent());
        assertEquals(savedContract.getId(), result.get().getId());
        assertEquals("Lock Test NDA", result.get().getTitle());
    }
}
