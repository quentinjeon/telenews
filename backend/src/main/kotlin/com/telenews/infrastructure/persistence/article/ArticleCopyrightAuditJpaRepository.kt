package com.telenews.infrastructure.persistence.article

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface ArticleCopyrightAuditJpaRepository : JpaRepository<ArticleCopyrightAuditEntity, Long> {
    fun findByArticleId(articleId: Long): ArticleCopyrightAuditEntity?

    fun deleteByArticleId(articleId: Long)

    @Query(
        "SELECT a FROM ArticleCopyrightAuditEntity a " +
            "WHERE a.retentionExpiresAt IS NOT NULL AND a.retentionExpiresAt < :cutoff " +
            "ORDER BY a.retentionExpiresAt ASC",
    )
    fun findExpiredBefore(
        @Param("cutoff") cutoff: Instant,
    ): List<ArticleCopyrightAuditEntity>

    @Query("SELECT a.policyTier AS tier, COUNT(a) AS cnt FROM ArticleCopyrightAuditEntity a GROUP BY a.policyTier")
    fun countByTier(): List<Array<Any>>
}
