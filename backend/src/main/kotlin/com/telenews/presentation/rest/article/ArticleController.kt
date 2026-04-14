package com.telenews.presentation.rest.article

import com.telenews.application.article.dto.ArticleListResponse
import com.telenews.application.article.dto.ArticleResponse
import com.telenews.application.article.dto.ArticleSearchQuery
import com.telenews.application.article.usecase.GetArticlesUseCase
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 통합 콘텐츠 REST API (뉴스 + 공시 + 리서치)
 * - 테마(category) × 콘텐츠유형(contentType) 2차원 필터 지원
 */
@Tag(name = "Articles", description = "통합 콘텐츠 API (뉴스/공시/리서치)")
@RestController
@RequestMapping("/api/v1/articles")
class ArticleController(
    private val getArticlesUseCase: GetArticlesUseCase,
) {

    @Operation(summary = "발행된 콘텐츠 목록 조회 (테마 × 콘텐츠유형 2차원 필터)")
    @GetMapping
    fun getArticles(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @Parameter(description = "1차 필터: 테마 (ECONOMY, TECH, ...)")
        @RequestParam(required = false) category: String?,
        @Parameter(description = "2차 필터: 콘텐츠 유형 (NEWS, DISCLOSURE, RESEARCH)")
        @RequestParam(required = false) contentType: String?,
    ): ResponseEntity<ApiResponse<ArticleListResponse>> {
        val categoryEnum = category?.let { ArticleCategory.fromString(it) }
        val contentTypeEnum = contentType?.let { ContentType.fromString(it) }

        val result = when {
            categoryEnum != null -> getArticlesUseCase.getPublishedArticles(
                page, size, categoryEnum, contentTypeEnum,
            )
            else -> getArticlesUseCase.getPublishedArticles(page, size, contentTypeEnum)
        }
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
        val query = ArticleSearchQuery(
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
    fun getArticle(@PathVariable id: Long): ResponseEntity<ApiResponse<ArticleResponse>> {
        val result = getArticlesUseCase.getArticleById(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
