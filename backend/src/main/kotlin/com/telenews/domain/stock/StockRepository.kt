package com.telenews.domain.stock

/**
 * 종목 Repository 포트
 */
interface StockRepository {
    fun findById(id: Long): Stock?

    fun findByCode(code: String): Stock?

    fun findByNameContaining(name: String): List<Stock>

    fun findAll(): List<Stock>

    fun findAllActive(): List<Stock>

    fun findByMarket(market: Market): List<Stock>

    fun save(stock: Stock): Stock

    fun saveAll(stocks: List<Stock>): List<Stock>

    fun existsByCode(code: String): Boolean
}
