package com.telenews.domain.article

import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

/**
 * 아티클 Repository 포트 (인터페이스)
 * - 통합 콘텐츠 모델: contentType 필터 지원
 */
interface ArticleRepository {
    fun findById(id: Long): Article?

    fun findAllPublished(pageable: Pageable): Page<Article>

    fun findByCategory(
        category: ArticleCategory,
        pageable: Pageable,
    ): Page<Article>

    fun findByKeyword(
        keyword: String,
        pageable: Pageable,
    ): Page<Article>

    fun findByChannelId(
        channelId: Long,
        pageable: Pageable,
    ): Page<Article>

    fun findBySourceType(
        sourceType: SourceType,
        pageable: Pageable,
    ): Page<Article>

    fun findByStatus(
        status: ArticleStatus,
        pageable: Pageable,
    ): Page<Article>

    fun findByStatusIn(
        statuses: List<ArticleStatus>,
        pageable: Pageable,
    ): Page<Article>

    fun findByStatusInAndContentType(
        statuses: List<ArticleStatus>,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article>

    fun findByStatusAndContentType(
        status: ArticleStatus,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article>

    fun findDrafts(): List<Article>

    fun findDraftsBySourceType(
        sourceType: SourceType,
        limit: Int,
    ): List<Article>

    fun findAllByStatusIn(statuses: List<ArticleStatus>): List<Article>

    fun save(article: Article): Article

    fun saveAll(articles: List<Article>): List<Article>

    fun deleteById(id: Long)

    fun existsByRawMessageId(rawMessageId: Long): Boolean

    fun existsByOriginalUrl(originalUrl: String): Boolean

    fun existsByContentHash(contentHash: String): Boolean

    fun countByStatus(status: ArticleStatus): Long

    // 통합 콘텐츠 모델: contentType 기반 조회
    fun findAllPublishedByContentType(
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article>

    fun findByCategoryAndContentType(
        category: ArticleCategory,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<Article>

    fun findByKeywordAndContentType(
        keyword: String,
        contentType: ContentType?,
        pageable: Pageable,
    ): Page<Article>

    fun countByContentType(contentType: ContentType): Long

    fun countByStatusAndContentType(
        status: ArticleStatus,
        contentType: ContentType,
    ): Long

    // 종목 차트 × 뉴스 분석: 종목코드 + 날짜 기반 조회
    fun findByStockCodeAndDate(
        stockCode: String,
        date: java.time.LocalDate,
        contentType: ContentType? = null,
        statuses: List<ArticleStatus> = listOf(ArticleStatus.PUBLISHED, ArticleStatus.AUTO_PUBLISHED),
        minRelevance: Double = 0.3,
    ): List<Article>

    // 콘텐츠 생성 소스 후보 조회 (LATEST_N 모드)
    // PRD 20260518-content-make-stabilization-prd.md F2:
    //   - statuses 기본값에 SUMMARIZED, REVIEW_PENDING 포함 → 신규 요약 직후 기사도 후보로 활용
    //   - 시간 필터는 publishedAt 우선, null 이면 createdAt 사용 (JPQL 측에서 COALESCE 처리)
    fun findForContentGeneration(
        contentType: ContentType? = null,
        category: ArticleCategory? = null,
        minImportanceScore: Double = 0.5,
        hoursAgo: Int = 24,
        limit: Int = 5,
        statuses: List<ArticleStatus> =
            listOf(
                ArticleStatus.SUMMARIZED,
                ArticleStatus.REVIEW_PENDING,
                ArticleStatus.AUTO_PUBLISHED,
                ArticleStatus.PUBLISHED,
            ),
    ): List<Article>

    fun findByIds(ids: List<Long>): List<Article>

    // 자동 발행 대상 조회 (SUMMARIZED 상태의 NEWS_OUTLET 기사)
    fun findSummarizedNewsOutletArticles(limit: Int): List<Article>

    // 랭킹 정렬 (feed_score 내림차순)
    fun findAllPublishedRanked(pageable: Pageable): Page<Article>

    fun findByCategoryRanked(
        category: ArticleCategory,
        pageable: Pageable,
    ): Page<Article>

    // 조회수 최댓값 조회 (랭킹 점수 정규화용)
    fun findMaxViewCount(): Int

    // 피드 통계: 인기 기사 Top N
    fun findTopByViewCount(limit: Int): List<Article>

    // 하이브리드 분류 (Phase 4.9)
    fun findPendingHybridClassificationIds(limit: Int): List<Long>

    fun findAllReclassifyTargetIds(): List<Long>
}
