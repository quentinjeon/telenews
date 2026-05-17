package com.telenews.infrastructure.persistence.feed

import com.telenews.domain.article.PublishRule
import com.telenews.domain.article.PublishRuleRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
class PublishRuleRepositoryImpl(
    private val jpaRepository: PublishRuleJpaRepository,
) : PublishRuleRepository {

    override fun findAll(): List<PublishRule> =
        jpaRepository.findAllByOrderByPriorityAsc().map { it.toDomain() }

    override fun findAllActive(): List<PublishRule> =
        jpaRepository.findAllByIsActiveTrueOrderByPriorityAsc().map { it.toDomain() }

    override fun findById(id: Long): PublishRule? =
        jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun save(rule: PublishRule): PublishRule =
        jpaRepository.save(PublishRuleEntity.fromDomain(rule)).toDomain()

    override fun deleteById(id: Long) =
        jpaRepository.deleteById(id)
}
