package com.github.markash.threesixty.country.domain;

import com.github.markash.threesixty.persistence.DynamoDbProperties;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

import java.util.List;
import java.util.Optional;

/**
 * DynamoDB access for {@link Country} items. Table: {@code <prefix>Country}, partition key
 * {@code iso316612LetterCode}.
 */
@Repository
public class CountryRepository {

    private static final TableSchema<Country> SCHEMA = TableSchema.fromBean(Country.class);

    private final DynamoDbTable<Country> table;

    public CountryRepository(final DynamoDbEnhancedClient client, final DynamoDbProperties properties) {
        this.table = client.table(properties.tableName(Country.TABLE), SCHEMA);
    }

    public Country save(final Country country) {
        table.putItem(country);
        return country;
    }

    public Optional<Country> findById(final String iso2Code) {
        return Optional.ofNullable(table.getItem(Key.builder().partitionValue(iso2Code).build()));
    }

    /** Full table scan; the country table holds roughly 250 items. */
    public List<Country> findAll() {
        return table.scan().items().stream().toList();
    }

    /** For DynamoDB Local and tests; real environments are provisioned by work plan task 1.5. */
    public void createTable() {
        table.createTable();
    }

    public void deleteTable() {
        table.deleteTable();
    }
}
