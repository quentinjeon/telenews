package com.telenews.presentation.rest.article

import com.telenews.application.article.dto.ArticleListResponse
import com.telenews.application.article.dto.ArticleResponse
import com.telenews.application.article.dto.ArticleSearchQuery
import com.telenews.application.article.dto.NewsImpactResponse
import com.telenews.application.article.usecase.GetArticlesUseCase
import com.telenews.application.article.usecase.GetNewsImpactUseCase
import com.telenews.application.feed.usecase.ArticleViewResult
import com.telenews.application.feed.usecase.RecordArticleViewUseCase
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.ViewReferrer
import com.telenews.domain.article.ViewerType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 통합 콘텐츠 REST API (뉴스 + 공시 + 리서치)
 * - 테마(category) × 콘텐츠유형(contentType) 2차원 필터 지원
 * - 정렬: latest(기본), ranked(피드점수), popular(조회수), important(중요도)
 */
@Tag(name = "Articles", description = "통합 콘텐츠 API (뉴스/공시/리서치)")
@RestController
@RequestMapping("/api/v1/articles")
class ArticleController(
    private val getArticlesUseCase: GetArticlesUseCase,
    private val recordArticleViewUseCase: RecordArticleViewUseCase,
    private val getNewsImpactUseCase: GetNewsImpactUseCase,
) {
    @Operation(summary = "발행된 콘텐츠 목록 조회 (테마 × 콘텐츠유형 2차원 필터 + 정렬)")
    @GetMapping
    fun getArticles(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @Parameter(description = "1차 필터: 테마 (ECONOMY, TECH, ...)")
        @RequestParam(required = false) category: String?,
        @Parameter(description = "2차 필터: 콘텐츠 유형 (NEWS, DISCLOSURE, RESEARCH)")
        @RequestParam(required = false) contentType: String?,
        @Parameter(description = "정렬: latest(최신순), ranked(피드점수순), popular(조회수순), important(중요도순)")
        @RequestParam(defaultValue = "latest") sort: String,
    ): ResponseEntity<ApiResponse<ArticleListResponse>> {
        val categoryEnum = category?.let { ArticleCategory.fromString(it) }
        val contentTypeEnum = contentType?.let { ContentType.fromString(it) }

        val result =
            when {
                categoryEnum != null ->
                    getArticlesUseCase.getPublishedArticles(
                        page,
                        size,
                        categoryEnum,
                        contentTypeEnum,
                        sort,
                    )
                else -> getArticlesUseCase.getPublishedArticles(page, size, contentTypeEnum, sort)
            }
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "기사 열람 기록", description = "기사 상세 페이지 진입 시 호출 — 조회수 증가 + 히스토리 저장")
    @PostMapping("/{id}/view")
    fun recordView(
        @PathVariable id: Long,
        @RequestBody(required = false) request: RecordViewRequest?,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<ApiResponse<ArticleViewResult>> {
        val viewerId =
            request?.viewerId
                ?: httpRequest.getHeader("X-Viewer-Id")
                ?: httpRequest.remoteAddr
                ?: "anonymous"

        val viewerType =
            runCatching {
                request?.viewerType?.let { ViewerType.valueOf(it.uppercase()) } ?: ViewerType.ANONYMOUS
            }.getOrDefault(ViewerType.ANONYMOUS)

        val referrer =
            runCatching {
                request?.referrer?.let { ViewReferrer.valueOf(it.uppercase()) }
            }.getOrNull()

        val result =
            recordArticleViewUseCase.record(
                articleId = id,
                viewerId = viewerId,
                viewerType = viewerType,
                referrer = referrer,
            )
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "콘텐츠 검색 (contentType 필터 포함)")
    @GetMapping("/search")
    fun searchArticles(
        @RequestParam(required = false) keyword: String?,
        @RequestParam(required = false) category: String?,
        @Parameter(description = "콘텐츠 유형 필터 (NEWS, DISCLOSURE, RESEARCH)")
        @RequestParam(required = false) contentType: String?,
        @RequestParam(required = false) channelId: Long?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<ArticleListResponse>> {
        val query =
            ArticleSearchQuery(
                keyword = keyword,
                category = category?.let { ArticleCategory.fromString(it) },
                contentType = contentType?.let { ContentType.fromString(it) },
                channelId = channelId,
                page = page,
                size = size,
            )
        val result = getArticlesUseCase.searchArticles(query)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "콘텐츠 상세 조회 (공시 상세 포함)")
    @GetMapping("/{id}")
    fun getArticle(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ArticleResponse>> {
        val result = getArticlesUseCase.getArticleById(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(
        summary = "뉴스 송출 시점 ±윈도우 분봉 임팩트 분석",
        description =
            "기사 published_at 기준 ±windowMinutes 의 분봉(1m/5m 자동 선택) 가격·거래량과 baseline 대비 spike 비율을 반환. " +
                "stockCode 미지정 시 article_stock_tags 의 최고 relevance 종목 자동 사용. Lazy-fetch: DB 캐시 미스 시에만 Yahoo 호출.",
    )
    @GetMapping("/{id}/impact")
    fun getImpact(
        @PathVariable id: Long,
        @RequestParam(required = false) stockCode: String?,
        @RequestParam(required = false, defaultValue = "60") windowMinutes: Int,
    ): ResponseEntity<ApiResponse<NewsImpactResponse>> {
        val safeWindow = windowMinutes.coerceIn(15, 240)
        val result = getNewsImpactUseCase.execute(id, stockCode, safeWindow)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}

// ─── DTOs ───
data class RecordViewRequest(
    val viewerId: String? = null,
    val viewerType: String? = null,
    val referrer: String? = null,
)
