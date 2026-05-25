package com.telenews.presentation.rest.admin

import com.telenews.application.article.usecase.CurateArticleUseCase
import com.telenews.application.article.usecase.CurationStats
import com.telenews.application.article.usecase.PublishAllResult
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Instant

@Tag(name = "Admin - Articles", description = "어드민 아티클 큐레이션 API")
@RestController
@RequestMapping("/api/v1/admin/articles")
class AdminArticleController(
    private val curateArticleUseCase: CurateArticleUseCase,
) {
    @Operation(summary = "큐레이션 대기 아티클 목록", description = "contentType 파라미터로 뉴스/공시 구분 큐레이션 가능")
    @GetMapping("/curation")
    fun getCurationQueue(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) contentType: String?,
    ): ResponseEntity<ApiResponse<CurationQueueResponse>> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        val ct = contentType?.let { ContentType.valueOf(it.uppercase()) }
        val articles = curateArticleUseCase.getCurationQueue(pageable, ct)
        return ResponseEntity.ok(ApiResponse.success(CurationQueueResponse.from(articles, page)))
    }

    @Operation(summary = "상태별 아티클 목록", description = "contentType 파라미터로 뉴스/공시 구분 가능")
    @GetMapping("/by-status")
    fun getByStatus(
        @RequestParam status: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) contentType: String?,
    ): ResponseEntity<ApiResponse<CurationQueueResponse>> {
        val articleStatus = ArticleStatus.valueOf(status.uppercase())
        val ct = contentType?.let { ContentType.valueOf(it.uppercase()) }
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        val articles = curateArticleUseCase.getByStatus(articleStatus, pageable, ct)
        return ResponseEntity.ok(ApiResponse.success(CurationQueueResponse.from(articles, page)))
    }

    @Operation(summary = "큐레이션 통계", description = "contentType 파라미터로 콘텐츠유형별 통계 조회 가능")
    @GetMapping("/stats")
    fun getCurationStats(
        @RequestParam(required = false) contentType: String?,
    ): ResponseEntity<ApiResponse<CurationStats>> {
        val ct = contentType?.let { ContentType.valueOf(it.uppercase()) }
        val stats = curateArticleUseCase.getCurationStats(ct)
        return ResponseEntity.ok(ApiResponse.success(stats))
    }

    @Operation(summary = "검토 시작")
    @PatchMapping("/{id}/review")
    fun startReview(
        @PathVariable id: Long,
        @RequestBody request: ReviewRequest,
    ): ResponseEntity<ApiResponse<AdminArticleResponse>> {
        val article = curateArticleUseCase.startReview(id, request.reviewer)
        return ResponseEntity.ok(ApiResponse.success(AdminArticleResponse.from(article)))
    }

    @Operation(summary = "아티클 발행")
    @PatchMapping("/{id}/publish")
    fun publish(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<AdminArticleResponse>> {
        val article = curateArticleUseCase.publish(id)
        return ResponseEntity.ok(ApiResponse.success(AdminArticleResponse.from(article)))
    }

    @Operation(summary = "일괄 발행")
    @PostMapping("/batch-publish")
    fun batchPublish(
        @RequestBody request: BatchPublishRequest,
    ): ResponseEntity<ApiResponse<List<AdminArticleResponse>>> {
        val articles = curateArticleUseCase.batchPublish(request.articleIds)
        return ResponseEntity.ok(ApiResponse.success(articles.map { AdminArticleResponse.from(it) }))
    }

    @Operation(
        summary = "전체 발행 (필터 기반)",
        description = "발행 가능한 모든 기사 일괄 PUBLISHED 전환. status null=큐레이션 5단계 전체, contentType null=전체 콘텐츠 유형",
    )
    @PostMapping("/publish-all")
    fun publishAll(
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) contentType: String?,
    ): ResponseEntity<ApiResponse<PublishAllResult>> {
        val statusEnum =
            status
                ?.takeIf { it.isNotBlank() && it.lowercase() != "all" }
                ?.let { ArticleStatus.valueOf(it.uppercase()) }
        val contentTypeEnum =
            contentType
                ?.takeIf { it.isNotBlank() && it.lowercase() != "all" }
                ?.let { ContentType.valueOf(it.uppercase()) }
        val result = curateArticleUseCase.publishAllByFilter(statusEnum, contentTypeEnum)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "반려")
    @PatchMapping("/{id}/reject")
    fun reject(
        @PathVariable id: Long,
        @RequestBody request: RejectRequest,
    ): ResponseEntity<ApiResponse<AdminArticleResponse>> {
        val article = curateArticleUseCase.reject(id, request.reason, request.reviewer)
        return ResponseEntity.ok(ApiResponse.success(AdminArticleResponse.from(article)))
    }

    @Operation(summary = "보류")
    @PatchMapping("/{id}/hold")
    fun putOnHold(
        @PathVariable id: Long,
        @RequestBody request: HoldRequest,
    ): ResponseEntity<ApiResponse<AdminArticleResponse>> {
        val article = curateArticleUseCase.putOnHold(id, request.note)
        return ResponseEntity.ok(ApiResponse.success(AdminArticleResponse.from(article)))
    }

    @Operation(summary = "아티클 편집")
    @PatchMapping("/{id}/edit")
    fun editArticle(
        @PathVariable id: Long,
        @RequestBody request: EditArticleRequest,
    ): ResponseEntity<ApiResponse<AdminArticleResponse>> {
        val article = curateArticleUseCase.editArticle(id, request.title, request.summary, request.category)
        return ResponseEntity.ok(ApiResponse.success(AdminArticleResponse.from(article)))
    }

    @Operation(summary = "편집자 노트 수정")
    @PatchMapping("/{id}/note")
    fun updateEditorNote(
        @PathVariable id: Long,
        @RequestBody request: EditorNoteRequest,
    ): ResponseEntity<ApiResponse<AdminArticleResponse>> {
        val article = curateArticleUseCase.updateEditorNote(id, request.note)
        return ResponseEntity.ok(ApiResponse.success(AdminArticleResponse.from(article)))
    }
}

