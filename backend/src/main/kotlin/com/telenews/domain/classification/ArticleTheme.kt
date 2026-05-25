package com.telenews.domain.classification

import java.time.Instant

/**
 * 도메인 엔티티: 아티클-테마 매핑
 * - 기사가 어떤 테마에 분류되었는지 기록
 * - tagged_by: AI 자동, ADMIN 수동, RULE 규칙 기반
 * - confidence: 분류 신뢰도 (0.0~1.0)
 */
data class ArticleTheme(
    val id: Long? = null,
    val articleId: Long,
    val themeId: Long,
    val taggedBy: TaggedBy = TaggedBy.RULE,
    val confidence: Double = 1.0,
    val ruleId: Long? = null,
    val createdAt: Instant = Instant.now(),
) {
    companion object {
        fun createFromRule(
            articleId: Long,
            themeId: Long,
            ruleId: Long,
            confidence: Double = 1.0,
        ): ArticleTheme =
            ArticleTheme(
                articleId = articleId,
                themeId = themeId,
                taggedBy = TaggedBy.RULE,
                confidence = confidence.coerceIn(0.0, 1.0),
                ruleId = ruleId,
            )

        fun createByAdmin(
            articleId: Long,
            themeId: Long,
        ): ArticleTheme =
            ArticleTheme(
                articleId = articleId,
                themeId = themeId,
                taggedBy = TaggedBy.ADMIN,
                confidence = 1.0,
            )
    }
}

/**
 * 태깅 주체
 */
enum class TaggedBy(
    val displayName: String,
) {
    AI("AI 자동"),
    ADMIN("관리자 수동"),
    RULE("규칙 기반"),
}
