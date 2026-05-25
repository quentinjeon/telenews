package com.telenews.domain.embedding

/**
 * 임베딩 Repository 포트
 */
interface ArticleEmbeddingRepository {
    fun findByArticleId(articleId: Long): ArticleEmbedding?

    fun findByArticleIds(articleIds: List<Long>): List<ArticleEmbedding>

    fun save(embedding: ArticleEmbedding): ArticleEmbedding

    fun saveAll(embeddings: List<ArticleEmbedding>): List<ArticleEmbedding>

    fun deleteByArticleId(articleId: Long)

    fun existsByArticleId(articleId: Long): Boolean

    fun countByModel(model: String): Long
}