// ─── Request/Response DTOs ────────────────────────────────

data class ReviewRequest(
    val reviewer: String,
)

data class RejectRequest(
    val reason: String,
    val reviewer: String,
)

data class HoldRequest(
    val note: String? = null,
)

data class BatchPublishRequest(
    val articleIds: List<Long>,
)

data class EditArticleRequest(
    val title: String? = null,
    val summary: String? = null,
    val category: String? = null,
)

data class EditorNoteRequest(
    val note: String,
)

data class AdminArticleResponse(
    val id: Long,
    val title: String,
    val summary: String,
    val originalContent: String,
    val originalUrl: String?,
    val author: String?,
    val thumbnailUrl: String?,
    val keywords: List<String>,
    val category: String,
    val contentType: String,
    val importanceScore: Double,
    val sentiment: String,
    val sourceType: String,
    val status: String,
    val reviewedBy: String?,
    val reviewedAt: Instant?,
    val rejectReason: String?,
    val editorNote: String?,
    val publishedAt: Instant?,
    val channelId: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(article: Article): AdminArticleResponse =
            AdminArticleResponse(
                id = article.id ?: 0,
                title = article.title,
                summary = article.summary,
                originalContent = article.originalContent,
                originalUrl = article.originalUrl,
                author = article.author,
                thumbnailUrl = article.thumbnailUrl,
                keywords = article.keywords,
                category = article.category.name,
                contentType = article.contentType.name,
                importanceScore = article.importanceScore,
                sentiment = article.sentiment.name,
                sourceType = article.sourceType.name,
                status = article.status.name,
                reviewedBy = article.reviewedBy,
                reviewedAt = article.reviewedAt,
                rejectReason = article.rejectReason,
                editorNote = article.editorNote,
                publishedAt = article.publishedAt,
                channelId = article.channelId,
                createdAt = article.createdAt,
                updatedAt = article.updatedAt,
            )
    }
}

data class CurationQueueResponse(
    val articles: List<AdminArticleResponse>,
    val totalElements: Long,
    val totalPages: Int,
    val currentPage: Int,
    val size: Int,
) {
    companion object {
        fun from(
            page: Page<Article>,
            currentPage: Int,
        ): CurationQueueResponse =
            CurationQueueResponse(
                articles = page.content.map { AdminArticleResponse.from(it) },
                totalElements = page.totalElements,
                totalPages = page.totalPages,
                currentPage = currentPage,
                size = page.size,
            )
    }
}
