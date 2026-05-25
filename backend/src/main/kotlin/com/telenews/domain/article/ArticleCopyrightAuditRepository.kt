package com.telenews.domain.article

import java.time.Instant

interface ArticleCopyrightAuditRepository {
    fun save(audit: ArticleCopyrightAudit): ArticleCopyrightAudit

    fun findByArticleId(articleId: Long): ArticleCopyrightAudit?

    fun findExpiredBefore(
        cutoff: Instant,
        limit: Int,
    ): List<ArticleCopyrightAudit>

    fun deleteByArticleId(articleId: Long)

    fun countByTier(): Map<String, Long>
}
