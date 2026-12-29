package com.github.markash.threesixty.security;

import com.github.markash.threesixty.web.security.AzureGrantedAuthoritiesMapper;
import com.github.markash.threesixty.web.security.CurrentUserProvider;
import com.github.markash.threesixty.web.service.UserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class OidcSecurityTest {

    private DefaultCurrentUserProvider userProvider;

    @BeforeEach
    void before() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("preferred_username", "c.brown@gmail.com");
        claims.put("given_name", "Charlie");
        claims.put("family_name", "Brown");
        claims.put("sub", "1234567890");
        this.userProvider = new DefaultCurrentUserProvider(claims);
    }

    @Test
    void testCurrentUserProvider() {
        Optional<UserInfo> result = this.userProvider.getCurrentUser();
        assertTrue(result.isPresent(), "User info should not be empty");
        UserInfo userInfo = result.get();
        assertEquals("c.brown@gmail.com", userInfo.getUsername());
        assertEquals("Charlie", userInfo.getFirstName());
        assertEquals("Brown", userInfo.getLastName());
        assertEquals("Charlie Brown", userInfo.getFullName());
    }

    @Test
    void testAzureGrantedAuthority() {
        Optional<OidcUser> result = this.userProvider.getOauth2User();
        assertTrue(result.isPresent(), "Result should not be empty");
        Collection<? extends GrantedAuthority> grantedAuthorities =
                new AzureGrantedAuthoritiesMapper().mapAuthorities(result.get().getAuthorities());
        assertEquals(2, grantedAuthorities.size());
        assertTrue(grantedAuthorities.stream().anyMatch(a -> "User.Read".equals(a.getAuthority())));
        assertTrue(grantedAuthorities.stream().anyMatch(a -> "Assessment.Read".equals(a.getAuthority())));
    }

    /** Test double: overrides getOauth2User() so no Spring context is needed. */
    private static class DefaultCurrentUserProvider extends CurrentUserProvider {
        private final Map<String, Object> claims;

        DefaultCurrentUserProvider(Map<String, Object> claims) {
            this.claims = claims;
        }

        @Override
        public Optional<OidcUser> getOauth2User() {
            OidcIdToken token = new OidcIdToken(
                    "TestIdToken",
                    LocalDateTime.now().minusDays(1).atZone(ZoneId.systemDefault()).toInstant(),
                    LocalDateTime.now().plusDays(1).atZone(ZoneId.systemDefault()).toInstant(),
                    claims);
            Map<String, Object> userClaims = new HashMap<>();
            userClaims.put("roles", List.of("User.Read", "Assessment.Read"));
            userClaims.put("name", "Charlie Brown");
            OidcUserAuthority authority = new OidcUserAuthority(token, new OidcUserInfo(userClaims));
            List<GrantedAuthority> grantedAuthorities = new ArrayList<>();
            grantedAuthorities.add(authority);
            return Optional.of(new DefaultOidcUser(grantedAuthorities, token));
        }
    }
}
