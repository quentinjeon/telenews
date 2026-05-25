package com.telenews.infrastructure.persistence.feed

import com.telenews.domain.article.PublishRule
import com.telenews.domain.article.PublishRuleType
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "publish_rules")
class PublishRuleEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, length = 100)
    var name: String,
    @Column(columnDefinition = "TEXT")
    var description: String?,
    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 50)
    var ruleType: PublishRuleType,
    @Column(name = "condition_json", nullable = false, columnDefinition = "JSON")
    var conditionJson: String,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(nullable = false)
    var priority: Int = 0,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): PublishRule =
        PublishRule(
            id = id,
            name = name,
            description = description,
            ruleType = ruleType,
            conditionJson = conditionJson,
            isActive = isActive,
            priority = priority,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(rule: PublishRule): PublishRuleEntity =
            PublishRuleEntity(
                id = rule.id,
                name = rule.name,
                description = rule.description,
                ruleType = rule.ruleType,
                conditionJson = rule.conditionJson,
                isActive = rule.isActive,
                priority = rule.priority,
                createdAt = rule.createdAt,
                updatedAt = rule.updatedAt,
            )
    }
}
