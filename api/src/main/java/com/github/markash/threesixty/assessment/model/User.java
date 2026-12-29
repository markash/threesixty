package com.github.markash.threesixty.assessment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * Audit actor stored in the created_by / last_modified_by columns of Timeline and Activity.
 * The primary key column is USER_NAME; the field is named id so that Hibernate's default
 * field-access strategy can resolve it without additional @AccessType configuration.
 */
@Entity(name = "user_detail")
public class User {

    @Id
    @Column(name = "user_name")
    private String id;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }
}
