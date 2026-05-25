package com.telenews.presentation.rest.admin

import com.telenews.application.feed.usecase.AutoPublishResult
import com.telenews.application.feed.usecase.AutoPublishUseCase
import com.telenews.application.feed.usecase.FeedStatsResponse
import com.telenews.application.feed.usecase.GetFeedStatsUseCase
import com.telenews.application.feed.usecase.ManagePublishRulesUseCase
import com.telenews.domain.article.PublishRule
import com.telenews.domain.article.PublishRuleType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Instant

@Tag(name = "Admin - Feed", description = "피드 자동 발행 규칙 & 통계 API")
@RestController
@RequestMapping("/api/v1/admin/feed")
class AdminFeedController(
    private val autoPublishUseCase: AutoPublishUseCase,
    private val getFeedStatsUseCase: GetFeedStatsUseCase,
    private val managePublishRulesUseCase: ManagePublishRulesUseCase,
) {
    // ─── 자동 발행 트리거 ───

    @Operation(summary = "수동 자동 발행 트리거", description = "SUMMARIZED 상태의 RSS 기사를 즉시 AUTO_PUBLISHED로 전환")
    @PostMapping("/auto-publish")
    fun triggerAutoPublish(
        @RequestParam(defaultValue = "50") batchSize: Int,
    ): ResponseEntity<ApiResponse<AutoPublishResult>> {
        val result = autoPublishUseCase.execute(batchSize)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    // ─── 피드 통계 ───

    @Operation(summary = "피드 열람 통계", description = "인기 기사 Top 10, 카테고리별 조회수 통계")
    @GetMapping("/stats")
    fun getFeedStats(): ResponseEntity<ApiResponse<FeedStatsResponse>> {
        val stats = getFeedStatsUseCase.getStats()
        return ResponseEntity.ok(ApiResponse.success(stats))
    }

    // ─── 자동 발행 규칙 CRUD ───

    @Operation(summary = "발행 규칙 목록")
    @GetMapping("/rules")
    fun getRules(): ResponseEntity<ApiResponse<List<PublishRuleResponse>>> {
        val rules = managePublishRulesUseCase.getAllRules()
        return ResponseEntity.ok(ApiResponse.success(rules.map { PublishRuleResponse.from(it) }))
    }

    @Operation(summary = "발행 규칙 상세")
    @GetMapping("/rules/{id}")
    fun getRule(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<PublishRuleResponse>> {
        val rule = managePublishRulesUseCase.getRuleById(id)
        return ResponseEntity.ok(ApiResponse.success(PublishRuleResponse.from(rule)))
    }

    @Operation(summary = "발행 규칙 생성")
    @PostMapping("/rules")
    fun createRule(
        @RequestBody request: CreatePublishRuleRequest,
    ): ResponseEntity<ApiResponse<PublishRuleResponse>> {
        val rule =
            managePublishRulesUseCase.createRule(
                name = request.name,
                description = request.description,
                ruleType = PublishRuleType.fromString(request.ruleType),
                conditionJson = request.conditionJson,
                priority = request.priority,
            )
        return ResponseEntity.ok(ApiResponse.success(PublishRuleResponse.from(rule)))
    }

    @Operation(summary = "발행 규칙 수정")
    @PutMapping("/rules/{id}")
    fun updateRule(
        @PathVariable id: Long,
        @RequestBody request: UpdatePublishRuleRequest,
    ): ResponseEntity<ApiResponse<PublishRuleResponse>> {
        val rule =
            managePublishRulesUseCase.updateRule(
                id = id,
                name = request.name,
                description = request.description,
                conditionJson = request.conditionJson,
                priority = request.priority,
            )
        return ResponseEntity.ok(ApiResponse.success(PublishRuleResponse.from(rule)))
    }

    @Operation(summary = "발행 규칙 활성/비활성 토글")
    @PatchMapping("/rules/{id}/toggle")
    fun toggleRule(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<PublishRuleResponse>> {
        val rule = managePublishRulesUseCase.toggleActive(id)
        return ResponseEntity.ok(ApiResponse.success(PublishRuleResponse.from(rule)))
    }

    @Operation(summary = "발행 규칙 삭제")
    @DeleteMapping("/rules/{id}")
    fun deleteRule(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<Unit>> {
        managePublishRulesUseCase.deleteRule(id)
        return ResponseEntity.ok(ApiResponse.success(Unit))
    }
}

// ─── DTOs ───

data class CreatePublishRuleRequest(
    val name: String,
    val description: String? = null,
    val ruleType: String,
    val conditionJson: String,
    val priority: Int = 0,
)

data class UpdatePublishRuleRequest(
    val name: String? = null,
    val description: String? = null,
    val conditionJson: String? = null,
    val priority: Int? = null,
)

data class PublishRuleResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val ruleType: String,
    val ruleTypeDisplayName: String,
    val conditionJson: String,
    val isActive: Boolean,
    val priority: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(rule: PublishRule): PublishRuleResponse =
            PublishRuleResponse(
                id = rule.id ?: 0,
                name = rule.name,
                description = rule.description,
                ruleType = rule.ruleType.name,
                ruleTypeDisplayName = rule.ruleType.displayName,
                conditionJson = rule.conditionJson,
                isActive = rule.isActive,
                priority = rule.priority,
                createdAt = rule.createdAt,
                updatedAt = rule.updatedAt,
            )
    }
}
