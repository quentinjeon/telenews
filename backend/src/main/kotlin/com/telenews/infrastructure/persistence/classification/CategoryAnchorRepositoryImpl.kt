package com.telenews.infrastructure.persistence.classification

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.classification.CategoryAnchor
import com.telenews.domain.classification.CategoryAnchorRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository

@Repository
interface CategoryAnchorJpaRepository : JpaRepository<CategoryAnchorEntity, Long> {
    fun findByCategory(category: ArticleCategory): CategoryAnchorEntity?

    fun findAllByIsActiveTrue(): List<CategoryAnchorEntity>

    @Query(
        """
        SELECT a FROM CategoryAnchorEntity a
        WHERE a.isActive = true AND a.embeddingStatus = :status
    """,
    )
    fun findByStatus(
        @Param("status") status: String,
    ): List<CategoryAnchorEntity>
}

@Component
class CategoryAnchorRepositoryImpl(
    private val jpa: CategoryAnchorJpaRepository,
) : CategoryAnchorRepository {
    override fun findById(id: Long): CategoryAnchor? = jpa.findById(id).orElse(null)?.toDomain()

    override fun findByCategory(category: ArticleCategory): CategoryAnchor? = jpa.findByCategory(category)?.toDomain()

    override fun findAllActive(): List<CategoryAnchor> = jpa.findAllByIsActiveTrue().map { it.toDomain() }

    override fun findAllReady(): List<CategoryAnchor> = jpa.findByStatus("COMPLETED").map { it.toDomain() }

    override fun findPendingEmbedding(): List<CategoryAnchor> = jpa.findByStatus("PENDING").map { it.toDomain() }

    override fun save(anchor: CategoryAnchor): CategoryAnchor {
        val entity =
            if (anchor.id != null) {
                jpa
                    .findById(anchor.id)
                    .orElseGet { CategoryAnchorEntity.fromDomain(anchor) }
                    .apply {
                        category = anchor.category
                        displayName = anchor.displayName
                        anchorText = anchor.anchorText
                        anchorEmbedding =
                            anchor.anchorEmbedding?.let {
                                com.telenews.infrastructure.persistence.cluster.ArticleClusterEntity
                                    .serializeVector(it)
                            }
                        embeddingStatus = anchor.embeddingStatus.name
                        embeddedAt = anchor.embeddedAt
                        keywordWeight = anchor.keywordWeight
                        embeddingWeight = anchor.embeddingWeight
                        sourceWeight = anchor.sourceWeight
                        aiWeight = anchor.aiWeight
                        isActive = anchor.isActive
                        updatedAt = anchor.updatedAt
                    }
            } else {
                CategoryAnchorEntity.fromDomain(anchor)
            }
        return jpa.save(entity).toDomain()
    }

    override fun saveAll(anchors: List<CategoryAnchor>): List<CategoryAnchor> = anchors.map { save(it) }
}
