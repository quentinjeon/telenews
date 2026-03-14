package com.telenews.infrastructure.persistence.classification

import com.telenews.domain.classification.CategoryRule
import com.telenews.domain.classification.CategoryRuleRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * CategoryRuleRepository 포트의 JPA 구현체
 */
@Component
class CategoryRuleRepositoryImpl(
    private val jpaRepository: CategoryRuleJpaRepository,
) : CategoryRuleRepository {

    override fun findById(id: Long): CategoryRule? =
        jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun findAll(): List<CategoryRule> =
        jpaRepository.findAll().map { it.toDomain() }

    override fun findAllActive(): List<CategoryRule> =
        jpaRepository.findAllByIsActiveTrue().map { it.toDomain() }

    override fun findByThemeId(themeId: Long): List<CategoryRule> =
        jpaRepository.findAllByThemeId(themeId).map { it.toDomain() }

    override fun findAllActiveOrderByPriority(): List<CategoryRule> =
        jpaRepository.findAllByIsActiveTrueOrderByPriorityAsc().map { it.toDomain() }

    override fun save(rule: CategoryRule): CategoryRule {
        val entity = CategoryRuleEntity.fromDomain(rule)
        return jpaRepository.save(entity).toDomain()
    }

    override fun deleteById(id: Long) =
        jpaRepository.deleteById(id)

    override fun existsByName(name: String): Boolean =
        jpaRepository.existsByName(name)
}
