package com.github.markash.threesixty.assessment.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.AbstractPersistable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author Mark P Ashworth
 */
@Entity
@EntityListeners(AuditingEntityListener.class)
@Inheritance(strategy = InheritanceType.JOINED)
public class Activity extends AbstractPersistable<Long> {

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type")
    private ActivityTypes type;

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

    public Activity() { }

    public Activity(final ActivityTypes type) {
        this.type = type;
    }

    public ActivityTypes getType() { return type; }
    public void setType(ActivityTypes type) { this.type = type; }

    @Transient
    public List<LocalDateTime> getTimelineDates() { return new ArrayList<>(); }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Optional<String> getCreatedBy() { return Optional.ofNullable(createdBy); }
    public Optional<LocalDateTime> getCreatedDate() { return Optional.ofNullable(createdDate); }
    public Optional<String> getLastModifiedBy() { return Optional.ofNullable(lastModifiedBy); }
    public Optional<LocalDateTime> getLastModifiedDate() { return Optional.ofNullable(lastModifiedDate); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode());
    }

    @Override
    public String toString() {
        return "Activity{type=" + type + "}";
    }
}
