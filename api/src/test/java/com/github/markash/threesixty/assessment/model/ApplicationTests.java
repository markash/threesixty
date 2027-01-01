package com.github.markash.threesixty.assessment.model;

import com.github.markash.threesixty.ApiApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the application context starts with the DynamoDB beans. No DynamoDB calls are made,
 * so the placeholder endpoint is never contacted.
 */
@SpringBootTest(
        classes = ApiApplication.class,
        properties = {
                "threesixty.dynamodb.region=us-east-1",
                "threesixty.dynamodb.endpoint=http://localhost:8000"
        })
class ApplicationTests {

    // Prevents Spring from contacting the OIDC discovery endpoint at startup
    @MockBean
    ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    DynamoDbEnhancedClient enhancedClient;

    @Autowired
    TimelineRepository timelineRepository;

    @Test
    void applicationContextLoads() {
        assertThat(enhancedClient).isNotNull();
        assertThat(timelineRepository).isNotNull();
    }
}
