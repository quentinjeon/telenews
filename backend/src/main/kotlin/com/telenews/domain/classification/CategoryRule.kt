package com.telenews.domain.classification

import java.time.Instant

/**
 * 도메인 엔티티: 카테고리 분류 규칙
 * - 관리자가 설정한 규칙에 따라 기사를 테마에 자동 분류
 * - 키워드 매칭, 소스 기반, AI 프롬프트(향후) 지원
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class CategoryRule(
    val id: Long? = null,
    val name: String,
    val description: String? = null,
    val ruleType: RuleType,
    val themeId: Long,
    val priority: Int = 100,
    val isActive: Boolean = true,
    val config: RuleConfig,
    val matchCount: Long = 0,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * 규칙 정보 수정
     */
    fun update(
        name: String? = null,
        description: String? = null,
        themeId: Long? = null,
        priority: Int? = null,
        config: RuleConfig? = null,
    ): CategoryRule =
        copy(
            name = name ?: this.name,
            description = description ?: this.description,
            themeId = themeId ?: this.themeId,
            priority = priority ?: this.priority,
            config = config ?: this.config,
            updatedAt = Instant.now(),
        )

    /**
     * 활성화
     */
    fun activate(): CategoryRule = copy(isActive = true, updatedAt = Instant.now())

    /**
     * 비활성화
     */
    fun deactivate(): CategoryRule = copy(isActive = false, updatedAt = Instant.now())

    /**
     * 활성/비활성 토글
     */
    fun toggle(): CategoryRule = copy(isActive = !isActive, updatedAt = Instant.now())

    /**
     * 매칭 횟수 증가
     */
    fun incrementMatchCount(count: Int = 1): CategoryRule =
        copy(
            matchCount = matchCount + count,
            updatedAt = Instant.now(),
        )

    /**
     * 기사 제목/본문에 대해 이 규칙이 매칭되는지 검사
     */
    fun matches(
        title: String,
        content: String,
        sourceId: Long?,
    ): Boolean {
        if (!isActive) return false

        return when (ruleType) {
            RuleType.KEYWORD -> matchesKeyword(title, content)
            RuleType.SOURCE_BASED -> matchesSource(sourceId)
            RuleType.AI_PROMPT -> false // Phase 2
        }
    }

    private fun matchesKeyword(
        title: String,
        content: String,
    ): Boolean {
        val keywordConfig = config as? RuleConfig.KeywordConfig ?: return false
        val target =
            when (keywordConfig.matchField) {
                MatchField.TITLE_ONLY -> title
                MatchField.CONTENT_ONLY -> content
                MatchField.TITLE_AND_CONTENT -> "$title $content"
            }

        val searchTarget = if (keywordConfig.caseSensitive) target else target.lowercase()
        val keywords =
            if (keywordConfig.caseSensitive) {
                keywordConfig.keywords
            } else {
                keywordConfig.keywords.map { it.lowercase() }
            }

        return when (keywordConfig.matchMode) {
            MatchMode.OR -> keywords.any { searchTarget.contains(it) }
            MatchMode.AND -> keywords.all { searchTarget.contains(it) }
        }
    }

    private fun matchesSource(sourceId: Long?): Boolean {
        val sourceConfig = config as? RuleConfig.SourceBasedConfig ?: return false
        return sourceId != null && sourceId in sourceConfig.sourceIds
    }

    companion object {
        fun createKeywordRule(
            name: String,
            description: String? = null,
            themeId: Long,
            priority: Int = 100,
            keywords: List<String>,
            matchField: MatchField = MatchField.TITLE_AND_CONTENT,
            matchMode: MatchMode = MatchMode.OR,
            caseSensitive: Boolean = false,
        ): CategoryRule =
            CategoryRule(
                name = name,
                description = description,
                ruleType = RuleType.KEYWORD,
                themeId = themeId,
                priority = priority,
                config =
                    RuleConfig.KeywordConfig(
                        keywords = keywords,
                        matchField = matchField,
                        matchMode = matchMode,
                        caseSensitive = caseSensitive,
                    ),
            )

        fun createSourceBasedRule(
            name: String,
            description: String? = null,
            themeId: Long,
            priority: Int = 100,
            sourceIds: List<Long>,
        ): CategoryRule =
            CategoryRule(
                name = name,
                description = description,
                ruleType = RuleType.SOURCE_BASED,
                themeId = themeId,
                priority = priority,
                config = RuleConfig.SourceBasedConfig(sourceIds = sourceIds),
            )
    }
}

/**
 * 분류 규칙 타입
 */
enum class RuleType(
    val displayName: String,
) {
    KEYWORD("키워드 매칭"),
    SOURCE_BASED("소스 기반"),
    AI_PROMPT("AI 프롬프트"),
    ;

    companion object {
        fun fromString(value: String): RuleType = entries.find { it.name.equals(value, ignoreCase = true) } ?: KEYWORD
    }
}

/**
 * 규칙 설정 (sealed class로 타입별 구조화)
 */
sealed class RuleConfig {
    /**
     * 키워드 매칭 설정
     */
    data class KeywordConfig(
        val keywords: List<String>,
        val matchField: MatchField = MatchField.TITLE_AND_CONTENT,
        val matchMode: MatchMode = MatchMode.OR,
        val caseSensitive: Boolean = false,
    ) : RuleConfig()

    /**
     * 소스 기반 설정
     */
    data class SourceBasedConfig(
        val sourceIds: List<Long>,
    ) : RuleConfig()

    /**
     * AI 프롬프트 설정 (Phase 2)
     */
    data class AiPromptConfig(
        val prompt: String,
        val model: String = "gpt-4o-mini",
        val threshold: Double = 0.7,
    ) : RuleConfig()
}

/**
 * 키워드 매칭 대상 필드
 */
enum class MatchField(
    val displayName: String,
) {
    TITLE_ONLY("제목만"),
    CONTENT_ONLY("본문만"),
    TITLE_AND_CONTENT("제목+본문"),
}

/**
 * 키워드 매칭 모드
 */
enum class MatchMode(
    val displayName: String,
) {
    OR("OR (하나라도 포함)"),
    AND("AND (모두 포함)"),
}
