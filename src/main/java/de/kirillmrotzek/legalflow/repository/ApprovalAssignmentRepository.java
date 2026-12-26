package de.kirillmrotzek.legalflow.repository;

import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import de.kirillmrotzek.legalflow.model.ApprovalAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalAssignmentRepository
        extends JpaRepository<ApprovalAssignment, Long> {

    List<ApprovalAssignment> findByApprovalRoleAndActiveTrue(
            ApprovalRole approvalRole
    );

    boolean existsByPrincipalIdAndIdentityProviderAndApprovalRole(
            String principalId,
            IdentityProvider identityProvider,
            ApprovalRole approvalRole
    );

    boolean existsByPrincipalIdAndIdentityProviderAndApprovalRoleAndActiveTrue(
            String principalId,
            IdentityProvider identityProvider,
            ApprovalRole approvalRole
    );
}
