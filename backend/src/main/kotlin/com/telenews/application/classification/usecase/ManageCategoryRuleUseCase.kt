package com.telenews.application.classification.usecase

import com.telenews.application.classification.dto.*
import com.telenews.domain.classification.*
import com.telenews.domain.common.DomainException
import com.telenews.domain.theme.ThemeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 분류 규칙 CRUD UseCase
 * - 규칙 생성/수정/삭제/토글
 * - 규칙 목록/상세 조회
 */
@Service
class ManageCategoryRuleUseCase(
    private val categoryRuleRepository: CategoryRuleRepository,
    private val themeRepository: ThemeRepository,
) {
    /**
     * 전체 규칙 목록 조회
     */
    @Transactional(readOnly = true)
    fun getAllRules(): List<CategoryRule> = categoryRuleRepository.findAll().sortedBy { it.priority }

    /**
     * 규칙 상세 조회
     */
    @Transactional(readOnly = true)
    fun getRuleById(id: Long): CategoryRule =
        categoryRuleRepository.findById(id)
            ?: throw DomainException.CategoryRuleNotFound(id)

    /**
     * 테마별 규칙 목록 조회
     */
    @Transactional(readOnly = true)
    fun getRulesByTheme(themeId: Long): List<CategoryRule> = categoryRuleRepository.findByThemeId(themeId)

    /**
     * 키워드 규칙 생성
     */
    @Transactional
    fun createKeywordRule(command: CreateKeywordRuleCommand): CategoryRule {
        // 테마 존재 확인
        themeRepository.findById(command.themeId)
            ?: throw DomainException.ThemeNotFound(command.themeId)

        val rule =
            CategoryRule.createKeywordRule(
                name = command.name,
                description = command.description,
                themeId = command.themeId,
                priority = command.priority,
                keywords = command.keywords,
                matchField = command.matchField,
                matchMode = command.matchMode,
                caseSensitive = command.caseSensitive,
            )

        return categoryRuleRepository.save(rule)
    }

    /**
     * 소스 기반 규칙 생성
     */
    @Transactional
    fun createSourceBasedRule(command: CreateSourceBasedRuleCommand): CategoryRule {
        // 테마 존재 확인
        themeRepository.findById(command.themeId)
            ?: throw DomainException.ThemeNotFound(command.themeId)

        val rule =
            CategoryRule.createSourceBasedRule(
                name = command.name,
                description = command.description,
                themeId = command.themeId,
                priority = command.priority,
                sourceIds = command.sourceIds,
            )

        return categoryRuleRepository.save(rule)
    }

    /**
     * 범용 규칙 생성 (프론트엔드 요청용)
     */
    @Transactional
    fun createRule(command: CreateRuleCommand): CategoryRule {
        // 테마 존재 확인
        themeRepository.findById(command.themeId)
            ?: throw DomainException.ThemeNotFound(command.themeId)

        val config =
            when (command.ruleType) {
                RuleType.KEYWORD ->
                    RuleConfig.KeywordConfig(
                        keywords = command.keywords ?: emptyList(),
                        matchField = command.matchField ?: MatchField.TITLE_AND_CONTENT,
                        matchMode = command.matchMode ?: MatchMode.OR,
                        caseSensitive = command.caseSensitive ?: false,
                    )
                RuleType.SOURCE_BASED ->
                    RuleConfig.SourceBasedConfig(
                        sourceIds = command.sourceIds ?: emptyList(),
                    )
                RuleType.AI_PROMPT ->
                    RuleConfig.AiPromptConfig(
                        prompt = command.aiPrompt ?: "",
                        model = command.aiModel ?: "gpt-4o-mini",
                        threshold = command.aiThreshold ?: 0.7,
                    )
            }

        val rule =
            CategoryRule(
                name = command.name,
                description = command.description,
                ruleType = command.ruleType,
                themeId = command.themeId,
                priority = command.priority ?: 100,
                isActive = command.isActive ?: true,
                config = config,
            )

        return categoryRuleRepository.save(rule)
    }

    /**
     * 규칙 수정
     */
    @Transactional
    fun updateRule(
        id: Long,
        command: UpdateRuleCommand,
    ): CategoryRule {
        val existing =
            categoryRuleRepository.findById(id)
                ?: throw DomainException.CategoryRuleNotFound(id)

        // 테마 변경 시 존재 확인
        if (command.themeId != null && command.themeId != existing.themeId) {
            themeRepository.findById(command.themeId)
                ?: throw DomainException.ThemeNotFound(command.themeId)
        }

        val newConfig =
            if (command.keywords != null ||
                command.matchField != null ||
                command.matchMode != null ||
                command.caseSensitive != null ||
                command.sourceIds != null ||
                command.aiPrompt != null
            ) {
                buildConfig(existing, command)
            } else {
                null
            }

        val updated =
            existing.update(
                name = command.name,
                description = command.description,
                themeId = command.themeId,
                priority = command.priority,
                config = newConfig,
            )

        return categoryRuleRepository.save(updated)
    }

    /**
     * 규칙 삭제
     */
    @Transactional
    fun deleteRule(id: Long) {
        val rule =
            categoryRuleRepository.findById(id)
                ?: throw DomainException.CategoryRuleNotFound(id)
        // 운영 사고 방지 — 활성 규칙은 비활성화 후 삭제하도록 강제 (CLS-003 / handoff §4.1 followup-cls)
        if (rule.isActive) {
            throw DomainException.CategoryRuleStillActive(id)
        }
        categoryRuleRepository.deleteById(id)
    }

    /**
     * 규칙 활성/비활성 토글
     */
    @Transactional
    fun toggleRule(id: Long): CategoryRule {
        val rule =
            categoryRuleRepository.findById(id)
                ?: throw DomainException.CategoryRuleNotFound(id)
        val toggled = rule.toggle()
        return categoryRuleRepository.save(toggled)
    }

    private fun buildConfig(
        existing: CategoryRule,
        command: UpdateRuleCommand,
    ): RuleConfig =
        when (existing.ruleType) {
            RuleType.KEYWORD -> {
                val currentConfig =
                    existing.config as? RuleConfig.KeywordConfig
                        ?: RuleConfig.KeywordConfig(emptyList())
                RuleConfig.KeywordConfig(
                    keywords = command.keywords ?: currentConfig.keywords,
                    matchField = command.matchField ?: currentConfig.matchField,
                    matchMode = command.matchMode ?: currentConfig.matchMode,
                    caseSensitive = command.caseSensitive ?: currentConfig.caseSensitive,
                )
            }
            RuleType.SOURCE_BASED -> {
                val currentConfig =
                    existing.config as? RuleConfig.SourceBasedConfig
                        ?: RuleConfig.SourceBasedConfig(emptyList())
                RuleConfig.SourceBasedConfig(
                    sourceIds = command.sourceIds ?: currentConfig.sourceIds,
                )
            }
            RuleType.AI_PROMPT -> {
                val currentConfig =
                    existing.config as? RuleConfig.AiPromptConfig
                        ?: RuleConfig.AiPromptConfig("")
                RuleConfig.AiPromptConfig(
                    prompt = command.aiPrompt ?: currentConfig.prompt,
                    model = command.aiModel ?: currentConfig.model,
                    threshold = command.aiThreshold ?: currentConfig.threshold,
                )
            }
        }
}
