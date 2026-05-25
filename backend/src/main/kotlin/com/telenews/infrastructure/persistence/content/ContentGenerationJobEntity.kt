package com.telenews.infrastructure.persistence.content

import com.telenews.domain.content.*
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(name = "content_generation_jobs")
class ContentGenerationJobEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, length = 200)
    var title: String,
    @Column(name = "output_format", nullable = false, length = 30)
    var outputFormat: String,
    @Column(name = "selection_mode", nullable = false, length = 30)
    var selectionMode: String,
    @Column(name = "filter_content_type", length = 20)
    var filterContentType: String? = null,
    @Column(name = "filter_category", length = 30)
    var filterCategory: String? = null,
    @Column(name = "filter_min_score", columnDefinition = "DECIMAL(3,2)")
    var filterMinScore: Double? = 0.5,
    @Column(name = "filter_hours_ago")
    var filterHoursAgo: Int? = 24,
    @Column(name = "filter_n")
    var filterN: Int? = 5,
    @Column(nullable = false, length = 20)
    var status: String = "PENDING",
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "refined_context", columnDefinition = "JSON")
    var refinedContext: Map<String, Any>? = null,
    @Column(name = "error_message", columnDefinition = "TEXT")
    var errorMessage: String? = null,
    @Column(name = "retry_count", nullable = false)
    var retryCount: Int = 0,
    @Column(name = "created_by", nullable = false)
    var createdBy: Long,
    @Column(name = "deleted_at")
    var deletedAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): ContentGenerationJob =
        ContentGenerationJob(
            id = id,
            title = title,
            outputFormat = OutputFormat.fromString(outputFormat),
            selectionMode = SelectionMode.fromString(selectionMode),
            filterContentType = filterContentType,
            filterCategory = filterCategory,
            filterMinScore = filterMinScore,
            filterHoursAgo = filterHoursAgo,
            filterN = filterN,
            status = ContentJobStatus.fromString(status),
            refinedContext = refinedContext,
            errorMessage = errorMessage,
            retryCount = retryCount,
            createdBy = createdBy,
            deletedAt = deletedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(job: ContentGenerationJob): ContentGenerationJobEntity =
            ContentGenerationJobEntity(
                id = job.id,
                title = job.title,
                outputFormat = job.outputFormat.name,
                selectionMode = job.selectionMode.name,
                filterContentType = job.filterContentType,
                filterCategory = job.filterCategory,
                filterMinScore = job.filterMinScore,
                filterHoursAgo = job.filterHoursAgo,
                filterN = job.filterN,
                status = job.status.name,
                refinedContext = job.refinedContext,
                errorMessage = job.errorMessage,
                retryCount = job.retryCount,
                createdBy = job.createdBy,
                deletedAt = job.deletedAt,
                createdAt = job.createdAt,
                updatedAt = job.updatedAt,
            )
    }
}
