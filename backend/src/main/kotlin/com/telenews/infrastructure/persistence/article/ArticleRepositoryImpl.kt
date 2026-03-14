package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * ArticleRepository 포트의 JPA 구현체
 */
@Component
class ArticleRepositoryImpl(
    private val jpaRepository: ArticleJpaRepository,
) : ArticleRepository {

    override fun findById(id: Long): Article? =
        jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun findAllPublished(pageable: Pageable): Page<Article> =
        jpaRepository.findAllByStatus(ArticleStatus.PUBLISHED, pageable)
            .map { it.toDomain() }

    override fun findByCategory(category: ArticleCategory, pageable: Pageable): Page<Article> =
        jpaRepository.findAllByCategoryAndStatus(category, ArticleStatus.PUBLISHED, pageable)
            .map { it.toDomain() }

    override fun findByKeyword(keyword: String, pageable: Pageable): Page<Article> =
        jpaRepository.searchByKeyword(keyword, pageable)
            .map { it.toDomain() }

    override fun findByChannelId(channelId: Long, pageable: Pageable): Page<Article> =
        jpaRepository.findAllByChannelIdAndStatus(channelId, ArticleStatus.PUBLISHED, pageable)
            .map { it.toDomain() }

    override fun findBySourceType(sourceType: SourceType, pageable: Pageable): Page<Article> =
        jpaRepository.findAllBySourceType(sourceType, pageable)
            .map { it.toDomain() }

    override fun findByStatus(status: ArticleStatus, pageable: Pageable): Page<Article> =
        jpaRepository.findAllByStatus(status, pageable)
            .map { it.toDomain() }

    override fun findByStatusIn(statuses: List<ArticleStatus>, pageable: Pageable): Page<Article> =
        jpaRepository.findAllByStatusIn(statuses, pageable)
            .map { it.toDomain() }

    override fun findDrafts(): List<Article> =
        jpaRepository.findAllByStatus(ArticleStatus.DRAFT)
            .map { it.toDomain() }

    override fun findAllByStatusIn(statuses: List<ArticleStatus>): List<Article> =
        jpaRepository.findAllByStatusIn(statuses)
            .map { it.toDomain() }

    override fun save(article: Article): Article {
        val entity = ArticleEntity.fromDomain(article)
        return jpaRepository.save(entity).toDomain()
    }

    override fun saveAll(articles: List<Article>): List<Article> =
        jpaRepository.saveAll(articles.map { ArticleEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun deleteById(id: Long) =
        jpaRepository.deleteById(id)

    override fun existsByRawMessageId(rawMessageId: Long): Boolean =
        jpaRepository.existsByRawMessageId(rawMessageId)

    override fun existsByOriginalUrl(originalUrl: String): Boolean =
        jpaRepository.existsByOriginalUrl(originalUrl)

    override fun countByStatus(status: ArticleStatus): Long =
        jpaRepository.countByStatus(status)
}
