package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "assignments")
public class Assignment extends PanacheEntity {
    @Column(name = "title", nullable = false)
    public String title;

    @Column(name = "course_id", nullable = false)
    public String courseId;

    @Column(name = "course_name", nullable = false)
    public String courseName;

    @Column(name = "due_date")
    public String dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
