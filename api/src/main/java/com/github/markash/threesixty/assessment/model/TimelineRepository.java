package com.github.markash.threesixty.assessment.model;

import com.github.markash.threesixty.assessment.audit.SecurityContextAuditor;
import com.github.markash.threesixty.persistence.DynamoDbProperties;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.CreateTableEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.EnhancedGlobalSecondaryIndex;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * DynamoDB access for {@link Timeline} items. Table: {@code <prefix>Timeline}, partition key {@code id},
 * global secondary index {@code name-index} on {@code name}.
 */
@Repository
public class TimelineRepository {

    private static final TableSchema<Timeline> SCHEMA = TableSchema.fromBean(Timeline.class);
    private static final String SYSTEM_AUDITOR = "system";

    private final DynamoDbTable<Timeline> table;
    private final DynamoDbIndex<Timeline> nameIndex;
    private final SecurityContextAuditor auditor;

    public TimelineRepository(
            final DynamoDbEnhancedClient client,
            final DynamoDbProperties properties,
            final SecurityContextAuditor auditor) {
        this.table = client.table(properties.tableName(Timeline.TABLE), SCHEMA);
        this.nameIndex = table.index(Timeline.NAME_INDEX);
        this.auditor = auditor;
    }

    public Timeline save(final Timeline timeline) {
        if (timeline.getId() == null) {
            timeline.setId(UUID.randomUUID().toString());
        }
        timeline.audit(auditor.getCurrentAuditor().orElse(SYSTEM_AUDITOR), Instant.now());
        table.putItem(timeline);
        return timeline;
    }

    public Optional<Timeline> findById(final String id) {
        return Optional.ofNullable(table.getItem(Key.builder().partitionValue(id).build()));
    }

    public boolean existsById(final String id) {
        return findById(id).isPresent();
    }

    /**
     * Timeline names are meant to be unique, but a DynamoDB index does not enforce that;
     * if several items share the name the first one found is returned.
     */
    public Optional<Timeline> findByName(final String name) {
        return nameIndex.query(QueryConditional.keyEqualTo(Key.builder().partitionValue(name).build()))
                .stream()
                .flatMap(page -> page.items().stream())
                .findFirst()
                .flatMap(projected -> findById(projected.getId()));
    }

    /** Full table scan. Only suitable for small tables. */
    public List<Timeline> findAll() {
        return table.scan().items().stream().toList();
    }

    public void deleteById(final String id) {
        table.deleteItem(Key.builder().partitionValue(id).build());
    }

    /**
     * Creates the table and its index with on-demand capacity. Intended for DynamoDB Local and tests;
     * real environments are provisioned by infrastructure code (work plan task 1.5).
     */
    public void createTable() {
        table.createTable(CreateTableEnhancedRequest.builder()
                .globalSecondaryIndices(EnhancedGlobalSecondaryIndex.builder()
                        .indexName(Timeline.NAME_INDEX)
                        .projection(Projection.builder().projectionType(ProjectionType.KEYS_ONLY).build())
                        .build())
                .build());
    }

    public void deleteTable() {
        table.deleteTable();
    }
}
