package com.telenews.domain.classification

/**
 * 분류 규칙 Repository 포트 (인터페이스)
 * - 도메인 레이어에 정의, 인프라 레이어에서 구현
 */
interface CategoryRuleRepository {
    fun findById(id: Long): CategoryRule?

    fun findAll(): List<CategoryRule>

    fun findAllActive(): List<CategoryRule>

    fun findByThemeId(themeId: Long): List<CategoryRule>

    fun findAllActiveOrderByPriority(): List<CategoryRule>

    fun save(rule: CategoryRule): CategoryRule

    fun deleteById(id: Long)

    fun existsByName(name: String): Boolean
}
