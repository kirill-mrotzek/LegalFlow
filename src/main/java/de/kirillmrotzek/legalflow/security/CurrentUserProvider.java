package de.kirillmrotzek.legalflow.security;

import de.kirillmrotzek.legalflow.enums.IdentityProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {

    public CurrentUser getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new IllegalStateException(
                    "No authenticated user found"
            );
        }

        if (!(authentication instanceof UsernamePasswordAuthenticationToken)) {
            throw new IllegalStateException(
                    "Unsupported authentication type"
            );
        }

        String username = authentication.getName();

        return new CurrentUser(
                username,
                IdentityProvider.LOCAL,
                username,
                null
        );
    }

    public record CurrentUser(
            String principalId,
            IdentityProvider identityProvider,
            String username,
            String email
    ) {
    }
}
