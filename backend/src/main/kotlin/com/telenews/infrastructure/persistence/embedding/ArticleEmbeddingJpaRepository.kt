package com.telenews.infrastructure.persistence.embedding

import com.telenews.domain.embedding.ArticleEmbedding
import com.telenews.domain.embedding.ArticleEmbeddingRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository

@Repository
interface ArticleEmbeddingJpaRepository : JpaRepository<ArticleEmbeddingEntity, Long> {
    fun findAllByArticleIdIn(articleIds: List<Long>): List<ArticleEmbeddingEntity>

    fun existsByArticleId(articleId: Long): Boolean

    fun countByModel(model: String): Long
}

@Component
class ArticleEmbeddingRepositoryImpl(
    private val jpa: ArticleEmbeddingJpaRepository,
) : ArticleEmbeddingRepository {
    override fun findByArticleId(articleId: Long): ArticleEmbedding? = jpa.findById(articleId).orElse(null)?.toDomain()

    override fun findByArticleIds(articleIds: List<Long>): List<ArticleEmbedding> =
        if (articleIds.isEmpty()) {
            emptyList()
        } else {
            jpa.findAllByArticleIdIn(articleIds).map { it.toDomain() }
        }

    override fun save(embedding: ArticleEmbedding): ArticleEmbedding = jpa.save(ArticleEmbeddingEntity.fromDomain(embedding)).toDomain()

    override fun saveAll(embeddings: List<ArticleEmbedding>): List<ArticleEmbedding> =
        jpa.saveAll(embeddings.map { ArticleEmbeddingEntity.fromDomain(it) }).map { it.toDomain() }

    override fun deleteByArticleId(articleId: Long) {
        jpa.deleteById(articleId)
    }

    override fun existsByArticleId(articleId: Long): Boolean = jpa.existsByArticleId(articleId)

    override fun countByModel(model: String): Long = jpa.countByModel(model)
}
