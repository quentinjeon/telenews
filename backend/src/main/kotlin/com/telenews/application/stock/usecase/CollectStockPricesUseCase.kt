package com.telenews.application.stock.usecase

import com.telenews.application.stock.port.StockPriceCollectorPort
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockPrice
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.stock.StockRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/**
 * 주가 수집 유즈케이스
 * - Yahoo Finance에서 OHLCV 일봉 데이터를 수집 → stock_prices 테이블에 저장
 * - 이미 저장된 날짜는 스킵 (중복 방지)
 * - 스케줄러(장 마감 후 18:30)에서 자동 호출
 */
@Service
class CollectStockPricesUseCase(
    private val stockRepository: StockRepository,
    private val stockPriceRepository: StockPriceRepository,
    private val stockPriceCollectorPort: StockPriceCollectorPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 전체 활성 종목 주가 수집
     */
    @Transactional
    fun collectAll(daysBack: Int = 30): CollectionResult {
        val stocks = stockRepository.findAllActive()
        log.info("주가 수집 시작: 종목 {}개, {}일치 데이터", stocks.size, daysBack)

        var totalSaved = 0
        var totalSkipped = 0
        var failedStocks = 0

        for (stock in stocks) {
            val result =
                runCatching { collectForStock(stock, daysBack) }
                    .getOrElse { e ->
                        log.error("종목 주가 수집 실패: code={}, error={}", stock.code, e.message)
                        failedStocks++
                        StockCollectionResult(saved = 0, skipped = 0)
                    }
            totalSaved += result.saved
            totalSkipped += result.skipped
        }

        log.info(
            "주가 수집 완료: 종목={}개, 저장={}건, 스킵={}건, 실패={}개",
            stocks.size,
            totalSaved,
            totalSkipped,
            failedStocks,
        )

        return CollectionResult(
            stockCount = stocks.size,
            saved = totalSaved,
            skipped = totalSkipped,
            failedStocks = failedStocks,
        )
    }

    /**
     * 특정 종목 주가 수집
     */
    @Transactional
    fun collectForStock(
        stock: Stock,
        daysBack: Int = 30,
    ): StockCollectionResult {
        val priceDataList = stockPriceCollectorPort.fetchPrices(stock.code, stock.market, daysBack)

        if (priceDataList.isEmpty()) {
            log.debug("수집된 주가 없음: code={}", stock.code)
            return StockCollectionResult(saved = 0, skipped = 0)
        }

        val toSave = mutableListOf<StockPrice>()

        for (data in priceDataList) {
            if (stockPriceRepository.existsByCodeAndDate(stock.code, data.tradeDate)) continue

            toSave.add(
                StockPrice(
                    stockCode = stock.code,
                    tradeDate = data.tradeDate,
                    openPrice = data.openPrice,
                    highPrice = data.highPrice,
                    lowPrice = data.lowPrice,
                    closePrice = data.closePrice,
                    volume = data.volume,
                    changePct = data.changePct,
                    marketCap = null,
                    market = stock.market.name,
                    source = "YAHOO_FINANCE",
                ),
            )
        }

        if (toSave.isNotEmpty()) {
            stockPriceRepository.saveAll(toSave)
            log.debug("주가 저장 완료: code={}, {}건", stock.code, toSave.size)
        }

        return StockCollectionResult(
            saved = toSave.size,
            skipped = priceDataList.size - toSave.size,
        )
    }

    /**
     * 특정 종목코드로 수집 (관리자 수동 수집용)
     */
    @Transactional
    fun collectByCode(
        stockCode: String,
        daysBack: Int = 365,
    ): StockCollectionResult {
        val stock =
            stockRepository.findByCode(stockCode.uppercase())
                ?: return StockCollectionResult(saved = 0, skipped = 0).also {
                    log.warn("종목 없음: code={}", stockCode)
                }
        return collectForStock(stock, daysBack)
    }

    /**
     * 오늘 날짜 기준 수집 필요 여부 (이미 오늘 데이터가 있으면 스킵)
     */
    private fun needsCollection(stockCode: String): Boolean = !stockPriceRepository.existsByCodeAndDate(stockCode, LocalDate.now())

    data class CollectionResult(
        val stockCount: Int,
        val saved: Int,
        val skipped: Int,
        val failedStocks: Int,
    )

    data class StockCollectionResult(
        val saved: Int,
        val skipped: Int,
    )
}
