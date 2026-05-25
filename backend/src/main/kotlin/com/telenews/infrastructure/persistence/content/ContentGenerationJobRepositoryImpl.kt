package com.telenews.infrastructure.persistence.content

import com.telenews.domain.content.ContentGenerationJob
import com.telenews.domain.content.ContentGenerationJobRepository
import org.springframework.stereotype.Repository

@Repository
class ContentGenerationJobRepositoryImpl(
    private val jpaRepository: ContentGenerationJobJpaRepository,
) : ContentGenerationJobRepository {
    override fun save(job: ContentGenerationJob): ContentGenerationJob {
        val entity =
            if (job.id != null) {
                jpaRepository.findById(job.id).orElse(null)?.apply {
                    title = job.title
                    outputFormat = job.outputFormat.name
                    selectionMode = job.selectionMode.name
                    filterContentType = job.filterContentType
                    filterCategory = job.filterCategory
                    filterMinScore = job.filterMinScore
                    filterHoursAgo = job.filterHoursAgo
                    filterN = job.filterN
                    status = job.status.name
                    refinedContext = job.refinedContext
                    errorMessage = job.errorMessage
                    retryCount = job.retryCount
                    deletedAt = job.deletedAt
                    updatedAt = job.updatedAt
                } ?: ContentGenerationJobEntity.fromDomain(job)
            } else {
                ContentGenerationJobEntity.fromDomain(job)
            }
        return jpaRepository.save(entity).toDomain()
    }

    override fun findById(id: Long): ContentGenerationJob? = jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findAllActive(
        page: Int,
        size: Int,
    ): List<ContentGenerationJob> =
        jpaRepository
            .findAllActive()
            .drop(page * size)
            .take(size)
            .map { it.toDomain() }

    override fun countAllActive(): Long = jpaRepository.countAllActive()

    override fun findRunningJobs(): List<ContentGenerationJob> = jpaRepository.findRunningJobs().map { it.toDomain() }

    override fun existsRunningJob(): Boolean = jpaRepository.existsRunningJob()
}
