package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ArticleCopyrightAudit
import com.telenews.domain.article.ArticleCopyrightAuditRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class ArticleCopyrightAuditRepositoryImpl(
    private val jpa: ArticleCopyrightAuditJpaRepository,
) : ArticleCopyrightAuditRepository {

    override fun save(audit: ArticleCopyrightAudit): ArticleCopyrightAudit {
        val existing = jpa.findByArticleId(audit.articleId)
        val entity = ArticleCopyrightAuditEntity.fromDomain(
            if (existing != null) audit.copy(id = existing.id) else audit,
        )
        return jpa.save(entity).toDomain()
    }

    override fun findByArticleId(articleId: Long): ArticleCopyrightAudit? =
        jpa.findByArticleId(articleId)?.toDomain()

    override fun findExpiredBefore(cutoff: Instant, limit: Int): List<ArticleCopyrightAudit> {
        val all = jpa.findExpiredBefore(cutoff)
        return all.take(limit).map { it.toDomain() }
    }

    override fun deleteByArticleId(articleId: Long) {
        jpa.deleteByArticleId(articleId)
    }

    override fun countByTier(): Map<String, Long> =
        jpa.countByTier().associate { row -> row[0].toString() to (row[1] as Number).toLong() }
}
