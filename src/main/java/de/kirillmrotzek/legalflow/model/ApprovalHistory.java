package de.kirillmrotzek.legalflow.model;

import de.kirillmrotzek.legalflow.enums.ApprovalHistoryAction;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "approval_history")
public class ApprovalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "approval_id", nullable = false)
    private ContractApproval approval;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ApprovalHistoryAction action;

    @Column(name = "performed_by", nullable = false, length = 255)
    private String performedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_provider", nullable = false, length = 50)
    private IdentityProvider identityProvider;

    @Column(length = 2000)
    private String comment;

    @Column(name = "event_timestamp", nullable = false)
    private LocalDateTime timestamp;
}
