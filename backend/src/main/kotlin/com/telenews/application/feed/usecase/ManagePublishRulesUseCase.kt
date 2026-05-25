package com.telenews.application.feed.usecase

import com.telenews.domain.article.PublishRule
import com.telenews.domain.article.PublishRuleRepository
import com.telenews.domain.article.PublishRuleType
import com.telenews.domain.common.DomainException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 자동 발행 규칙 관리 UseCase (CRUD + 활성/비활성 토글)
 */
@Service
class ManagePublishRulesUseCase(
    private val publishRuleRepository: PublishRuleRepository,
) {
    fun getAllRules(): List<PublishRule> = publishRuleRepository.findAll()

    fun getActiveRules(): List<PublishRule> = publishRuleRepository.findAllActive()

    fun getRuleById(id: Long): PublishRule =
        publishRuleRepository.findById(id)
            ?: throw DomainException.PublishRuleNotFound(id)

    @Transactional
    fun createRule(
        name: String,
        description: String?,
        ruleType: PublishRuleType,
        conditionJson: String,
        priority: Int = 0,
    ): PublishRule {
        val rule =
            PublishRule(
                name = name,
                description = description,
                ruleType = ruleType,
                conditionJson = conditionJson,
                priority = priority,
            )
        return publishRuleRepository.save(rule)
    }

    @Transactional
    fun updateRule(
        id: Long,
        name: String? = null,
        description: String? = null,
        conditionJson: String? = null,
        priority: Int? = null,
    ): PublishRule {
        val existing = getRuleById(id)
        val updated =
            existing.copy(
                name = name ?: existing.name,
                description = description ?: existing.description,
                conditionJson = conditionJson ?: existing.conditionJson,
                priority = priority ?: existing.priority,
            )
        return publishRuleRepository.save(updated)
    }

    @Transactional
    fun toggleActive(id: Long): PublishRule {
        val rule = getRuleById(id)
        val updated = if (rule.isActive) rule.deactivate() else rule.activate()
        return publishRuleRepository.save(updated)
    }

    @Transactional
    fun deleteRule(id: Long) {
        getRuleById(id)
        publishRuleRepository.deleteById(id)
    }
}
