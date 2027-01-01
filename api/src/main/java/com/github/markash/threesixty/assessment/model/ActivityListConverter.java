package com.github.markash.threesixty.assessment.model;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.List;
import java.util.Map;

/**
 * Stores {@code List<Activity>} as a DynamoDB list of maps and restores the concrete subclass of each
 * element from its {@code type} attribute. The Enhanced Client's bean mapper cannot do this on its own
 * because it always instantiates the declared element type.
 */
public class ActivityListConverter implements AttributeConverter<List<Activity>> {

    private static final String TYPE_ATTRIBUTE = "type";

    private static final Map<ActivityTypes, TableSchema<? extends Activity>> SCHEMAS = Map.of(
            ActivityTypes.MILESTONE, TableSchema.fromBean(Milestone.class));

    private static final TableSchema<Activity> DEFAULT_SCHEMA = TableSchema.fromBean(Activity.class);

    @Override
    public AttributeValue transformFrom(final List<Activity> activities) {
        return AttributeValue.fromL(activities.stream()
                .map(activity -> AttributeValue.fromM(toMap(activity)))
                .toList());
    }

    @Override
    public List<Activity> transformTo(final AttributeValue value) {
        if (value.l() == null) {
            return List.of();
        }
        return value.l().stream()
                .map(element -> fromMap(element.m()))
                .toList();
    }

    @Override
    public EnhancedType<List<Activity>> type() {
        return EnhancedType.listOf(Activity.class);
    }

    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.L;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, AttributeValue> toMap(final Activity activity) {
        TableSchema<Activity> schema = (TableSchema<Activity>) schemaFor(activity.getType());
        return schema.itemToMap(activity, true);
    }

    private static Activity fromMap(final Map<String, AttributeValue> map) {
        AttributeValue type = map.get(TYPE_ATTRIBUTE);
        ActivityTypes activityType = type != null && type.s() != null ? ActivityTypes.valueOf(type.s()) : null;
        return schemaFor(activityType).mapToItem(map);
    }

    private static TableSchema<? extends Activity> schemaFor(final ActivityTypes type) {
        return type == null ? DEFAULT_SCHEMA : SCHEMAS.getOrDefault(type, DEFAULT_SCHEMA);
    }
}
