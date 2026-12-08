package com.techmas.goal_tracker.goal;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.persistence.*;

import java.time.Instant;

// A Goal is now a table. Each field is a column; each Goal is a row.

// @Entity:            "this class is a table". JPA creates a GOAL table for it.
// @JsonPropertyOrder: the order the fields appear in when a goal is sent as JSON.
@Entity
@JsonPropertyOrder({"id", "title", "why", "createdAt"})
public class Goal {

    // @Id:             this field is the primary key.
    // @GeneratedValue: the database picks the number (1, 2, 3...) when the
    //                  row is saved. Until then, id is empty (null).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @Column sets rules the DATABASE enforces on this column:
    // nullable = false → a row can't be saved without a title.
    // length = 100     → the column holds at most 100 characters.
    @Column(nullable = false, length = 100)
    private String title;

    // No "nullable = false" here, so the why is still optional.
    @Column(length = 500)
    private String why;

    // When the goal was created. Instant is an exact moment in time.
    // Instant.now() fills it in the moment a new Goal is made.
    // updatable = false → once saved, this column never changes.
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    // JPA needs an empty constructor. When it loads a row, it makes an
    // empty Goal first and then fills in the fields.
    // "protected" keeps the rest of our code from using it by accident.
    protected Goal() {}

    // The constructor OUR code uses. No id: the database picks it now.
    public Goal(String title, String why) {
        this.title = title;
        this.why = why;
    }

    // The getters. Spring still builds the JSON from these.
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getWhy() { return why; }
    public Instant getCreatedAt() { return createdAt; }

    // The setters. Still no setId, and no setCreatedAt either:
    // neither of those should ever change.
    public void setTitle(String title) { this.title = title; }
    public void setWhy(String why) { this.why = why; }
}
