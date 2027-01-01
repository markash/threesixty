package com.github.markash.threesixty.assessment.model;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnore;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An activity on a {@link Timeline}. Activities are stored inside the timeline item, not in a table of
 * their own; {@link ActivityListConverter} uses {@link #getType()} to restore the concrete subclass.
 *
 * @author Mark P Ashworth
 */
@DynamoDbBean
public class Activity {

    private String id;
    private ActivityTypes type;
    private boolean active = true;

    public Activity() { }

    public Activity(final ActivityTypes type) {
        this.type = type;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public ActivityTypes getType() { return type; }
    public void setType(ActivityTypes type) { this.type = type; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @DynamoDbIgnore
    public List<LocalDateTime> getTimelineDates() { return new ArrayList<>(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Activity other = (Activity) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Activity{id=" + id + ", type=" + type + "}";
    }
}
