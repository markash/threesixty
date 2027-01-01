package com.github.markash.threesixty.assessment.model;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnore;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@DynamoDbBean
public class Milestone extends Activity {

    private LocalDateTime dueDateTime;

    public Milestone() {
        super(ActivityTypes.MILESTONE);
    }

    public Milestone(final String dueDateTime) {
        super(ActivityTypes.MILESTONE);
        
        if (dueDateTime != null && dueDateTime.contains("T")) {
            this.dueDateTime = LocalDateTime.parse(dueDateTime);
        } else {
            this.dueDateTime = LocalDate.parse(dueDateTime).atStartOfDay();
        }
    }

    public LocalDateTime getDueDateTime() { return dueDateTime; }
    public void setDueDateTime(LocalDateTime dueDateTime) { this.dueDateTime = dueDateTime; }

    /** Convenience setter: the milestone is due at the start of the given day. */
    public void setDueDate(LocalDate dueDate) { this.dueDateTime = dueDate.atStartOfDay(); }

    @DynamoDbIgnore
    @Override
    public List<LocalDateTime> getTimelineDates() {
        return dueDateTime != null ? List.of(dueDateTime) : new ArrayList<>();
    }
}
