package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.model.ApprovalRecipient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRecipientRepository
        extends JpaRepository<ApprovalRecipient, Long> {

    List<ApprovalRecipient> findByApprovalId(Long approvalId);
}
