package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "disputes")
public class Dispute extends PanacheEntity {
    @Column(name = "submission_id", nullable = false)
    public Integer submissionId;

    @Column(name = "student_name", nullable = false)
    public String studentName;

    @Column(name = "rationale", nullable = false, columnDefinition = "TEXT")
    public String rationale;

    @Column(name = "status", nullable = false)
    public String status = "pending";

    @Column(name = "instructor_note", columnDefinition = "TEXT")
    public String instructorNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
