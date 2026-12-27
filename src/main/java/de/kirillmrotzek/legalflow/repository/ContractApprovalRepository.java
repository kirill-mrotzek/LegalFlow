package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.model.ContractApproval;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContractApprovalRepository
        extends JpaRepository<ContractApproval, Long> {

    List<ContractApproval> findByContractIdOrderBySequenceOrderAsc(
            Long contractId
    );

    Optional<ContractApproval> findFirstByContractIdAndSequenceOrderGreaterThanOrderBySequenceOrderAsc(
            Long contractId,
            Integer sequenceOrder
    );

    @Query("""
            SELECT approval.contract.id
            FROM ContractApproval approval
            WHERE approval.id = :approvalId
            """)
    Optional<Long> findContractIdByApprovalId(
            @Param("approvalId") Long approvalId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT approval
            FROM ContractApproval approval
            WHERE approval.id = :approvalId
            """)
    Optional<ContractApproval> findByIdWithLock(
            @Param("approvalId") Long approvalId
    );
}
