package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "submissions")
public class Submission extends PanacheEntity {
    @Column(name = "clerk_id")
    public String clerkId;

    @Column(name = "assignment_id", nullable = false)
    public Integer assignmentId;

    @Column(name = "student_name", nullable = false)
    public String studentName;

    @Column(name = "student_email")
    public String studentEmail;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    public String content;

    @Column(name = "status", nullable = false)
    public String status = "pending";

    @Column(name = "ai_score", nullable = false)
    public Float aiScore = 0.0f;

    @Column(name = "plagiarism_score", nullable = false)
    public Float plagiarismScore = 0.0f;

    @Column(name = "word_count")
    public Integer wordCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "deleted_at")
    public OffsetDateTime deletedAt;

    @Column(name = "deleted_by")
    public String deletedBy;

    @Column(name = "grade")
    public String grade;

    @Column(name = "feedback", columnDefinition = "TEXT")
    public String feedback;
}
