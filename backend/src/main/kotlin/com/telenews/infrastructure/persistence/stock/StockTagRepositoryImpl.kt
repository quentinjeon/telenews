package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.StockTag
import com.telenews.domain.stock.StockTagRepository
import org.springframework.stereotype.Component

@Component
class StockTagRepositoryImpl(
    private val jpaRepository: StockTagJpaRepository,
) : StockTagRepository {
    override fun findByArticleId(articleId: Long): List<StockTag> = jpaRepository.findAllByArticleId(articleId).map { it.toDomain() }

    override fun findByArticleIds(articleIds: List<Long>): List<StockTag> =
        if (articleIds.isEmpty()) {
            emptyList()
        } else {
            jpaRepository.findAllByArticleIdIn(articleIds).map { it.toDomain() }
        }

    override fun findByStockId(stockId: Long): List<StockTag> = jpaRepository.findAllByStockId(stockId).map { it.toDomain() }

    override fun save(stockTag: StockTag): StockTag = jpaRepository.save(StockTagEntity.fromDomain(stockTag)).toDomain()

    override fun saveAll(stockTags: List<StockTag>): List<StockTag> =
        jpaRepository.saveAll(stockTags.map { StockTagEntity.fromDomain(it) }).map { it.toDomain() }

    override fun deleteByArticleIdAndStockId(
        articleId: Long,
        stockId: Long,
    ) = jpaRepository.deleteByArticleIdAndStockId(articleId, stockId)

    override fun deleteByArticleId(articleId: Long) = jpaRepository.deleteAllByArticleId(articleId)

    override fun existsByArticleIdAndStockId(
        articleId: Long,
        stockId: Long,
    ): Boolean = jpaRepository.existsByArticleIdAndStockId(articleId, stockId)
}
