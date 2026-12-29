package com.github.markash.threesixty.web.security;

import com.github.markash.threesixty.web.service.CurrentSession;
import com.github.markash.threesixty.web.service.UserInfo;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.Optional;

import static java.util.Objects.requireNonNull;
import static java.util.Objects.requireNonNullElse;

@Component
public class CurrentUserProvider implements CurrentSession {

    public Optional<UserInfo> getCurrentUser() {
        return getOauth2User().map(user -> new UserInfo() {
            @Override
            public String getUsername() {
                return requireNonNullElse(user.getAttribute("preferred_username"), "");
            }

            @Override
            public String getFirstName() {
                return requireNonNullElse(user.getAttribute("given_name"), "");
            }

            @Override
            public String getLastName() {
                return requireNonNullElse(user.getAttribute("family_name"), "");
            }

            @Override
            public String getName() {
                return requireNonNull(user.getName());
            }
        });
    }

    protected Optional<OidcUser> getOauth2User() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof OAuth2AuthenticationToken token &&
                token.getPrincipal() instanceof OidcUser oidcUser) {
            return Optional.of(oidcUser);
        }
        return Optional.empty();
    }

    @Override
    public ZoneId getTimeZone() {
        return getOauth2User()
                .map(user -> user.<String>getAttribute("zoneinfo"))
                .map(ZoneId::of)
                .orElse(ZoneId.systemDefault());
    }

    @Override
    public boolean hasRole(String role) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            return authentication.getAuthorities().stream()
                    .anyMatch(auth -> auth.getAuthority().equals(role));
        }
        return false;
    }
}
