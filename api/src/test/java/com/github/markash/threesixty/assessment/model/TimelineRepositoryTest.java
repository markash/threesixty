package com.github.markash.threesixty.assessment.model;

import com.github.markash.threesixty.assessment.audit.SecurityContextAuditor;
import com.github.markash.threesixty.persistence.EmbeddedDynamoDb;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TimelineRepositoryTest {

    private static EmbeddedDynamoDb dynamoDb;
    private TimelineRepository repository;

    @BeforeAll
    static void startDynamoDb() {
        dynamoDb = new EmbeddedDynamoDb();
    }

    @AfterAll
    static void stopDynamoDb() {
        dynamoDb.close();
    }

    @BeforeEach
    void createTable() {
        repository = new TimelineRepository(dynamoDb.enhancedClient(), EmbeddedDynamoDb.properties(), new SecurityContextAuditor());
        repository.createTable();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("MarkA", null, "ROLE_USER"));
    }

    @AfterEach
    void dropTable() {
        repository.deleteTable();
        SecurityContextHolder.clearContext();
    }

    private Timeline seedTimeline() {
        Timeline timeline = new Timeline();
        timeline.setName("Test Timeline");
        timeline.setStart(LocalDate.parse("2024-05-01"));
        timeline.setEnd(LocalDate.parse("2024-05-31"));
        return repository.save(timeline);
    }

    @Test
    void saveAssignsIdAndAuditFields() {
        Timeline saved = seedTimeline();

        assertThat(saved.getId()).isNotBlank();
        assertThat(saved.getCreatedBy()).isEqualTo("MarkA");
        assertThat(saved.getCreatedDate()).isNotNull();
        assertThat(saved.getLastModifiedBy()).isEqualTo("MarkA");
        assertThat(saved.getLastModifiedDate()).isNotNull();
    }

    @Test
    void findByNameReturnsStoredTimeline() {
        seedTimeline();

        Timeline timeline = repository.findByName("Test Timeline").orElseThrow();

        assertThat(timeline.getStart()).isEqualTo(LocalDate.parse("2024-05-01"));
        assertThat(timeline.getEnd()).isEqualTo(LocalDate.parse("2024-05-31"));
        assertThat(timeline.isActive()).isTrue();
    }

    @Test
    void findByNameReturnsEmptyForUnknownName() {
        seedTimeline();

        assertThat(repository.findByName("No Such Timeline")).isEmpty();
    }

    @Test
    void milestonesArePersistedInsideTheTimeline() {
        Timeline timeline = seedTimeline();
        timeline.addActivity(new Milestone("2024-05-17"));
        assertThat(timeline.getEnd()).isEqualTo(LocalDate.parse("2024-05-31"));

        timeline.addActivity(new Milestone("2024-06-24T00:00:00"));
        assertThat(timeline.getStart()).isEqualTo(LocalDate.parse("2024-05-01"));
        assertThat(timeline.getEnd()).isEqualTo(LocalDate.parse("2024-06-24"));

        repository.save(timeline);

        Timeline reloaded = repository.findByName("Test Timeline").orElseThrow();
        assertThat(reloaded.getEnd()).isEqualTo(LocalDate.parse("2024-06-24"));
        assertThat(reloaded.getActivities()).hasSize(2);
        assertThat(reloaded.getActivities()).allSatisfy(activity -> {
            assertThat(activity).isInstanceOf(Milestone.class);
            assertThat(activity.getType()).isEqualTo(ActivityTypes.MILESTONE);
            assertThat(activity.getId()).isNotBlank();
        });
        assertThat(reloaded.getActivities())
                .extracting(activity -> ((Milestone) activity).getDueDateTime())
                .containsExactlyInAnyOrder(
                        LocalDateTime.parse("2024-05-17T00:00"),
                        LocalDateTime.parse("2024-06-24T00:00"));
    }

    @Test
    void secondSaveKeepsCreationAuditAndUpdatesModification() {
        Timeline timeline = seedTimeline();
        var created = timeline.getCreatedDate();

        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("JaneS", null, "ROLE_USER"));
        repository.save(timeline);

        Timeline reloaded = repository.findById(timeline.getId()).orElseThrow();
        assertThat(reloaded.getCreatedBy()).isEqualTo("MarkA");
        assertThat(reloaded.getCreatedDate()).isEqualTo(created);
        assertThat(reloaded.getLastModifiedBy()).isEqualTo("JaneS");
    }

    @Test
    void deleteByIdRemovesTheItem() {
        Timeline timeline = seedTimeline();

        repository.deleteById(timeline.getId());

        assertThat(repository.existsById(timeline.getId())).isFalse();
        assertThat(repository.findAll()).isEmpty();
    }
}
