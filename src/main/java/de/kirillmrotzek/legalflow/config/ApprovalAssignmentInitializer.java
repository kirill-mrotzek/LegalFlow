package de.kirillmrotzek.legalflow.config;

import de.kirillmrotzek.legalflow.enums.ApprovalRole;
import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import de.kirillmrotzek.legalflow.model.ApprovalAssignment;
import de.kirillmrotzek.legalflow.repository.ApprovalAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"dev", "test"})
@RequiredArgsConstructor
public class ApprovalAssignmentInitializer implements ApplicationRunner {

    private final ApprovalAssignmentRepository approvalAssignmentRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createAssignment("kirill", ApprovalRole.LEGAL);
        createAssignment("finance", ApprovalRole.FINANCE);
        createAssignment("management", ApprovalRole.MANAGEMENT);
    }

    private void createAssignment(
            String username,
            ApprovalRole approvalRole) {

        boolean exists =
                approvalAssignmentRepository
                        .existsByPrincipalIdAndIdentityProviderAndApprovalRole(
                                username,
                                IdentityProvider.LOCAL,
                                approvalRole
                        );

        if (exists) {
            return;
        }

        ApprovalAssignment assignment = new ApprovalAssignment();

        assignment.setPrincipalId(username);
        assignment.setIdentityProvider(IdentityProvider.LOCAL);
        assignment.setUsername(username);
        assignment.setApprovalRole(approvalRole);
        assignment.setActive(true);

        approvalAssignmentRepository.save(assignment);
    }
}


