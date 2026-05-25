package com.telenews.domain.classification

import com.telenews.domain.article.ArticleCategory

/**
 * 카테고리 anchor Repository 포트
 */
interface CategoryAnchorRepository {
    fun findById(id: Long): CategoryAnchor?

    fun findByCategory(category: ArticleCategory): CategoryAnchor?

    fun findAllActive(): List<CategoryAnchor>

    fun findAllReady(): List<CategoryAnchor> // COMPLETED 임베딩만

    fun findPendingEmbedding(): List<CategoryAnchor>

    fun save(anchor: CategoryAnchor): CategoryAnchor

    fun saveAll(anchors: List<CategoryAnchor>): List<CategoryAnchor>
}
