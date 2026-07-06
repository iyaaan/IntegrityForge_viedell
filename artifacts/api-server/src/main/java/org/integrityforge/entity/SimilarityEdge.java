package org.integrityforge.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "similarity_edges")
public class SimilarityEdge extends PanacheEntity {
    @Column(name = "source_submission_id", nullable = false)
    public Integer sourceSubmissionId;

    @Column(name = "target_submission_id", nullable = false)
    public Integer targetSubmissionId;

    @Column(name = "similarity_score", nullable = false)
    public Float similarityScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();
}
