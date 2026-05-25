package com.telenews.domain.stock

/**
 * 아티클-종목 태그 Repository 포트
 */
interface StockTagRepository {
    fun findByArticleId(articleId: Long): List<StockTag>

    fun findByArticleIds(articleIds: List<Long>): List<StockTag>

    fun findByStockId(stockId: Long): List<StockTag>

    fun save(stockTag: StockTag): StockTag

    fun saveAll(stockTags: List<StockTag>): List<StockTag>

    fun deleteByArticleIdAndStockId(
        articleId: Long,
        stockId: Long,
    )

    fun deleteByArticleId(articleId: Long)

    fun existsByArticleIdAndStockId(
        articleId: Long,
        stockId: Long,
    ): Boolean
}
