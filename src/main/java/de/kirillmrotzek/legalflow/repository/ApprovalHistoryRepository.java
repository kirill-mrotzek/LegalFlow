package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.model.ApprovalHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalHistoryRepository
        extends JpaRepository<ApprovalHistory, Long> {

    List<ApprovalHistory> findByApprovalIdOrderByTimestampAsc(
            Long approvalId
    );
}
