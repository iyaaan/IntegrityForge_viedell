package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "templates")
public class Template extends PanacheEntity {
    @Column(name = "assignment_id", nullable = false)
    public Integer assignmentId;

    @Column(name = "filename", nullable = false)
    public String filename;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    public String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
