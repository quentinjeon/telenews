package com.telenews.application.agent.usecase

import com.telenews.domain.agent.*
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.stock.StockRepository
import com.telenews.domain.user.DecisionType
import com.telenews.domain.user.UserDecisionRepository
import com.telenews.domain.user.UserPortfolioRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * 포트폴리오 에이전트 UseCase
 * - 사용자 보유 종목/매매 이력 기반 리스크 분석 시그널 생성
 * - 입력: user_portfolios, user_decisions, stock_prices
 * - 출력: AgentSignal (PORTFOLIO_AGENT)
 */
@Service
@Transactional(readOnly = true)
class PortfolioAgentUseCase(
    private val portfolioRepository: UserPortfolioRepository,
    private val decisionRepository: UserDecisionRepository,
    private val stockRepository: StockRepository,
    private val stockPriceRepository: StockPriceRepository,
    private val signalRepository: AgentSignalRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 포트폴리오 기반 시그널 생성
     */
    @Transactional
    fun generateSignal(
        userId: Long,
        stockCode: String,
    ): AgentSignal {
        log.info("PortfolioAgent 시그널 생성: userId={}, code={}", userId, stockCode)

        val stock =
            stockRepository.findByCode(stockCode)
                ?: throw DomainException.StockNotFound(stockCode)

        val factors = mutableListOf<SignalFactor>()
        var totalScore = BigDecimal.ZERO

        // 1. 포지션 분석 (가중치 35%)
        val allPortfolios = portfolioRepository.findByUserId(userId)
        val position = portfolioRepository.findByUserIdAndStockCode(userId, stockCode)
        val positionScore = analyzePosition(position, allPortfolios)
        totalScore = totalScore.add(positionScore.multiply(BigDecimal("0.35")))
        factors.add(
            SignalFactor.createPortfolioFactor(
                factorName = "포지션 분석",
                factorScore = positionScore,
                description = describePosition(position),
                factorType = FactorType.POSITION_SIZE,
            ),
        )

        // 2. 리스크 비율 분석 (가중치 30%)
        val riskScore = analyzeRisk(position, allPortfolios, stockCode)
        totalScore = totalScore.add(riskScore.multiply(BigDecimal("0.30")))
        factors.add(
            SignalFactor.createPortfolioFactor(
                factorName = "리스크 비율",
                factorScore = riskScore,
                description = describeRisk(position, allPortfolios),
                factorType = FactorType.RISK_RATIO,
            ),
        )

        // 3. 매매 이력 분석 (가중치 20%)
        val decisions = decisionRepository.findByUserIdAndStockCode(userId, stockCode)
        val historyScore = analyzeHistory(decisions)
        totalScore = totalScore.add(historyScore.multiply(BigDecimal("0.20")))
        factors.add(
            SignalFactor.createPortfolioFactor(
                factorName = "매매 이력 (${decisions.size}건)",
                factorScore = historyScore,
                description = describeHistory(decisions),
                factorType = FactorType.TRADING_HISTORY,
            ),
        )

        // 4. 섹터 집중도 분석 (가중치 15%)
        val sectorScore = analyzeSectorConcentration(allPortfolios, stockCode)
        totalScore = totalScore.add(sectorScore.multiply(BigDecimal("0.15")))
        factors.add(
            SignalFactor.createPortfolioFactor(
                factorName = "섹터 집중도",
                factorScore = sectorScore,
                description = "포트폴리오 내 동일 종목 비중 분석",
                factorType = FactorType.SECTOR_CONCENTRATION,
            ),
        )

        val confidence = calculatePortfolioConfidence(position, decisions.size)
        val rationale = buildPortfolioRationale(position, decisions.size, totalScore)

        val signal =
            AgentSignal.create(
                stockCode = stockCode,
                agentType = AgentType.PORTFOLIO_AGENT,
                score = totalScore,
                confidence = confidence,
                rationale = rationale,
                userId = userId,
                factors = factors,
            )

        return signalRepository.save(signal)
    }

    // === 포지션 분석 ===
    private fun analyzePosition(
        position: com.telenews.domain.user.UserPortfolio?,
        allPortfolios: List<com.telenews.domain.user.UserPortfolio>,
    ): BigDecimal {
        if (position == null) {
            return BigDecimal("10") // 미보유 → 진입 가능 (약간 긍정)
        }

        val totalValue = allPortfolios.sumOf { it.quantity.toLong() * it.avgBuyPrice }
        val positionValue = position.quantity.toLong() * position.avgBuyPrice

        if (totalValue == 0L) return BigDecimal.ZERO

        val positionRatio = positionValue.toDouble() / totalValue
        return when {
            positionRatio > 0.4 -> BigDecimal("-30") // 과집중 → 매도
            positionRatio > 0.25 -> BigDecimal("-15") // 높은 비중
            positionRatio > 0.1 -> BigDecimal.ZERO // 적정 비중
            positionRatio > 0.05 -> BigDecimal("10") // 낮은 비중 → 추가 매수 여력
            else -> BigDecimal("20") // 매우 낮은 비중
        }
    }

    private fun describePosition(position: com.telenews.domain.user.UserPortfolio?): String {
        if (position == null) return "미보유 종목 — 신규 진입 가능"
        return "보유 ${position.quantity}주, 평균가 ${position.avgBuyPrice}원"
    }

    // === 리스크 분석 ===
    private fun analyzeRisk(
        position: com.telenews.domain.user.UserPortfolio?,
        allPortfolios: List<com.telenews.domain.user.UserPortfolio>,
        stockCode: String,
    ): BigDecimal {
        if (position == null) return BigDecimal("5") // 미보유 → 리스크 없음

        // 현재가 기반 손익률 확인
        val today = LocalDate.now()
        val latestPrice =
            stockPriceRepository
                .findByCodeAndDateRange(
                    stockCode,
                    today.minusDays(5),
                    today,
                ).lastOrNull()

        if (latestPrice == null) return BigDecimal.ZERO

        val pnlPct = position.calcPnlPct(latestPrice.closePrice)
        return when {
            pnlPct < -15.0 -> BigDecimal("-35") // 큰 손실 → 손절 고려
            pnlPct < -5.0 -> BigDecimal("-15") // 소폭 손실
            pnlPct > 30.0 -> BigDecimal("-20") // 큰 이익 → 차익 실현 고려
            pnlPct > 15.0 -> BigDecimal("-5") // 이익 실현 구간
            else -> BigDecimal.ZERO // 중립
        }
    }

    private fun describeRisk(
        position: com.telenews.domain.user.UserPortfolio?,
        allPortfolios: List<com.telenews.domain.user.UserPortfolio>,
    ): String {
        if (position == null) return "미보유 — 리스크 없음"
        val totalStocks = allPortfolios.size
        return "포트폴리오 ${totalStocks}종목 보유 중"
    }

    // === 매매 이력 분석 ===
    private fun analyzeHistory(decisions: List<com.telenews.domain.user.UserDecision>): BigDecimal {
        if (decisions.isEmpty()) return BigDecimal.ZERO

        val recentDecisions = decisions.take(10)
        val buyCount = recentDecisions.count { it.decisionType == DecisionType.BUY }
        val sellCount = recentDecisions.count { it.decisionType == DecisionType.SELL }

        // 최근 결과 분석
        val resultDecisions = recentDecisions.filter { it.resultPnlPct != null }
        val avgPnl =
            if (resultDecisions.isNotEmpty()) {
                resultDecisions.mapNotNull { it.resultPnlPct?.toDouble() }.average()
            } else {
                0.0
            }

        return when {
            avgPnl > 5.0 -> BigDecimal("15") // 최근 수익률 좋음
            avgPnl < -5.0 -> BigDecimal("-15") // 최근 수익률 나쁨
            buyCount > sellCount * 2 -> BigDecimal("-10") // 과도한 매수
            sellCount > buyCount * 2 -> BigDecimal("10") // 과도한 매도 후 반등 여력
            else -> BigDecimal.ZERO
        }
    }

    private fun describeHistory(decisions: List<com.telenews.domain.user.UserDecision>): String {
        if (decisions.isEmpty()) return "매매 이력 없음"
        val buyCount = decisions.count { it.decisionType == DecisionType.BUY }
        val sellCount = decisions.count { it.decisionType == DecisionType.SELL }
        return "매수 ${buyCount}건, 매도 ${sellCount}건 기록"
    }

    // === 섹터 집중도 분석 ===
    private fun analyzeSectorConcentration(
        allPortfolios: List<com.telenews.domain.user.UserPortfolio>,
        stockCode: String,
    ): BigDecimal {
        if (allPortfolios.isEmpty()) return BigDecimal.ZERO
        if (allPortfolios.size <= 2) return BigDecimal("-10") // 소수 종목 집중
        return BigDecimal.ZERO // 기본: 중립 (Phase 8+ 에서 섹터별 상세 분석)
    }

    // === 신뢰도 계산 ===
    private fun calculatePortfolioConfidence(
        position: com.telenews.domain.user.UserPortfolio?,
        decisionCount: Int,
    ): BigDecimal {
        var conf = 0.2 // 기본
        if (position != null) conf += 0.3 // 보유 데이터 존재
        if (decisionCount >= 5) conf += 0.2
        if (decisionCount >= 10) conf += 0.1
        return BigDecimal(minOf(conf, 1.0)).setScale(2, RoundingMode.HALF_UP)
    }

    // === 종합 근거 ===
    private fun buildPortfolioRationale(
        position: com.telenews.domain.user.UserPortfolio?,
        decisionCount: Int,
        score: BigDecimal,
    ): String {
        val signalLabel = SignalType.fromScore(score.toDouble()).displayName
        return buildString {
            append("[$signalLabel] ")
            if (position != null) {
                append("보유 ${position.quantity}주(평균 ${position.avgBuyPrice}원). ")
            } else {
                append("미보유 종목. ")
            }
            append("매매 이력 ${decisionCount}건 분석.")
        }
    }
}
