package de.kirillmrotzek.legalflow.model;

import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "approval_assignments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_approval_assignment_principal_provider_role",
                        columnNames = {
                                "principal_id",
                                "identity_provider",
                                "approval_role"
                        }
                )
        }
)
public class ApprovalAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "principal_id", nullable = false, length = 255)
    private String principalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_provider", nullable = false, length = 50)
    private IdentityProvider identityProvider;

    @Column(length = 255)
    private String username;

    @Column(length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_role", nullable = false, length = 50)
    private ApprovalRole approvalRole;

    @Column(nullable = false)
    private boolean active = true;
}
