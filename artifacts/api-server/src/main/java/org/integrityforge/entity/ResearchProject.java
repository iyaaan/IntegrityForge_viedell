package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "research_projects")
public class ResearchProject extends PanacheEntity {
    @Column(name = "clerk_id")
    public String clerkId;

    @Column(name = "project_name", nullable = false)
    public String projectName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "papers", nullable = false)
    public Object papers;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shared_knowledge", nullable = false)
    public Object sharedKnowledge;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "analyses", nullable = false)
    public Object analyses;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "analysis_versions", nullable = false)
    public Object analysisVersions;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "diagnostics", nullable = false)
    public Object diagnostics;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
