package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.Market
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface StockJpaRepository : JpaRepository<StockEntity, Long> {
    fun findByCode(code: String): StockEntity?

    fun findByNameContaining(name: String): List<StockEntity>

    fun findAllByIsActive(isActive: Boolean): List<StockEntity>

    fun findAllByMarket(market: Market): List<StockEntity>

    fun existsByCode(code: String): Boolean
}
