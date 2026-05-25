package com.telenews.application.feed.usecase

import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleViewHistory
import com.telenews.domain.article.ArticleViewHistoryRepository
import com.telenews.domain.article.ViewReferrer
import com.telenews.domain.article.ViewerType
import com.telenews.domain.common.DomainException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 기사 열람 기록 UseCase
 * - 기사 열람 시 article_view_history UPSERT + articles.view_count 증가
 */
@Service
class RecordArticleViewUseCase(
    private val articleRepository: ArticleRepository,
    private val viewHistoryRepository: ArticleViewHistoryRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 열람 기록
     * @param articleId 기사 ID
     * @param viewerId 열람자 식별자 (sessionId 또는 userId)
     * @param viewerType 열람자 유형
     * @param referrer 유입 경로
     * @return 열람 결과
     */
    @Transactional
    fun record(
        articleId: Long,
        viewerId: String,
        viewerType: ViewerType = ViewerType.ANONYMOUS,
        referrer: ViewReferrer? = null,
    ): ArticleViewResult {
        val article =
            articleRepository.findById(articleId)
                ?: throw DomainException.ArticleNotFound(articleId)

        val existing = viewHistoryRepository.findByArticleIdAndViewerId(articleId, viewerId)
        val isFirstView: Boolean

        if (existing == null) {
            viewHistoryRepository.save(
                ArticleViewHistory(
                    articleId = articleId,
                    viewerId = viewerId,
                    viewerType = viewerType,
                    viewCount = 1,
                    referrer = referrer,
                ),
            )
            isFirstView = true
        } else {
            viewHistoryRepository.save(existing.incrementView())
            isFirstView = false
        }

        // articles.view_count 증가
        val updatedArticle = articleRepository.save(article.incrementViewCount())

        log.debug("열람 기록: articleId={}, viewerId={}, isFirst={}", articleId, viewerId, isFirstView)

        return ArticleViewResult(
            articleId = articleId,
            viewCount = updatedArticle.viewCount,
            isFirstView = isFirstView,
        )
    }
}

data class ArticleViewResult(
    val articleId: Long,
    val viewCount: Int,
    val isFirstView: Boolean,
)
