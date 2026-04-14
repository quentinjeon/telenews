package com.telenews.application.article.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.common.DomainException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 어드민 큐레이션 워크플로우 UseCase
 * - 아티클 검토/편집/발행/반려/보류 관리
 * - contentType 필터 지원 (뉴스/공시 구분 큐레이션)
 */
@Service
class CurateArticleUseCase(
    private val articleRepository: ArticleRepository,
) {

    /**
     * 큐레이션 대기 아티클 목록 조회
     * @param contentType null이면 전체, 지정하면 해당 콘텐츠유형만
     */
    fun getCurationQueue(pageable: Pageable, contentType: ContentType? = null): Page<Article> {
        val statuses = listOf(
            ArticleStatus.DRAFT,
            ArticleStatus.SUMMARIZED,
            ArticleStatus.REVIEW_PENDING,
            ArticleStatus.IN_REVIEW,
            ArticleStatus.ON_HOLD,
        )
        return if (contentType != null) {
            articleRepository.findByStatusInAndContentType(statuses, contentType, pageable)
        } else {
            articleRepository.findByStatusIn(statuses, pageable)
        }
    }

    /**
     * 상태별 아티클 조회
     * @param contentType null이면 전체, 지정하면 해당 콘텐츠유형만
     */
    fun getByStatus(status: ArticleStatus, pageable: Pageable, contentType: ContentType? = null): Page<Article> =
        if (contentType != null) {
            articleRepository.findByStatusAndContentType(status, contentType, pageable)
        } else {
            articleRepository.findByStatus(status, pageable)
        }

    /**
     * 큐레이션 통계
     * @param contentType null이면 전체, 지정하면 해당 콘텐츠유형만
     */
    fun getCurationStats(contentType: ContentType? = null): CurationStats {
        return if (contentType != null) {
            CurationStats(
                draftCount = articleRepository.countByStatusAndContentType(ArticleStatus.DRAFT, contentType),
                summarizedCount = articleRepository.countByStatusAndContentType(ArticleStatus.SUMMARIZED, contentType),
                reviewPendingCount = articleRepository.countByStatusAndContentType(ArticleStatus.REVIEW_PENDING, contentType),
                inReviewCount = articleRepository.countByStatusAndContentType(ArticleStatus.IN_REVIEW, contentType),
                publishedCount = articleRepository.countByStatusAndContentType(ArticleStatus.PUBLISHED, contentType),
                autoPublishedCount = articleRepository.countByStatusAndContentType(ArticleStatus.AUTO_PUBLISHED, contentType),
                rejectedCount = articleRepository.countByStatusAndContentType(ArticleStatus.REJECTED, contentType),
                onHoldCount = articleRepository.countByStatusAndContentType(ArticleStatus.ON_HOLD, contentType),
            )
        } else {
            CurationStats(
                draftCount = articleRepository.countByStatus(ArticleStatus.DRAFT),
                summarizedCount = articleRepository.countByStatus(ArticleStatus.SUMMARIZED),
                reviewPendingCount = articleRepository.countByStatus(ArticleStatus.REVIEW_PENDING),
                inReviewCount = articleRepository.countByStatus(ArticleStatus.IN_REVIEW),
                publishedCount = articleRepository.countByStatus(ArticleStatus.PUBLISHED),
                autoPublishedCount = articleRepository.countByStatus(ArticleStatus.AUTO_PUBLISHED),
                rejectedCount = articleRepository.countByStatus(ArticleStatus.REJECTED),
                onHoldCount = articleRepository.countByStatus(ArticleStatus.ON_HOLD),
            )
        }
    }

    /**
     * 검토 시작
     */
    @Transactional
    fun startReview(articleId: Long, reviewer: String): Article {
        val article = findArticleOrThrow(articleId)
        val reviewed = article.startReview(reviewer)
        return articleRepository.save(reviewed)
    }

    /**
     * 아티클 발행
     */
    @Transactional
    fun publish(articleId: Long): Article {
        val article = findArticleOrThrow(articleId)
        val published = article.publish()
        return articleRepository.save(published)
    }

    /**
     * 일괄 발행
     */
    @Transactional
    fun batchPublish(articleIds: List<Long>): List<Article> {
        return articleIds.map { id ->
            val article = findArticleOrThrow(id)
            if (article.status.canPublish()) {
                articleRepository.save(article.publish())
            } else {
                article
            }
        }
    }

    /**
     * 반려
     */
    @Transactional
    fun reject(articleId: Long, reason: String, reviewer: String): Article {
        val article = findArticleOrThrow(articleId)
        val rejected = article.reject(reason, reviewer)
        return articleRepository.save(rejected)
    }

    /**
     * 보류
     */
    @Transactional
    fun putOnHold(articleId: Long, note: String?): Article {
        val article = findArticleOrThrow(articleId)
        val onHold = article.putOnHold(note)
        return articleRepository.save(onHold)
    }

    /**
     * 아티클 편집 (제목/요약/카테고리)
     */
    @Transactional
    fun editArticle(articleId: Long, title: String?, summary: String?, category: String?): Article {
        val article = findArticleOrThrow(articleId)
        val edited = article.editContent(
            title = title,
            summary = summary,
            category = category?.let { ArticleCategory.fromString(it) },
        )
        return articleRepository.save(edited)
    }

    /**
     * 편집자 노트 업데이트
     */
    @Transactional
    fun updateEditorNote(articleId: Long, note: String): Article {
        val article = findArticleOrThrow(articleId)
        val updated = article.updateEditorNote(note)
        return articleRepository.save(updated)
    }

    private fun findArticleOrThrow(articleId: Long): Article =
        articleRepository.findById(articleId)
            ?: throw DomainException.ArticleNotFound(articleId)
}

/**
 * 큐레이션 통계 DTO
 */
data class CurationStats(
    val draftCount: Long,
    val summarizedCount: Long,
    val reviewPendingCount: Long,
    val inReviewCount: Long,
    val publishedCount: Long,
    val autoPublishedCount: Long = 0,
    val rejectedCount: Long,
    val onHoldCount: Long,
) {
    val totalPending: Long get() = summarizedCount + reviewPendingCount + inReviewCount + onHoldCount
    val totalProcessed: Long get() = publishedCount + autoPublishedCount + rejectedCount
}
