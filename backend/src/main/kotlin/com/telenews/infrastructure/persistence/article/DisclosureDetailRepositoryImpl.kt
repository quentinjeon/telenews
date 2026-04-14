package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * DisclosureDetailRepository 포트의 JPA 구현체
 */
@Component
class DisclosureDetailRepositoryImpl(
    private val jpaRepository: DisclosureDetailJpaRepository,
) : DisclosureDetailRepository {

    override fun findByArticleId(articleId: Long): DisclosureDetail? =
        jpaRepository.findByIdOrNull(articleId)?.toDomain()

    override fun findByDartRceptNo(dartRceptNo: String): DisclosureDetail? =
        jpaRepository.findByDartRceptNo(dartRceptNo)?.toDomain()

    override fun save(detail: DisclosureDetail): DisclosureDetail {
        val entity = DisclosureDetailEntity.fromDomain(detail)
        return jpaRepository.save(entity).toDomain()
    }

    override fun existsByDartRceptNo(dartRceptNo: String): Boolean =
        jpaRepository.existsByDartRceptNo(dartRceptNo)

    override fun deleteByArticleId(articleId: Long) =
        jpaRepository.deleteByArticleId(articleId)
}
