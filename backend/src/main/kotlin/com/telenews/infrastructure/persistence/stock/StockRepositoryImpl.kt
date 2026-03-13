package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.Market
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
class StockRepositoryImpl(
    private val jpaRepository: StockJpaRepository,
) : StockRepository {

    override fun findById(id: Long): Stock? =
        jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun findByCode(code: String): Stock? =
        jpaRepository.findByCode(code)?.toDomain()

    override fun findByNameContaining(name: String): List<Stock> =
        jpaRepository.findByNameContaining(name).map { it.toDomain() }

    override fun findAll(): List<Stock> =
        jpaRepository.findAll().map { it.toDomain() }

    override fun findAllActive(): List<Stock> =
        jpaRepository.findAllByIsActive(true).map { it.toDomain() }

    override fun findByMarket(market: Market): List<Stock> =
        jpaRepository.findAllByMarket(market).map { it.toDomain() }

    override fun save(stock: Stock): Stock =
        jpaRepository.save(StockEntity.fromDomain(stock)).toDomain()

    override fun saveAll(stocks: List<Stock>): List<Stock> =
        jpaRepository.saveAll(stocks.map { StockEntity.fromDomain(it) }).map { it.toDomain() }

    override fun existsByCode(code: String): Boolean =
        jpaRepository.existsByCode(code)
}
