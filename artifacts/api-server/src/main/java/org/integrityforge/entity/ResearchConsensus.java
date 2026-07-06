package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "research_consensus")
public class ResearchConsensus extends PanacheEntity {
    @Column(name = "clerk_id")
    public String clerkId;

    @Column(name = "project_name", nullable = false)
    public String projectName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "papers", nullable = false)
    public Object papers;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "analysis", nullable = false)
    public Object analysis;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
