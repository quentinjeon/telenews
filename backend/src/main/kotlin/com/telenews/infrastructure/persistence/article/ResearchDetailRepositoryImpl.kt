package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ResearchDetail
import com.telenews.domain.article.ResearchDetailRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * ResearchDetailRepository 포트의 JPA 구현체
 */
@Component
class ResearchDetailRepositoryImpl(
    private val jpaRepository: ResearchDetailJpaRepository,
) : ResearchDetailRepository {

    override fun findByArticleId(articleId: Long): ResearchDetail? =
        jpaRepository.findByIdOrNull(articleId)?.toDomain()

    override fun save(detail: ResearchDetail): ResearchDetail {
        val entity = ResearchDetailEntity.fromDomain(detail)
        return jpaRepository.save(entity).toDomain()
    }

    override fun deleteByArticleId(articleId: Long) =
        jpaRepository.deleteByArticleId(articleId)
}
