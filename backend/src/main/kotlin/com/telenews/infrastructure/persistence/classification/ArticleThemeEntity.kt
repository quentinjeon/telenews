package com.telenews.infrastructure.persistence.classification

import com.telenews.domain.classification.ArticleTheme
import com.telenews.domain.classification.TaggedBy
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 아티클-테마 매핑
 */
@Entity
@Table(name = "article_themes")
class ArticleThemeEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "article_id", nullable = false)
    val articleId: Long,
    @Column(name = "theme_id", nullable = false)
    val themeId: Long,
    @Column(name = "tagged_by", nullable = false, length = 20)
    var taggedBy: String = "RULE",
    @Column(nullable = false)
    var confidence: Double = 1.0,
    @Column(name = "rule_id")
    var ruleId: Long? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): ArticleTheme =
        ArticleTheme(
            id = id,
            articleId = articleId,
            themeId = themeId,
            taggedBy = TaggedBy.valueOf(taggedBy),
            confidence = confidence,
            ruleId = ruleId,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(articleTheme: ArticleTheme): ArticleThemeEntity =
            ArticleThemeEntity(
                id = articleTheme.id,
                articleId = articleTheme.articleId,
                themeId = articleTheme.themeId,
                taggedBy = articleTheme.taggedBy.name,
                confidence = articleTheme.confidence,
                ruleId = articleTheme.ruleId,
                createdAt = articleTheme.createdAt,
            )
    }
}
