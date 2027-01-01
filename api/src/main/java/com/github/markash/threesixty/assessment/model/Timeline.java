package com.github.markash.threesixty.assessment.model;

import org.springframework.lang.NonNull;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A timeline for activities. Stored as one DynamoDB item; its activities are embedded in the item.
 *
 * @author Mark P Ashworth
 */
@DynamoDbBean
public class Timeline {

    public static final String TABLE = "Timeline";
    public static final String NAME_INDEX = "name-index";

    public static final String FIELD_ID = "id";
    public static final String FIELD_START = "start";
    public static final String FIELD_END = "end";
    public static final String FIELD_ACTIVE = "active";

    private String id;
    private String name;
    private LocalDate start;
    private LocalDate end;
    private final List<Activity> activities = new ArrayList<>();
    private boolean active = true;

    private String createdBy;
    private Instant createdDate;
    private String lastModifiedBy;
    private Instant lastModifiedDate;

    @DynamoDbPartitionKey
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    @DynamoDbSecondaryPartitionKey(indexNames = NAME_INDEX)
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDate getStart() { return start; }
    public void setStart(final LocalDate start) { this.start = start; }

    public LocalDate getEnd() { return end; }
    public void setEnd(final LocalDate end) { this.end = end; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public Instant getCreatedDate() { return createdDate; }
    public void setCreatedDate(Instant createdDate) { this.createdDate = createdDate; }

    public String getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(String lastModifiedBy) { this.lastModifiedBy = lastModifiedBy; }

    public Instant getLastModifiedDate() { return lastModifiedDate; }
    public void setLastModifiedDate(Instant lastModifiedDate) { this.lastModifiedDate = lastModifiedDate; }

    @NonNull
    @DynamoDbConvertedBy(ActivityListConverter.class)
    public List<Activity> getActivities() {
        return Collections.unmodifiableList(activities);
    }

    public void setActivities(List<Activity> activities) {
        this.activities.clear();
        if (activities != null) {
            this.activities.addAll(activities);
        }
    }

    public void addActivity(@NonNull final Activity activity) {
        if (activity.getId() == null) {
            activity.setId(UUID.randomUUID().toString());
        }
        activities.add(activity);
        adjustStart(activity.getTimelineDates());
        adjustEnd(activity.getTimelineDates());
    }

    /**
     * Records who changed the timeline and when. The creation fields are only set on the first save.
     */
    public void audit(final String auditor, final Instant now) {
        if (createdDate == null) {
            createdBy = auditor;
            createdDate = now;
        }
        lastModifiedBy = auditor;
        lastModifiedDate = now;
    }

    public void merge(final Timeline other) {
        setName(other.getName());
        setStart(other.getStart());
        setEnd(other.getEnd());
        List<String> otherIds = other.getActivities().stream().map(Activity::getId).toList();
        activities.removeIf(a -> !otherIds.contains(a.getId()));
    }

    private void adjustStart(final List<LocalDateTime> dates) {
        List<LocalDateTime> candidates = getStart() != null
                ? dates.stream().filter(d -> d.isBefore(getStart().atStartOfDay())).collect(Collectors.toList())
                : new ArrayList<>(dates);
        candidates.stream()
                .map(LocalDateTime::toLocalDate)
                .min(LocalDate::compareTo)
                .ifPresent(this::setStart);
    }

    private void adjustEnd(final List<LocalDateTime> dates) {
        List<LocalDateTime> candidates = getEnd() != null
                ? dates.stream().filter(d -> d.isAfter(getEnd().atStartOfDay())).collect(Collectors.toList())
                : new ArrayList<>(dates);
        candidates.stream()
                .map(LocalDateTime::toLocalDate)
                .max(LocalDate::compareTo)
                .ifPresent(this::setEnd);
    }

    @Override
    @NonNull
    public String toString() {
        return Optional.ofNullable(start).map(d -> d.format(DateTimeFormatter.ISO_DATE)).orElse("") +
                " - " +
                Optional.ofNullable(end).map(d -> d.format(DateTimeFormatter.ISO_DATE)).orElse("");
    }
}
