package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.enums.ContractStatus;
import de.kirillmrotzek.legalflow.enums.ReviewStatus;
import de.kirillmrotzek.legalflow.enums.RiskLevel;
import de.kirillmrotzek.legalflow.model.Contract;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ContractRepository
        extends JpaRepository<Contract, Long>,
        JpaSpecificationExecutor<Contract> {

    List<Contract> findByContractStatusAndEndDateBefore(
            ContractStatus contractStatus,
            LocalDate date
    );

    List<Contract> findByContractStatusAndEndDateBetween(
            ContractStatus contractStatus,
            LocalDate startDate,
            LocalDate endDate
    );

    long countByRiskLevel(RiskLevel riskLevel);

    long countByReviewStatus(ReviewStatus reviewStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT contract
        FROM Contract contract
        WHERE contract.id = :contractId
        """)
    Optional<Contract> findByIdWithLock(
            @Param("contractId") Long contractId
    );
}