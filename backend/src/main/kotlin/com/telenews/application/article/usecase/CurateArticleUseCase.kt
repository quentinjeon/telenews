package com.telenews.application.article.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.common.DomainException
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

/**
 * 어드민 큐레이션 워크플로우 UseCase
 * - 아티클 검토/편집/발행/반려/보류 관리
 * - contentType 필터 지원 (뉴스/공시 구분 큐레이션)
 */
@Service
class CurateArticleUseCase(
    private val articleRepository: ArticleRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 대량 발행용 트랜잭션 템플릿 (페이지마다 별도 commit)
     * - 페이지당 별도 트랜잭션으로 1) 락 점유 시간 단축 2) 부분 성공 보존 3) 메모리 부담 감소
     */
    private val pageTxTemplate =
        TransactionTemplate(transactionManager).apply {
            propagationBehavior = org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW
            timeout = 60 // 페이지당 최대 60초
        }

    /**
     * 큐레이션 대기 아티클 목록 조회
     * @param contentType null이면 전체, 지정하면 해당 콘텐츠유형만
     */
    fun getCurationQueue(
        pageable: Pageable,
        contentType: ContentType? = null,
    ): Page<Article> {
        val statuses =
            listOf(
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
    fun getByStatus(
        status: ArticleStatus,
        pageable: Pageable,
        contentType: ContentType? = null,
    ): Page<Article> =
        if (contentType != null) {
            articleRepository.findByStatusAndContentType(status, contentType, pageable)
        } else {
            articleRepository.findByStatus(status, pageable)
        }

    /**
     * 큐레이션 통계
     * @param contentType null이면 전체, 지정하면 해당 콘텐츠유형만
     */
    fun getCurationStats(contentType: ContentType? = null): CurationStats =
        if (contentType != null) {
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

    /**
     * 검토 시작
     */
    @Transactional
    fun startReview(
        articleId: Long,
        reviewer: String,
    ): Article {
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
    fun batchPublish(articleIds: List<Long>): List<Article> =
        articleIds.map { id ->
            val article = findArticleOrThrow(id)
            if (article.status.canPublish()) {
                articleRepository.save(article.publish())
            } else {
                article
            }
        }

    /**
     * 전체 발행 (필터 기반) — 페이지 단위 별도 트랜잭션
     *
     * - statuses 또는 단일 status 로 발행 가능한(canPublish=true) 기사 모두 PUBLISHED 로 전환
     * - contentType 으로 NEWS/DISCLOSURE/RESEARCH 범위 제한 가능
     * - status 가 null 이면 큐레이션 대상 5단계(DRAFT/SUMMARIZED/REVIEW_PENDING/IN_REVIEW/ON_HOLD) 전체 발행
     * - 페이지(BATCH_PUBLISH_PAGE_SIZE)마다 별도 트랜잭션으로 커밋 → 일부 성공 보존, 락 점유 시간 단축
     * - 이미 발행된 기사 / canPublish=false 기사는 skip
     *
     * ※ @Transactional 미적용: 페이지마다 pageTxTemplate.execute 로 자체 트랜잭션 처리
     */
    fun publishAllByFilter(
        status: ArticleStatus? = null,
        contentType: ContentType? = null,
    ): PublishAllResult {
        val targetStatuses: List<ArticleStatus> =
            when {
                status != null -> listOf(status)
                else ->
                    listOf(
                        ArticleStatus.DRAFT,
                        ArticleStatus.SUMMARIZED,
                        ArticleStatus.REVIEW_PENDING,
                        ArticleStatus.IN_REVIEW,
                        ArticleStatus.ON_HOLD,
                    )
            }

        var publishedCount = 0L
        var skippedCount = 0L
        var failedCount = 0L
        val errors = mutableListOf<String>()
        val startedAt = System.currentTimeMillis()

        // 페이지 0 만 반복 fetch — 발행된 기사가 PUBLISHED 로 빠지면서 자연스럽게 좌측 시프트
        var pageIteration = 0
        while (true) {
            val pageable =
                org.springframework.data.domain.PageRequest.of(
                    0,
                    BATCH_PUBLISH_PAGE_SIZE,
                    org.springframework.data.domain.Sort
                        .by(org.springframework.data.domain.Sort.Direction.ASC, "id"),
                )

            // 페이지 단위 별도 트랜잭션 — 처리 + commit
            val pageResult: PageProcessingStats =
                pageTxTemplate.execute {
                    val page =
                        if (contentType != null) {
                            articleRepository.findByStatusInAndContentType(targetStatuses, contentType, pageable)
                        } else {
                            articleRepository.findByStatusIn(targetStatuses, pageable)
                        }
                    if (page.isEmpty) {
                        return@execute PageProcessingStats(0, 0, 0, 0, emptyList())
                    }

                    var pagePublished = 0L
                    var pageSkipped = 0L
                    var pageFailed = 0L
                    val pageErrors = mutableListOf<String>()

                    for (article in page.content) {
                        try {
                            when {
                                article.status.isPublished() -> pageSkipped++
                                !article.status.canPublish() -> pageSkipped++
                                else -> {
                                    articleRepository.save(article.publish())
                                    pagePublished++
                                }
                            }
                        } catch (e: Exception) {
                            pageFailed++
                            pageErrors.add("articleId=${article.id}: ${e.message}")
                        }
                    }
                    PageProcessingStats(
                        fetched = page.content.size,
                        published = pagePublished,
                        skipped = pageSkipped,
                        failed = pageFailed,
                        errors = pageErrors,
                    )
                } ?: PageProcessingStats(0, 0, 0, 0, emptyList())

            publishedCount += pageResult.published
            skippedCount += pageResult.skipped
            failedCount += pageResult.failed
            for (err in pageResult.errors) {
                if (errors.size < MAX_ERROR_LOG) errors.add(err)
            }

            log.info(
                "publishAllByFilter 반복 {} 처리: fetched={}, published={}, skipped={}, failed={}, 누적 published={}",
                pageIteration,
                pageResult.fetched,
                pageResult.published,
                pageResult.skipped,
                pageResult.failed,
                publishedCount,
            )

            // 종료 조건
            if (pageResult.fetched == 0) break
            // 모두 skip 만 일어나면 (canPublish=false 등) 더 진행해도 의미 없음 → 종료
            if (pageResult.published == 0L && pageResult.failed == 0L) break

            pageIteration++

            // 안전장치
            if (pageIteration > MAX_PAGES) {
                log.warn("publishAllByFilter MAX_PAGES({}) 초과 — 조기 종료", MAX_PAGES)
                break
            }
            if (System.currentTimeMillis() - startedAt > MAX_DURATION_MS) {
                log.warn("publishAllByFilter MAX_DURATION_MS({}) 초과 — 조기 종료", MAX_DURATION_MS)
                break
            }
        }

        log.info(
            "publishAllByFilter 완료: status={}, contentType={}, published={}, skipped={}, failed={}, durationMs={}",
            status,
            contentType,
            publishedCount,
            skippedCount,
            failedCount,
            System.currentTimeMillis() - startedAt,
        )

        return PublishAllResult(
            published = publishedCount,
            skipped = skippedCount,
            failed = failedCount,
            errors = errors,
        )
    }

    /** 페이지 단위 처리 결과 (내부용) */
    private data class PageProcessingStats(
        val fetched: Int,
        val published: Long,
        val skipped: Long,
        val failed: Long,
        val errors: List<String>,
    )

    companion object {
        private const val BATCH_PUBLISH_PAGE_SIZE = 200
        private const val MAX_PAGES = 500
        private const val MAX_ERROR_LOG = 20
        private const val MAX_DURATION_MS = 10 * 60 * 1000L // 10분
    }

    /**
     * 반려
     */
    @Transactional
    fun reject(
        articleId: Long,
        reason: String,
        reviewer: String,
    ): Article {
        val article = findArticleOrThrow(articleId)
        val rejected = article.reject(reason, reviewer)
        return articleRepository.save(rejected)
    }

    /**
     * 보류
     */
    @Transactional
    fun putOnHold(
        articleId: Long,
        note: String?,
    ): Article {
        val article = findArticleOrThrow(articleId)
        val onHold = article.putOnHold(note)
        return articleRepository.save(onHold)
    }

    /**
     * 아티클 편집 (제목/요약/카테고리)
     */
    @Transactional
    fun editArticle(
        articleId: Long,
        title: String?,
        summary: String?,
        category: String?,
    ): Article {
        val article = findArticleOrThrow(articleId)
        val edited =
            article.editContent(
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
    fun updateEditorNote(
        articleId: Long,
        note: String,
    ): Article {
        val article = findArticleOrThrow(articleId)
        val updated = article.updateEditorNote(note)
        return articleRepository.save(updated)
    }

    private fun findArticleOrThrow(articleId: Long): Article =
        articleRepository.findById(articleId)
            ?: throw DomainException.ArticleNotFound(articleId)
}

/**
 * 전체 발행 결과 DTO
 */
data class PublishAllResult(
    val published: Long,
    val skipped: Long,
    val failed: Long,
    val errors: List<String>,
)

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
