package com.telenews.infrastructure.persistence.stock

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface StockTagJpaRepository : JpaRepository<StockTagEntity, Long> {
    fun findAllByArticleId(articleId: Long): List<StockTagEntity>

    fun findAllByArticleIdIn(articleIds: List<Long>): List<StockTagEntity>

    fun findAllByStockId(stockId: Long): List<StockTagEntity>

    fun deleteByArticleIdAndStockId(
        articleId: Long,
        stockId: Long,
    )

    fun deleteAllByArticleId(articleId: Long)

    fun existsByArticleIdAndStockId(
        articleId: Long,
        stockId: Long,
    ): Boolean
}
