package com.github.markash.threesixty.assessment.audit;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Supplies the name of the authenticated user for the audit fields written by the repositories.
 * Replaces the Spring Data JPA {@code AuditorAware} bean, which has no DynamoDB equivalent.
 */
@Component
public class SecurityContextAuditor {

    public Optional<String> getCurrentAuditor() {
        return Optional.ofNullable(SecurityContextHolder.getContext())
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .map(Authentication::getName);
    }
}
