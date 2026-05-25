package com.telenews.infrastructure.persistence.feed

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface PublishRuleJpaRepository : JpaRepository<PublishRuleEntity, Long> {
    fun findAllByIsActiveTrueOrderByPriorityAsc(): List<PublishRuleEntity>

    fun findAllByOrderByPriorityAsc(): List<PublishRuleEntity>
}
