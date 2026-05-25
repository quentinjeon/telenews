package com.telenews.infrastructure.persistence.content

import com.telenews.domain.content.ContentStatus
import com.telenews.domain.content.GeneratedContent
import com.telenews.domain.content.GeneratedContentRepository
import org.springframework.stereotype.Repository

@Repository
class GeneratedContentRepositoryImpl(
    private val jpaRepository: GeneratedContentJpaRepository,
) : GeneratedContentRepository {
    override fun save(content: GeneratedContent): GeneratedContent {
        val entity =
            if (content.id != null) {
                jpaRepository.findById(content.id).orElse(null)?.apply {
                    outputFormat = content.outputFormat.name
                    contentBody = content.contentBody
                    contentMeta = content.contentMeta
                    qualityScore = content.qualityScore
                    status = content.status.name
                    approvedBy = content.approvedBy
                    approvedAt = content.approvedAt
                    rejectionReason = content.rejectionReason
                    editedBody = content.editedBody
                    isEdited = content.isEdited
                    deletedAt = content.deletedAt
                    updatedAt = content.updatedAt
                } ?: GeneratedContentEntity.fromDomain(content)
            } else {
                GeneratedContentEntity.fromDomain(content)
            }
        return jpaRepository.save(entity).toDomain()
    }

    override fun findById(id: Long): GeneratedContent? = jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByJobId(jobId: Long): GeneratedContent? = jpaRepository.findByJobId(jobId)?.toDomain()

    override fun findAllActive(
        page: Int,
        size: Int,
        statusFilter: ContentStatus?,
    ): List<GeneratedContent> {
        val all =
            if (statusFilter != null) {
                jpaRepository.findAllActiveByStatus(statusFilter.name)
            } else {
                jpaRepository.findAllActive()
            }
        return all.drop(page * size).take(size).map { it.toDomain() }
    }

    override fun countAllActive(statusFilter: ContentStatus?): Long =
        if (statusFilter != null) {
            jpaRepository.countAllActiveByStatus(statusFilter.name)
        } else {
            jpaRepository.countAllActive()
        }
}
