package com.telenews.infrastructure.persistence.content

import com.telenews.domain.content.*
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(name = "generated_contents")
class GeneratedContentEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "job_id", nullable = false)
    val jobId: Long,
    @Column(name = "output_format", nullable = false, length = 30)
    var outputFormat: String,
    @Column(name = "content_body", nullable = false, columnDefinition = "LONGTEXT")
    var contentBody: String,
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content_meta", columnDefinition = "JSON")
    var contentMeta: Map<String, Any>? = null,
    @Column(name = "quality_score", columnDefinition = "DECIMAL(3,2)")
    var qualityScore: Double? = null,
    @Column(nullable = false, length = 20)
    var status: String = "DRAFT",
    @Column(name = "approved_by")
    var approvedBy: Long? = null,
    @Column(name = "approved_at")
    var approvedAt: Instant? = null,
    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    var rejectionReason: String? = null,
    @Column(name = "edited_body", columnDefinition = "LONGTEXT")
    var editedBody: String? = null,
    @Column(name = "is_edited", nullable = false)
    var isEdited: Boolean = false,
    @Column(name = "deleted_at")
    var deletedAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): GeneratedContent =
        GeneratedContent(
            id = id,
            jobId = jobId,
            outputFormat = OutputFormat.fromString(outputFormat),
            contentBody = contentBody,
            contentMeta = contentMeta,
            qualityScore = qualityScore,
            status = ContentStatus.fromString(status),
            approvedBy = approvedBy,
            approvedAt = approvedAt,
            rejectionReason = rejectionReason,
            editedBody = editedBody,
            isEdited = isEdited,
            deletedAt = deletedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(content: GeneratedContent): GeneratedContentEntity =
            GeneratedContentEntity(
                id = content.id,
                jobId = content.jobId,
                outputFormat = content.outputFormat.name,
                contentBody = content.contentBody,
                contentMeta = content.contentMeta,
                qualityScore = content.qualityScore,
                status = content.status.name,
                approvedBy = content.approvedBy,
                approvedAt = content.approvedAt,
                rejectionReason = content.rejectionReason,
                editedBody = content.editedBody,
                isEdited = content.isEdited,
                deletedAt = content.deletedAt,
                createdAt = content.createdAt,
                updatedAt = content.updatedAt,
            )
    }
}
