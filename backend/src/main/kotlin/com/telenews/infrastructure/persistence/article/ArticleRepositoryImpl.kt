package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * ArticleRepository 포트의 JPA 구현체
 * - 통합 콘텐츠 모델: PUBLISHED + AUTO_PUBLISHED 모두 공개 노출
 */
@Component
class ArticleRepositoryImpl(
    private val jpaRepository: ArticleJpaRepository,
) : ArticleRepository {
    companion object {
        /** 사용자 피드에 노출되는 상태 목록 */
        val PUBLISHED_STATUSES = listOf(ArticleStatus.PUBLISHED, ArticleStatus.AUTO_PUBLISHED)
    }

    override fun findById(id: Long): Article? = jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun findAllPublished(pageable: Pageable): Page<Article> =
        jpaRepository
            .findAllByStatusIn(PUBLISHED_STATUSES, pageable)
            .map { it.toDomain() }

    override fun findByCategory(
        category: ArticleCategory,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByCategoryAndStatusIn(category, PUBLISHED_STATUSES, pageable)
            .map { it.toDomain() }

    override fun findByKeyword(
        keyword: String,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .searchByKeywordAndStatuses(keyword, PUBLISHED_STATUSES, pageable)
            .map { it.toDomain() }

    override fun findByChannelId(
        channelId: Long,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByChannelIdAndStatus(channelId, ArticleStatus.PUBLISHED, pageable)
            .map { it.toDomain() }

    override fun findBySourceType(
        sourceType: SourceType,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllBySourceType(sourceType, pageable)
            .map { it.toDomain() }

    override fun findByStatus(
        status: ArticleStatus,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByStatus(status, pageable)
            .map { it.toDomain() }

    override fun findByStatusIn(
        statuses: List<ArticleStatus>,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByStatusIn(statuses, pageable)
            .map { it.toDomain() }

    override fun findByStatusInAndContentType(
        statuses: List<ArticleStatus>,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByStatusInAndContentType(statuses, contentType, pageable)
            .map { it.toDomain() }

    override fun findByStatusAndContentType(
        status: ArticleStatus,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByStatusAndContentType(status, contentType, pageable)
            .map { it.toDomain() }

    override fun findDrafts(): List<Article> =
        jpaRepository
            .findAllByStatus(ArticleStatus.DRAFT)
            .map { it.toDomain() }

    override fun findDraftsBySourceType(
        sourceType: SourceType,
        limit: Int,
    ): List<Article> =
        jpaRepository
            .findByStatusAndSourceType(ArticleStatus.DRAFT, sourceType, limit)
            .map { it.toDomain() }

    override fun findAllByStatusIn(statuses: List<ArticleStatus>): List<Article> =
        jpaRepository
            .findAllByStatusIn(statuses)
            .map { it.toDomain() }

    override fun save(article: Article): Article {
        val entity = ArticleEntity.fromDomain(article)
        return jpaRepository.save(entity).toDomain()
    }

    override fun saveAll(articles: List<Article>): List<Article> =
        jpaRepository
            .saveAll(articles.map { ArticleEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun deleteById(id: Long) = jpaRepository.deleteById(id)

    override fun existsByRawMessageId(rawMessageId: Long): Boolean = jpaRepository.existsByRawMessageId(rawMessageId)

    override fun existsByOriginalUrl(originalUrl: String): Boolean = jpaRepository.existsByOriginalUrl(originalUrl)

    override fun existsByContentHash(contentHash: String): Boolean = jpaRepository.existsByContentHash(contentHash)

    override fun countByStatus(status: ArticleStatus): Long = jpaRepository.countByStatus(status)

    // === 통합 콘텐츠 모델: contentType 기반 조회 ===

    override fun findAllPublishedByContentType(
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByStatusInAndContentType(PUBLISHED_STATUSES, contentType, pageable)
            .map { it.toDomain() }

    override fun findByCategoryAndContentType(
        category: ArticleCategory,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByCategoryAndContentTypeAndStatusIn(
                category,
                contentType,
                PUBLISHED_STATUSES,
                pageable,
            ).map { it.toDomain() }

    override fun findByKeywordAndContentType(
        keyword: String,
        contentType: ContentType?,
        pageable: Pageable,
    ): Page<Article> =
        if (contentType != null) {
            jpaRepository
                .searchByKeywordAndContentType(keyword, contentType, PUBLISHED_STATUSES, pageable)
                .map { it.toDomain() }
        } else {
            jpaRepository
                .searchByKeywordAndStatuses(keyword, PUBLISHED_STATUSES, pageable)
                .map { it.toDomain() }
        }

    override fun countByContentType(contentType: ContentType): Long = jpaRepository.countByContentType(contentType)

    override fun countByStatusAndContentType(
        status: ArticleStatus,
        contentType: ContentType,
    ): Long = jpaRepository.countByStatusAndContentType(status, contentType)

    // === 종목 차트 × 뉴스 분석 ===

    override fun findByStockCodeAndDate(
        stockCode: String,
        date: java.time.LocalDate,
        contentType: ContentType?,
        statuses: List<ArticleStatus>,
        minRelevance: Double,
    ): List<Article> =
        if (contentType != null) {
            jpaRepository
                .findByStockCodeAndDateAndContentType(stockCode, date, contentType, statuses, minRelevance)
                .map { it.toDomain() }
        } else {
            jpaRepository
                .findByStockCodeAndDate(stockCode, date, statuses, minRelevance)
                .map { it.toDomain() }
        }

    // === 콘텐츠 생성 소스 후보 조회 ===

    override fun findForContentGeneration(
        contentType: ContentType?,
        category: ArticleCategory?,
        minImportanceScore: Double,
        hoursAgo: Int,
        limit: Int,
        statuses: List<ArticleStatus>,
    ): List<Article> {
        val cutoffAt =
            java.time.Instant
                .now()
                .minus(hoursAgo.toLong(), java.time.temporal.ChronoUnit.HOURS)
        return jpaRepository
            .findForContentGeneration(
                contentType = contentType,
                category = category,
                minImportanceScore = minImportanceScore,
                cutoffAt = cutoffAt,
                statuses = statuses,
            ).take(limit)
            .map { it.toDomain() }
    }

    override fun findByIds(ids: List<Long>): List<Article> = jpaRepository.findAllById(ids).map { it.toDomain() }

    // === 자동 발행 대상 조회 ===

    override fun findSummarizedNewsOutletArticles(limit: Int): List<Article> =
        jpaRepository.findSummarizedNewsOutletArticles(limit).map { it.toDomain() }

    // === 랭킹 정렬 (feed_score 내림차순) ===

    override fun findAllPublishedRanked(pageable: Pageable): Page<Article> =
        jpaRepository
            .findAllByStatusIn(PUBLISHED_STATUSES, pageable)
            .map { it.toDomain() }

    override fun findByCategoryRanked(
        category: ArticleCategory,
        pageable: Pageable,
    ): Page<Article> =
        jpaRepository
            .findAllByCategoryAndStatusIn(category, PUBLISHED_STATUSES, pageable)
            .map { it.toDomain() }

    // === 피드 통계 ===

    override fun findMaxViewCount(): Int = jpaRepository.findMaxViewCount(PUBLISHED_STATUSES)

    override fun findTopByViewCount(limit: Int): List<Article> =
        jpaRepository.findTopByViewCount(PUBLISHED_STATUSES, limit).map { it.toDomain() }

    // === 하이브리드 분류 (Phase 4.9) ===

    override fun findPendingHybridClassificationIds(limit: Int): List<Long> = jpaRepository.findPendingHybridClassificationIds(limit)

    override fun findAllReclassifyTargetIds(): List<Long> = jpaRepository.findAllReclassifyTargetIds()
}
