package com.github.markash.threesixty.persistence;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DynamoDB connection settings.
 *
 * @param region      AWS region, e.g. {@code eu-west-1}. Blank means the SDK default region chain
 *                    (AWS_REGION environment variable, profile file, instance metadata).
 * @param endpoint    Endpoint override, e.g. {@code http://localhost:8000} for DynamoDB Local.
 *                    Blank means the regional AWS endpoint.
 * @param tablePrefix Prefix applied to every table name so environments can share an account,
 *                    e.g. {@code dev-} gives {@code dev-Timeline}. Blank means no prefix.
 */
@ConfigurationProperties(prefix = "threesixty.dynamodb")
public record DynamoDbProperties(String region, String endpoint, String tablePrefix) {

    public String tableName(final String baseName) {
        return (tablePrefix == null ? "" : tablePrefix.trim()) + baseName;
    }
}
