package com.github.markash.threesixty.assessment.model;

import com.github.markash.threesixty.ApiApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(
        classes = ApiApplication.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.sql.init.mode=never"
        })
class ApplicationTests {

    // Prevents Spring from contacting the OIDC discovery endpoint at startup
    @MockBean
    ClientRegistrationRepository clientRegistrationRepository;

    @Test
    void applicationContextLoads() {
    }
}
