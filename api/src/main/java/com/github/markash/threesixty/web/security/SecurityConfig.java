package com.github.markash.threesixty.web.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final OidcClientInitiatedLogoutSuccessHandler logoutSuccessHandler;

    public SecurityConfig(@Autowired ClientRegistrationRepository clientRegistrationRepository) {
        this.logoutSuccessHandler = new OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository);
        this.logoutSuccessHandler.setPostLogoutRedirectUri("{baseUrl}/");
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Cookie-based CSRF token readable by Angular's HttpClientXsrfModule.
        // CsrfTokenRequestAttributeHandler skips the XOR masking so Angular can read
        // the raw XSRF-TOKEN cookie value and echo it in X-XSRF-TOKEN.
        var csrfTokenRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfTokenRequestHandler.setCsrfRequestAttributeName(null);
        http.csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(csrfTokenRequestHandler)
                .ignoringRequestMatchers("/back-channel-logout"));

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/assets/**", "/*.js", "/*.css", "/*.ico").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/logged-out", "/session-expired", "/back-channel-logout").permitAll()
                .anyRequest().authenticated());

        // Return 401 to Angular XHR — do not redirect to login page on unauthenticated API calls
        http.exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

        http.oauth2Login(Customizer.withDefaults());

        http.logout(logout -> logout.logoutSuccessHandler(logoutSuccessHandler));

        return http.build();
    }
}
