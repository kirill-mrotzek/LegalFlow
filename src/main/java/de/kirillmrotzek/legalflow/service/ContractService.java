package de.kirillmrotzek.legalflow.service;

import de.kirillmrotzek.legalflow.decision.LegalReviewDecision;
import de.kirillmrotzek.legalflow.enums.ContractStatus;
import de.kirillmrotzek.legalflow.enums.ContractType;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.enums.RiskLevel;
import de.kirillmrotzek.legalflow.enums.AuditAction;
import de.kirillmrotzek.legalflow.exception.ContractNotFoundException;
import de.kirillmrotzek.legalflow.model.Contract;
import de.kirillmrotzek.legalflow.repository.ContractRepository;
import de.kirillmrotzek.legalflow.risk.RiskAssessment;
import de.kirillmrotzek.legalflow.security.CurrentUserProvider;
import de.kirillmrotzek.legalflow.specification.ContractSpecification;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final RiskAssessmentService riskAssessmentService;
    private final LegalReviewDecisionService legalReviewDecisionService;
    private final AuditService auditService;
    private final RiskAssessmentHistoryService riskAssessmentHistoryService;
    private final LegalReviewDecisionHistoryService
            legalReviewDecisionHistoryService;
    private final ContractRenewalHistoryService contractRenewalHistoryService;
    private final CurrentUserProvider currentUserProvider;

    @Transactional
    @PreAuthorize("hasAuthority('CONTRACT_CREATE')")
    public Contract save(Contract contract) {

        contract.setContractStatus(ContractStatus.DRAFT);
        contract.setReviewStatus(ReviewStatus.PENDING);

        RiskAssessment assessment =
                riskAssessmentService.assess(contract);

        contract.setRiskLevel(assessment.getRiskLevel());

        LegalReviewDecision decision =
                legalReviewDecisionService.decide(assessment);

        contract.setLegalReviewType(
                decision.getReviewType()
        );

        contract.setLegalReviewReason(
                decision.getReason()
        );

        CurrentUserProvider.CurrentUser currentUser =
                currentUserProvider.getCurrentUser();

        contract.setInitiatorId(currentUser.principalId());

        contract.setInitiatorIdentityProvider(
                currentUser.identityProvider()
        );

        contract.setInitiatorEmail(currentUser.email());

        Contract savedContract =
                contractRepository.save(contract);

        riskAssessmentHistoryService.record(
                savedContract,
                assessment.getRiskLevel()
        );

        legalReviewDecisionHistoryService.record(
                savedContract,
                decision
        );

        auditService.log(
                AuditAction.CONTRACT_CREATED,
                "Contract",
                savedContract.getId()
        );

        return savedContract;
    }

    @PreAuthorize("hasAuthority('CONTRACT_READ')")
    public Page<Contract> search(
            ContractStatus status,
            ContractType type,
            RiskLevel riskLevel,
            String counterparty,
            BigDecimal minValue,
            BigDecimal maxValue,
            LocalDate startDateFrom,
            LocalDate startDateTo,
            LocalDate endDateFrom,
            LocalDate endDateTo,
            Pageable pageable) {

        Specification<Contract> specification =
                Specification.allOf();

        if (status != null) {
            specification = specification.and(
                    ContractSpecification.hasStatus(status)
            );
        }

        if (type != null) {
            specification = specification.and(
                    ContractSpecification.hasType(type)
            );
        }

        if (riskLevel != null) {
            specification = specification.and(
                    ContractSpecification.hasRiskLevel(riskLevel)
            );
        }

        if (counterparty != null && !counterparty.isBlank()) {
            specification = specification.and(
                    ContractSpecification.counterpartyContains(counterparty)
            );
        }

        if (minValue != null) {
            specification = specification.and(
                    ContractSpecification.contractValueGreaterThanOrEqualTo(minValue)
            );
        }

        if (maxValue != null) {
            specification = specification.and(
                    ContractSpecification.contractValueLessThanOrEqualTo(maxValue)
            );
        }

        if (startDateFrom != null) {
            specification = specification.and(
                    ContractSpecification.startDateGreaterThanOrEqualTo(startDateFrom)
            );
        }

        if (startDateTo != null) {
            specification = specification.and(
                    ContractSpecification.startDateLessThanOrEqualTo(startDateTo)
            );
        }

        if (endDateFrom != null) {
            specification = specification.and(
                    ContractSpecification.endDateGreaterThanOrEqualTo(endDateFrom)
            );
        }

        if (endDateTo != null) {
            specification = specification.and(
                    ContractSpecification.endDateLessThanOrEqualTo(endDateTo)
            );
        }

        return contractRepository.findAll(
                specification,
                pageable
        );
    }

    @PreAuthorize("hasAuthority('CONTRACT_READ')")
    public Contract findById(Long id) {
        return contractRepository.findById(id)
                .orElseThrow(() -> new ContractNotFoundException(id));
    }

    @Transactional
    @PreAuthorize("hasAuthority('CONTRACT_UPDATE')")
    public Contract update(Long id, Contract contract, String comment) {
        Contract existingContract = findById(id);

        existingContract.setTitle(contract.getTitle());
        existingContract.setContractNumber(contract.getContractNumber());
        existingContract.setCounterparty(contract.getCounterparty());
        existingContract.setContractType(contract.getContractType());
        existingContract.setUnlimitedLiability(
                contract.getUnlimitedLiability()
        );
        existingContract.setStartDate(contract.getStartDate());
        existingContract.setEndDate(contract.getEndDate());
        existingContract.setGoverningLaw(contract.getGoverningLaw());
        existingContract.setContractValue(contract.getContractValue());
        existingContract.setAutoRenewal(contract.getAutoRenewal());

        RiskAssessment assessment =
                riskAssessmentService.assess(existingContract);

        existingContract.setRiskLevel(assessment.getRiskLevel());

        LegalReviewDecision decision =
                legalReviewDecisionService.decide(assessment);

        existingContract.setLegalReviewType(
                decision.getReviewType()
        );

        existingContract.setLegalReviewReason(
                decision.getReason()
        );

        Contract savedContract =
                contractRepository.save(existingContract);

        riskAssessmentHistoryService.record(
                savedContract,
                assessment.getRiskLevel()
        );

        legalReviewDecisionHistoryService.record(
                savedContract,
                decision
        );

        auditService.log(
                AuditAction.CONTRACT_UPDATED,
                "Contract",
                savedContract.getId()
        );

        return savedContract;
    }

    @Transactional
    @PreAuthorize("hasAuthority('CONTRACT_DELETE')")
    public void delete(Long id) {

        Contract existingContract = findById(id);

        riskAssessmentHistoryService.deleteByContractId(id);

        legalReviewDecisionHistoryService.deleteByContractId(id);

        contractRenewalHistoryService.deleteByContractId(id);

        contractRepository.delete(existingContract);

        auditService.log(
                AuditAction.CONTRACT_DELETED,
                "Contract",
                existingContract.getId()
        );
    }
}
