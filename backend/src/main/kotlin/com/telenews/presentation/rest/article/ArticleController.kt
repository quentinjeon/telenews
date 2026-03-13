package com.telenews.presentation.rest.article

import com.telenews.application.article.dto.ArticleListResponse
import com.telenews.application.article.dto.ArticleResponse
import com.telenews.application.article.dto.ArticleSearchQuery
import com.telenews.application.article.usecase.GetArticlesUseCase
import com.telenews.domain.article.ArticleCategory
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 뉴스 아티클 REST API
 */
@Tag(name = "Articles", description = "뉴스 아티클 API")
@RestController
@RequestMapping("/api/v1/articles")
class ArticleController(
    private val getArticlesUseCase: GetArticlesUseCase,
) {

    @Operation(summary = "발행된 뉴스 목록 조회")
    @GetMapping
    fun getArticles(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) category: String?,
    ): ResponseEntity<ApiResponse<ArticleListResponse>> {
        val result = if (category != null) {
            getArticlesUseCase.getPublishedArticles(page, size, ArticleCategory.fromString(category))
        } else {
            getArticlesUseCase.getPublishedArticles(page, size)
        }
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "뉴스 검색")
    @GetMapping("/search")
    fun searchArticles(
        @RequestParam(required = false) keyword: String?,
        @RequestParam(required = false) category: String?,
        @RequestParam(required = false) channelId: Long?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<ArticleListResponse>> {
        val query = ArticleSearchQuery(
            keyword = keyword,
            category = category?.let { ArticleCategory.fromString(it) },
            channelId = channelId,
            page = page,
            size = size,
        )
        val result = getArticlesUseCase.searchArticles(query)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "뉴스 상세 조회")
    @GetMapping("/{id}")
    fun getArticle(@PathVariable id: Long): ResponseEntity<ApiResponse<ArticleResponse>> {
        val result = getArticlesUseCase.getArticleById(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
