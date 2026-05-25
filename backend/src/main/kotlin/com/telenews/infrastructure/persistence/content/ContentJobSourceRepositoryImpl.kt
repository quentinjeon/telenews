package com.telenews.infrastructure.persistence.content

import com.telenews.domain.content.ContentJobSource
import com.telenews.domain.content.ContentJobSourceRepository
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class ContentJobSourceRepositoryImpl(
    private val jpaRepository: ContentJobSourceJpaRepository,
) : ContentJobSourceRepository {
    override fun saveAll(sources: List<ContentJobSource>): List<ContentJobSource> =
        jpaRepository
            .saveAll(sources.map { ContentJobSourceEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun findByJobId(jobId: Long): List<ContentJobSource> =
        jpaRepository.findByJobIdOrderByPriorityRankAsc(jobId).map { it.toDomain() }

    @Transactional
    override fun deleteByJobId(jobId: Long) = jpaRepository.deleteByJobId(jobId)
}
