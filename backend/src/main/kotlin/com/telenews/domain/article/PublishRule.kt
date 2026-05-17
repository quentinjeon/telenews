package com.telenews.domain.article

import java.time.Instant

/**
 * 자동 발행 규칙 도메인 엔티티
 * - 규칙 조건을 JSON으로 저장하고 Application 레이어에서 평가
 */
data class PublishRule(
    val id: Long? = null,
    val name: String,
    val description: String?,
    val ruleType: PublishRuleType,
    val conditionJson: String,
    val isActive: Boolean = true,
    val priority: Int = 0,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    fun activate(): PublishRule = copy(isActive = true, updatedAt = Instant.now())
    fun deactivate(): PublishRule = copy(isActive = false, updatedAt = Instant.now())
    fun updatePriority(newPriority: Int): PublishRule = copy(priority = newPriority, updatedAt = Instant.now())
}

/**
 * 자동 발행 규칙 유형
 */
enum class PublishRuleType(val displayName: String) {
    SOURCE_RELIABILITY("소스 신뢰도"),
    IMPORTANCE_SCORE("중요도 점수"),
    SOURCE_TYPE("소스 유형"),
    TITLE_CHECK("제목 검증"),
    ;

    companion object {
        fun fromString(value: String): PublishRuleType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: SOURCE_RELIABILITY
    }
}
