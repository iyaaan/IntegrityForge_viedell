package org.integrityforge.entity;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "research_projects")
public class ResearchProject extends PanacheEntity {
    @Column(name = "clerk_id")
    public String clerkId;

    @Column(name = "project_name", nullable = false)
    public String projectName;

    // Stored as JSON text, serialized as raw JSON in REST responses
    @JsonRawValue
    @Column(name = "papers", nullable = false, columnDefinition = "TEXT")
    public String papers = "[]";

    @JsonRawValue
    @Column(name = "shared_knowledge", nullable = false, columnDefinition = "TEXT")
    public String sharedKnowledge = "{}";

    @JsonRawValue
    @Column(name = "analyses", nullable = false, columnDefinition = "TEXT")
    public String analyses = "[]";

    @JsonRawValue
    @Column(name = "analysis_versions", nullable = false, columnDefinition = "TEXT")
    public String analysisVersions = "[]";

    @JsonRawValue
    @Column(name = "diagnostics", nullable = false, columnDefinition = "TEXT")
    public String diagnostics = "{}";

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
