package com.telenews.infrastructure.persistence.classification

import org.springframework.data.jpa.repository.JpaRepository

/**
 * CategoryRule Spring Data JPA Repository
 */
interface CategoryRuleJpaRepository : JpaRepository<CategoryRuleEntity, Long> {
    fun findAllByIsActiveTrue(): List<CategoryRuleEntity>

    fun findAllByThemeId(themeId: Long): List<CategoryRuleEntity>

    fun findAllByIsActiveTrueOrderByPriorityAsc(): List<CategoryRuleEntity>

    fun existsByName(name: String): Boolean
}
