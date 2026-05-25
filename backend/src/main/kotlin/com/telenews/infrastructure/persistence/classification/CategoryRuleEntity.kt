package com.telenews.infrastructure.persistence.classification

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.domain.classification.*
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 카테고리 분류 규칙
 */
@Entity
@Table(name = "category_rules")
class CategoryRuleEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, length = 200)
    var name: String,
    @Column(columnDefinition = "TEXT")
    var description: String? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 20)
    var ruleType: RuleType,
    @Column(name = "theme_id", nullable = false)
    var themeId: Long,
    @Column(nullable = false)
    var priority: Int = 100,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(nullable = false, columnDefinition = "JSON")
    var config: String,
    @Column(name = "match_count", nullable = false)
    var matchCount: Long = 0,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): CategoryRule =
        CategoryRule(
            id = id,
            name = name,
            description = description,
            ruleType = ruleType,
            themeId = themeId,
            priority = priority,
            isActive = isActive,
            config = parseConfig(ruleType, config),
            matchCount = matchCount,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        private val mapper = ObjectMapper()

        fun fromDomain(rule: CategoryRule): CategoryRuleEntity =
            CategoryRuleEntity(
                id = rule.id,
                name = rule.name,
                description = rule.description,
                ruleType = rule.ruleType,
                themeId = rule.themeId,
                priority = rule.priority,
                isActive = rule.isActive,
                config = serializeConfig(rule.config),
                matchCount = rule.matchCount,
                createdAt = rule.createdAt,
                updatedAt = rule.updatedAt,
            )

        @Suppress("UNCHECKED_CAST")
        private fun parseConfig(
            ruleType: RuleType,
            json: String,
        ): RuleConfig {
            val map = mapper.readValue(json, Map::class.java) as Map<String, Any>

            return when (ruleType) {
                RuleType.KEYWORD ->
                    RuleConfig.KeywordConfig(
                        keywords = (map["keywords"] as? List<*>)?.map { it.toString() } ?: emptyList(),
                        matchField =
                            MatchField.valueOf(
                                (map["matchField"] as? String) ?: "TITLE_AND_CONTENT",
                            ),
                        matchMode =
                            MatchMode.valueOf(
                                (map["matchMode"] as? String) ?: "OR",
                            ),
                        caseSensitive = (map["caseSensitive"] as? Boolean) ?: false,
                    )
                RuleType.SOURCE_BASED ->
                    RuleConfig.SourceBasedConfig(
                        sourceIds =
                            (map["sourceIds"] as? List<*>)?.mapNotNull {
                                when (it) {
                                    is Number -> it.toLong()
                                    is String -> it.toLongOrNull()
                                    else -> null
                                }
                            } ?: emptyList(),
                    )
                RuleType.AI_PROMPT ->
                    RuleConfig.AiPromptConfig(
                        prompt = (map["prompt"] as? String) ?: "",
                        model = (map["model"] as? String) ?: "gpt-4o-mini",
                        threshold = (map["threshold"] as? Number)?.toDouble() ?: 0.7,
                    )
            }
        }

        private fun serializeConfig(config: RuleConfig): String {
            val map =
                when (config) {
                    is RuleConfig.KeywordConfig ->
                        mapOf(
                            "keywords" to config.keywords,
                            "matchField" to config.matchField.name,
                            "matchMode" to config.matchMode.name,
                            "caseSensitive" to config.caseSensitive,
                        )
                    is RuleConfig.SourceBasedConfig ->
                        mapOf(
                            "sourceIds" to config.sourceIds,
                        )
                    is RuleConfig.AiPromptConfig ->
                        mapOf(
                            "prompt" to config.prompt,
                            "model" to config.model,
                            "threshold" to config.threshold,
                        )
                }
            return mapper.writeValueAsString(map)
        }
    }
}
