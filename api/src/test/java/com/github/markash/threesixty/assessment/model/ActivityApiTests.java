package com.github.markash.threesixty.assessment.model;

import com.github.markash.threesixty.ApiApplication;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = ApiApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
class ActivityApiTests {

    private static final Logger LOG = LoggerFactory.getLogger(ActivityApiTests.class);

    // Prevents Spring from contacting the OIDC discovery endpoint at startup
    @MockBean
    ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    MockMvc mockMvc;

    @Test
    @WithMockUser
    @Sql("timeline_create_01.sql")
    void testActivityEndpointReturnsActivities() throws Exception {
        mockMvc.perform(get("/activity")
                .accept(MediaType.APPLICATION_JSON))
                .andDo(result -> LOG.info("Response: {}", result.getResponse().getContentAsString()))
                .andExpect(status().isOk())
                
                .andExpect(jsonPath("$._embedded.milestones").exists())
                ;
    }
}
