package com.github.markash.threesixty.persistence;

import com.amazonaws.services.dynamodbv2.local.embedded.DynamoDBEmbedded;
import com.amazonaws.services.dynamodbv2.local.shared.access.AmazonDynamoDBLocal;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

/**
 * Runs DynamoDB Local in-process and in memory, so repository tests need neither Docker nor AWS.
 */
public final class EmbeddedDynamoDb implements AutoCloseable {

    private final AmazonDynamoDBLocal server;
    private final DynamoDbEnhancedClient enhancedClient;

    public EmbeddedDynamoDb() {
        this.server = DynamoDBEmbedded.create();
        this.enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(server.dynamoDbClient())
                .build();
    }

    public DynamoDbEnhancedClient enhancedClient() {
        return enhancedClient;
    }

    public static DynamoDbProperties properties() {
        return new DynamoDbProperties("us-east-1", null, "test-");
    }

    @Override
    public void close() {
        server.shutdown();
    }
}
