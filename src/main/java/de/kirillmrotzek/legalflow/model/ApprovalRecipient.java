package de.kirillmrotzek.legalflow.model;

import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
        name = "approval_recipients",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_approval_recipient_principal",
                        columnNames = {
                                "approval_id",
                                "principal_id",
                                "identity_provider"
                        }
                )
        }
)
public class ApprovalRecipient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "approval_id", nullable = false)
    private ContractApproval approval;

    @Column(name = "principal_id", nullable = false, length = 255)
    private String principalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_provider", nullable = false, length = 50)
    private IdentityProvider identityProvider;

    @Column(length = 255)
    private String username;

    @Column(length = 255)
    private String email;
}
