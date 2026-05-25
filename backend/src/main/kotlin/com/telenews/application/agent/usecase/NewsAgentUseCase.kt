package com.telenews.application.agent.usecase

import com.telenews.domain.agent.*
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.Sentiment
import com.telenews.domain.stock.StockRepository
import com.telenews.domain.stock.StockTagRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * 뉴스 에이전트 UseCase
 * - 종목 관련 뉴스/공시/리서치를 분석하여 시그널 생성
 * - 입력: articles, article_stock_tags, disclosure_details, research_details
 * - 출력: AgentSignal (NEWS_AGENT)
 */
@Service
@Transactional(readOnly = true)
class NewsAgentUseCase(
    private val articleRepository: ArticleRepository,
    private val stockRepository: StockRepository,
    private val stockTagRepository: StockTagRepository,
    private val signalRepository: AgentSignalRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 뉴스 기반 시그널 생성
     */
    @Transactional
    fun generateSignal(
        stockCode: String,
        days: Int = 7,
    ): AgentSignal {
        val endDate = LocalDate.now()
        val startDate = endDate.minusDays(days.toLong())

        log.info("NewsAgent 시그널 생성: code={}, period=[{}~{}]", stockCode, startDate, endDate)

        // 종목 관련 기사 조회 (stock_tags를 통해)
        val stock = stockRepository.findByCode(stockCode)
        if (stock == null) {
            return createNeutralSignal(stockCode, startDate, endDate, "종목 정보 없음")
        }
        val stockTags = stockTagRepository.findByStockId(stock.id!!)
        val articleIds = stockTags.map { it.articleId }

        if (articleIds.isEmpty()) {
            return createNeutralSignal(stockCode, startDate, endDate, "관련 뉴스 없음")
        }

        val articles =
            articleIds
                .mapNotNull { articleRepository.findById(it) }
                .filter { it.status.isPublished() }

        val factors = mutableListOf<SignalFactor>()
        var totalScore = BigDecimal.ZERO
        var factorCount = 0

        // 1. 뉴스 감성 분석
        val newsArticles = articles.filter { it.contentType == ContentType.NEWS }
        if (newsArticles.isNotEmpty()) {
            val sentimentScore = calculateSentimentScore(newsArticles)
            totalScore = totalScore.add(sentimentScore.multiply(BigDecimal("0.30")))
            factorCount++
            factors.add(
                SignalFactor.createNewsFactor(
                    factorName = "뉴스 감성 분석 (${newsArticles.size}건)",
                    factorScore = sentimentScore,
                    description = "최근 ${days}일 뉴스 감성 종합",
                    factorType = FactorType.NEWS_SENTIMENT,
                ),
            )
        }

        // 2. 공시 영향 분석
        val disclosureArticles = articles.filter { it.contentType == ContentType.DISCLOSURE }
        if (disclosureArticles.isNotEmpty()) {
            val disclosureScore = calculateDisclosureScore(disclosureArticles)
            totalScore = totalScore.add(disclosureScore.multiply(BigDecimal("0.40")))
            factorCount++
            factors.add(
                SignalFactor.createNewsFactor(
                    factorName = "공시 영향 분석 (${disclosureArticles.size}건)",
                    factorScore = disclosureScore,
                    description = "최근 ${days}일 공시 영향도",
                    factorType = FactorType.DISCLOSURE_IMPACT,
                ),
            )
        }

        // 3. 리서치 의견 분석
        val researchArticles = articles.filter { it.contentType == ContentType.RESEARCH }
        if (researchArticles.isNotEmpty()) {
            val researchScore = calculateResearchScore(researchArticles)
            totalScore = totalScore.add(researchScore.multiply(BigDecimal("0.30")))
            factorCount++
            factors.add(
                SignalFactor.createNewsFactor(
                    factorName = "리서치 의견 분석 (${researchArticles.size}건)",
                    factorScore = researchScore,
                    description = "최근 ${days}일 증권사 의견",
                    factorType = FactorType.RESEARCH_OPINION,
                ),
            )
        }

        // 4. 뉴스 볼륨 팩터
        val volumeFactor = calculateVolumeScore(articles.size, days)
        factors.add(
            SignalFactor.createNewsFactor(
                factorName = "뉴스 볼륨 (${articles.size}건/${days}일)",
                factorScore = volumeFactor,
                description = "뉴스 빈도 기반 관심도",
                factorType = FactorType.NEWS_VOLUME,
            ),
        )

        val finalScore = if (factorCount > 0) totalScore else BigDecimal.ZERO
        val confidence = calculateConfidence(articles.size, factorCount)

        val rationale = buildRationale(newsArticles.size, disclosureArticles.size, researchArticles.size, finalScore)

        val signal =
            AgentSignal.create(
                stockCode = stockCode,
                agentType = AgentType.NEWS_AGENT,
                score = finalScore,
                confidence = confidence,
                rationale = rationale,
                dataWindowStart = startDate,
                dataWindowEnd = endDate,
                factors = factors,
            )

        return signalRepository.save(signal)
    }

    private fun calculateSentimentScore(articles: List<Article>): BigDecimal {
        if (articles.isEmpty()) return BigDecimal.ZERO
        val sentimentValues =
            articles.map { article ->
                when (article.sentiment) {
                    Sentiment.POSITIVE -> 50.0
                    Sentiment.NEGATIVE -> -50.0
                    Sentiment.NEUTRAL -> 0.0
                } * article.importanceScore
            }
        val avg = sentimentValues.average()
        return BigDecimal(avg).setScale(2, RoundingMode.HALF_UP)
    }

    private fun calculateDisclosureScore(articles: List<Article>): BigDecimal {
        if (articles.isEmpty()) return BigDecimal.ZERO
        val scores =
            articles.map { article ->
                val importance = article.importanceScore
                when {
                    importance >= 0.8 -> 60.0
                    importance >= 0.5 -> 20.0
                    else -> 5.0
                }
            }
        return BigDecimal(scores.average()).setScale(2, RoundingMode.HALF_UP)
    }

    private fun calculateResearchScore(articles: List<Article>): BigDecimal {
        if (articles.isEmpty()) return BigDecimal.ZERO
        val scores =
            articles.map { article ->
                when (article.sentiment) {
                    Sentiment.POSITIVE -> 40.0
                    Sentiment.NEGATIVE -> -40.0
                    Sentiment.NEUTRAL -> 0.0
                }
            }
        return BigDecimal(scores.average()).setScale(2, RoundingMode.HALF_UP)
    }

    private fun calculateVolumeScore(
        articleCount: Int,
        days: Int,
    ): BigDecimal {
        val dailyAvg = articleCount.toDouble() / days
        val score =
            when {
                dailyAvg >= 5 -> 15.0 // 고빈도
                dailyAvg >= 2 -> 5.0 // 중빈도
                dailyAvg >= 0.5 -> 0.0 // 정상
                else -> -5.0 // 저빈도 (관심 부족)
            }
        return BigDecimal(score).setScale(2, RoundingMode.HALF_UP)
    }

    private fun calculateConfidence(
        articleCount: Int,
        factorCount: Int,
    ): BigDecimal {
        val dataScore =
            when {
                articleCount >= 10 -> 0.4
                articleCount >= 5 -> 0.3
                articleCount >= 2 -> 0.2
                else -> 0.1
            }
        val diversityScore = factorCount * 0.15
        return BigDecimal(minOf(dataScore + diversityScore, 1.0)).setScale(2, RoundingMode.HALF_UP)
    }

    private fun buildRationale(
        newsCount: Int,
        disclosureCount: Int,
        researchCount: Int,
        score: BigDecimal,
    ): String {
        val signalLabel = SignalType.fromScore(score.toDouble()).displayName
        return buildString {
            append("[$signalLabel] ")
            append("최근 뉴스 ${newsCount}건, 공시 ${disclosureCount}건, 리서치 ${researchCount}건 분석. ")
            if (disclosureCount > 0) append("주요 공시가 포함되어 있어 영향도 반영. ")
            if (newsCount > 5) append("뉴스 빈도가 높아 시장 관심도 증가 추세.")
        }
    }

    private fun createNeutralSignal(
        stockCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        reason: String,
    ): AgentSignal =
        AgentSignal
            .create(
                stockCode = stockCode,
                agentType = AgentType.NEWS_AGENT,
                score = BigDecimal.ZERO,
                confidence = BigDecimal("0.10"),
                rationale = "[관망] $reason",
                dataWindowStart = startDate,
                dataWindowEnd = endDate,
            ).let { signalRepository.save(it) }
}
