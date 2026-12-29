package com.github.markash.threesixty.assessment.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.AbstractPersistable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.lang.NonNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A timeline for activities.
 * @author Mark P Ashworth
 */
@Entity
@EntityListeners(AuditingEntityListener.class)
public class Timeline extends AbstractPersistable<Long> {

    public static final String FIELD_ID = "id";
    public static final String FIELD_START = "start";
    public static final String FIELD_END = "end";
    public static final String FIELD_ACTIVE = "active";

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "start_date")
    private LocalDate start;

    @Column(name = "end_date")
    private LocalDate end;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "TIMELINE_ID")
    private final List<Activity> activities = new ArrayList<>();

    private boolean active = true;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @CreatedDate
    @Column(name = "created_date", updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedBy
    @Column(name = "last_modified_by")
    private String lastModifiedBy;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDate getStart() { return start; }
    public void setStart(final LocalDate start) { this.start = start; }

    public LocalDate getEnd() { return end; }
    public void setEnd(final LocalDate end) { this.end = end; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Optional<String> getCreatedBy() { return Optional.ofNullable(createdBy); }
    public Optional<LocalDateTime> getCreatedDate() { return Optional.ofNullable(createdDate); }
    public Optional<String> getLastModifiedBy() { return Optional.ofNullable(lastModifiedBy); }
    public Optional<LocalDateTime> getLastModifiedDate() { return Optional.ofNullable(lastModifiedDate); }

    @NonNull
    public List<Activity> getActivities() {
        return Collections.unmodifiableList(activities);
    }

    public void setActivities(List<Activity> activities) {
        this.activities.clear();
        this.activities.addAll(activities);
    }

    public void addActivity(@NonNull final Activity activity) {
        activities.add(activity);
        adjustStart(activity.getTimelineDates());
        adjustEnd(activity.getTimelineDates());
    }

    /**
     * Merge two timelines into a single timeline, where the start is the lesser of both start dates, and the end date
     * is the greater of the end dates.
     *
     * @param other The other timeline to merge from
     */
    public void merge(final Timeline other) {

        if (other.getName() != null) {
            setName(other.getName());
        }
        if (other.getStart() != null && other.getStart().isBefore(this.getStart())) {
            setStart(other.getStart());
        }
        if (other.getEnd() != null && other.getEnd().isAfter(this.getEnd())) {
            setEnd(other.getEnd());
        }
        other.getActivities().forEach(this::addActivity);

//        List<Long> otherIds = other.getActivities().stream().map(Activity::getId).toList();
//        activities.removeIf(a -> !otherIds.contains(a.getId()));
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
                .min(Collections.reverseOrder(LocalDate::compareTo))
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
