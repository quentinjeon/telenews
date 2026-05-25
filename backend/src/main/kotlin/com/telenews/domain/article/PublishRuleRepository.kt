package com.telenews.domain.article

/**
 * 자동 발행 규칙 Repository 포트
 */
interface PublishRuleRepository {
    fun findAll(): List<PublishRule>

    fun findAllActive(): List<PublishRule>

    fun findById(id: Long): PublishRule?

    fun save(rule: PublishRule): PublishRule

    fun deleteById(id: Long)
}
