package com.telenews.application.classification.dto

import com.telenews.domain.classification.*

/**
 * 규칙 생성 커맨드 (범용)
 */
data class CreateRuleCommand(
    val name: String,
    val description: String? = null,
    val ruleType: RuleType,
    val themeId: Long,
    val priority: Int? = 100,
    val isActive: Boolean? = true,
    // KEYWORD 전용
    val keywords: List<String>? = null,
    val matchField: MatchField? = null,
    val matchMode: MatchMode? = null,
    val caseSensitive: Boolean? = null,
    // SOURCE_BASED 전용
    val sourceIds: List<Long>? = null,
    // AI_PROMPT 전용 (Phase 2)
    val aiPrompt: String? = null,
    val aiModel: String? = null,
    val aiThreshold: Double? = null,
)

/**
 * 키워드 규칙 생성 커맨드
 */
data class CreateKeywordRuleCommand(
    val name: String,
    val description: String? = null,
    val themeId: Long,
    val priority: Int = 100,
    val keywords: List<String>,
    val matchField: MatchField = MatchField.TITLE_AND_CONTENT,
    val matchMode: MatchMode = MatchMode.OR,
    val caseSensitive: Boolean = false,
)

/**
 * 소스 기반 규칙 생성 커맨드
 */
data class CreateSourceBasedRuleCommand(
    val name: String,
    val description: String? = null,
    val themeId: Long,
    val priority: Int = 100,
    val sourceIds: List<Long>,
)

/**
 * 규칙 수정 커맨드
 */
data class UpdateRuleCommand(
    val name: String? = null,
    val description: String? = null,
    val themeId: Long? = null,
    val priority: Int? = null,
    // KEYWORD 전용
    val keywords: List<String>? = null,
    val matchField: MatchField? = null,
    val matchMode: MatchMode? = null,
    val caseSensitive: Boolean? = null,
    // SOURCE_BASED 전용
    val sourceIds: List<Long>? = null,
    // AI_PROMPT 전용
    val aiPrompt: String? = null,
    val aiModel: String? = null,
    val aiThreshold: Double? = null,
)

/**
 * 분류 실행 결과
 */
data class ClassificationResult(
    val totalProcessed: Int,
    val classified: Int,
    val unclassified: Int,
    val byTheme: Map<String, Int>,
)

/**
 * 분류 통계
 */
data class ClassificationStats(
    val totalRules: Int,
    val activeRules: Int,
    /** 유니크 분류된 기사 수 (article_id 기준 중복 제거) */
    val totalClassified: Long,
    val unclassifiedArticles: Long,
    /** 전체 테마 매핑 수 (1:N — 한 기사가 여러 테마에 매핑되면 중복 카운트) */
    val totalMappings: Long,
    val byTheme: List<ThemeClassificationStat>,
)

/**
 * 테마별 분류 통계
 */
data class ThemeClassificationStat(
    val themeId: Long,
    val themeName: String,
    val ruleCount: Int,
    val classifiedCount: Long,
)
