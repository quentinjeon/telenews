package com.telenews.presentation.rest.admin

import com.telenews.application.classification.dto.*
import com.telenews.application.classification.usecase.ClassifyArticleUseCase
import com.telenews.application.classification.usecase.ManageCategoryRuleUseCase
import com.telenews.domain.classification.*
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 어드민 분류 규칙 관리 REST API
 * - 분류 규칙 CRUD
 * - 기사 분류 실행
 * - 분류 통계 조회
 */
@Tag(name = "Admin - Classification", description = "어드민 기사 분류 규칙 관리 API")
@RestController
@RequestMapping("/api/v1/admin/classification")
class AdminClassificationController(
    private val manageCategoryRuleUseCase: ManageCategoryRuleUseCase,
    private val classifyArticleUseCase: ClassifyArticleUseCase,
) {
    // ===== 규칙 CRUD =====

    @Operation(summary = "분류 규칙 목록 조회")
    @GetMapping("/rules")
    fun getAllRules(): ResponseEntity<ApiResponse<List<CategoryRuleResponse>>> {
        val rules = manageCategoryRuleUseCase.getAllRules()
        return ResponseEntity.ok(ApiResponse.success(rules.map { CategoryRuleResponse.from(it) }))
    }

    @Operation(summary = "분류 규칙 상세 조회")
    @GetMapping("/rules/{id}")
    fun getRuleById(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<CategoryRuleResponse>> {
        val rule = manageCategoryRuleUseCase.getRuleById(id)
        return ResponseEntity.ok(ApiResponse.success(CategoryRuleResponse.from(rule)))
    }

    @Operation(summary = "테마별 분류 규칙 조회")
    @GetMapping("/rules/theme/{themeId}")
    fun getRulesByTheme(
        @PathVariable themeId: Long,
    ): ResponseEntity<ApiResponse<List<CategoryRuleResponse>>> {
        val rules = manageCategoryRuleUseCase.getRulesByTheme(themeId)
        return ResponseEntity.ok(ApiResponse.success(rules.map { CategoryRuleResponse.from(it) }))
    }

    @Operation(summary = "분류 규칙 생성")
    @PostMapping("/rules")
    fun createRule(
        @RequestBody request: CreateRuleRequest,
    ): ResponseEntity<ApiResponse<CategoryRuleResponse>> {
        val command = request.toCommand()
        val rule = manageCategoryRuleUseCase.createRule(command)
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(ApiResponse.success(CategoryRuleResponse.from(rule)))
    }

    @Operation(summary = "분류 규칙 수정")
    @PutMapping("/rules/{id}")
    fun updateRule(
        @PathVariable id: Long,
        @RequestBody request: UpdateRuleRequest,
    ): ResponseEntity<ApiResponse<CategoryRuleResponse>> {
        val command = request.toCommand()
        val rule = manageCategoryRuleUseCase.updateRule(id, command)
        return ResponseEntity.ok(ApiResponse.success(CategoryRuleResponse.from(rule)))
    }

    @Operation(summary = "분류 규칙 삭제")
    @DeleteMapping("/rules/{id}")
    fun deleteRule(
        @PathVariable id: Long,
    ): ResponseEntity<Void> {
        manageCategoryRuleUseCase.deleteRule(id)
        return ResponseEntity.noContent().build()
    }

    @Operation(summary = "분류 규칙 활성/비활성 토글")
    @PatchMapping("/rules/{id}/toggle")
    fun toggleRule(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<CategoryRuleResponse>> {
        val rule = manageCategoryRuleUseCase.toggleRule(id)
        return ResponseEntity.ok(ApiResponse.success(CategoryRuleResponse.from(rule)))
    }

    // ===== 분류 실행 =====

    @Operation(summary = "미분류 기사 일괄 분류")
    @PostMapping("/classify")
    fun classifyUnclassified(): ResponseEntity<ApiResponse<ClassificationResult>> {
        val result = classifyArticleUseCase.classifyUnclassifiedArticles()
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "전체 기사 재분류 (발행 포함 — 백필)", description = "모든 상태의 기사를 대상으로 분류 규칙 적용 + Article.category 업데이트")
    @PostMapping("/reclassify-all")
    fun reclassifyAll(): ResponseEntity<ApiResponse<ClassificationResult>> {
        val result = classifyArticleUseCase.reclassifyAllArticles()
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "단일 기사 분류")
    @PostMapping("/classify/{articleId}")
    fun classifyArticle(
        @PathVariable articleId: Long,
    ): ResponseEntity<ApiResponse<List<ArticleThemeResponse>>> {
        val themes = classifyArticleUseCase.classifyArticle(articleId)
        return ResponseEntity.ok(ApiResponse.success(themes.map { ArticleThemeResponse.from(it) }))
    }

    @Operation(summary = "분류 통계 조회")
    @GetMapping("/stats")
    fun getClassificationStats(): ResponseEntity<ApiResponse<ClassificationStats>> {
        val stats = classifyArticleUseCase.getClassificationStats()
        return ResponseEntity.ok(ApiResponse.success(stats))
    }
}

// ===== 요청/응답 DTO =====

data class CreateRuleRequest(
    val name: String,
    val description: String? = null,
    val ruleType: String,
    val themeId: Long,
    val priority: Int? = 100,
    val isActive: Boolean? = true,
    val keywords: List<String>? = null,
    val matchField: String? = null,
    val matchMode: String? = null,
    val caseSensitive: Boolean? = null,
    val sourceIds: List<Long>? = null,
    val aiPrompt: String? = null,
    val aiModel: String? = null,
    val aiThreshold: Double? = null,
) {
    fun toCommand(): CreateRuleCommand =
        CreateRuleCommand(
            name = name,
            description = description,
            ruleType = RuleType.fromString(ruleType),
            themeId = themeId,
            priority = priority,
            isActive = isActive,
            keywords = keywords,
            matchField = matchField?.let { MatchField.valueOf(it) },
            matchMode = matchMode?.let { MatchMode.valueOf(it) },
            caseSensitive = caseSensitive,
            sourceIds = sourceIds,
            aiPrompt = aiPrompt,
            aiModel = aiModel,
            aiThreshold = aiThreshold,
        )
}

data class UpdateRuleRequest(
    val name: String? = null,
    val description: String? = null,
    val themeId: Long? = null,
    val priority: Int? = null,
    val keywords: List<String>? = null,
    val matchField: String? = null,
    val matchMode: String? = null,
    val caseSensitive: Boolean? = null,
    val sourceIds: List<Long>? = null,
    val aiPrompt: String? = null,
    val aiModel: String? = null,
    val aiThreshold: Double? = null,
) {
    fun toCommand(): UpdateRuleCommand =
        UpdateRuleCommand(
            name = name,
            description = description,
            themeId = themeId,
            priority = priority,
            keywords = keywords,
            matchField = matchField?.let { MatchField.valueOf(it) },
            matchMode = matchMode?.let { MatchMode.valueOf(it) },
            caseSensitive = caseSensitive,
            sourceIds = sourceIds,
            aiPrompt = aiPrompt,
            aiModel = aiModel,
            aiThreshold = aiThreshold,
        )
}

data class CategoryRuleResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val ruleType: String,
    val themeId: Long,
    val priority: Int,
    val isActive: Boolean,
    val config: RuleConfigResponse,
    val matchCount: Long,
    val createdAt: String,
    val updatedAt: String,
) {
    companion object {
        fun from(rule: CategoryRule): CategoryRuleResponse =
            CategoryRuleResponse(
                id = rule.id!!,
                name = rule.name,
                description = rule.description,
                ruleType = rule.ruleType.name,
                themeId = rule.themeId,
                priority = rule.priority,
                isActive = rule.isActive,
                config = RuleConfigResponse.from(rule.config),
                matchCount = rule.matchCount,
                createdAt = rule.createdAt.toString(),
                updatedAt = rule.updatedAt.toString(),
            )
    }
}

data class RuleConfigResponse(
    // KEYWORD
    val keywords: List<String>? = null,
    val matchField: String? = null,
    val matchMode: String? = null,
    val caseSensitive: Boolean? = null,
    // SOURCE_BASED
    val sourceIds: List<Long>? = null,
    // AI_PROMPT
    val aiPrompt: String? = null,
    val aiModel: String? = null,
    val aiThreshold: Double? = null,
) {
    companion object {
        fun from(config: RuleConfig): RuleConfigResponse =
            when (config) {
                is RuleConfig.KeywordConfig ->
                    RuleConfigResponse(
                        keywords = config.keywords,
                        matchField = config.matchField.name,
                        matchMode = config.matchMode.name,
                        caseSensitive = config.caseSensitive,
                    )
                is RuleConfig.SourceBasedConfig ->
                    RuleConfigResponse(
                        sourceIds = config.sourceIds,
                    )
                is RuleConfig.AiPromptConfig ->
                    RuleConfigResponse(
                        aiPrompt = config.prompt,
                        aiModel = config.model,
                        aiThreshold = config.threshold,
                    )
            }
    }
}

data class ArticleThemeResponse(
    val id: Long,
    val articleId: Long,
    val themeId: Long,
    val taggedBy: String,
    val confidence: Double,
    val ruleId: Long?,
    val createdAt: String,
) {
    companion object {
        fun from(at: ArticleTheme): ArticleThemeResponse =
            ArticleThemeResponse(
                id = at.id!!,
                articleId = at.articleId,
                themeId = at.themeId,
                taggedBy = at.taggedBy.name,
                confidence = at.confidence,
                ruleId = at.ruleId,
                createdAt = at.createdAt.toString(),
            )
    }
}
