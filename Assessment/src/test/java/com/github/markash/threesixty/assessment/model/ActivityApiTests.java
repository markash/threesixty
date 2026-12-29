package com.github.markash.threesixty.assessment.model;

import com.github.markash.threesixty.assessment.AssessmentApplication;
import com.github.markash.threesixty.assessment.config.PersistenceConfig;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.htmlunit.webdriver.LocalHostWebConnectionHtmlUnitDriver;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.client.Traverson;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//@ExtendWith(SpringExtension.class)
//@ContextConfiguration(classes = { AssessmentApplication.class })
//@WebAppConfiguration


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ActivityApiTests {
    private static final Logger LOG = LoggerFactory.getLogger(ActivityApiTests.class);

    @Autowired
    WebApplicationContext context;

    @Autowired
    TimelineRepository timelineRepository;
    @Autowired
    ActivityRepository activityRepository;

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate template;

    private static final String SERVICE_URI = "http://localhost:%s/activity";

    @Test
    @Sql("timeline_create_01.sql")
    void testActivity() throws Exception {

        Timeline timeline = timelineRepository.findByName("Test Timeline");
        Milestone milestone = new Milestone();
        milestone.setDueDateTime(LocalDate.parse("2024-05-17"));
        activityRepository.save(milestone);
        timelineRepository.save(timeline);

        var traverson = new Traverson(URI.create(String.format(SERVICE_URI, port)), MediaTypes.HAL_JSON);

        // Set up path traversal
        var builder = traverson.follow("activities");

        LOG.info("Discovered link: {}", builder.asTemplatedLink());

        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(MockMvcRequestBuilders.get("/activity"))

                .alwaysDo(result -> {
                    System.out.println(result);
                })
                .build();

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.get("/activity")).andReturn();
        String content = result.getResponse().getContentAsString();
        System.out.println("result = " + content);
    }

}
