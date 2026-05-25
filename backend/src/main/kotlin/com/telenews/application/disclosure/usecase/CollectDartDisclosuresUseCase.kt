package com.telenews.application.disclosure.usecase

import com.telenews.application.disclosure.port.DartCollectorPort
import com.telenews.application.disclosure.port.DartDisclosureItemDto
import com.telenews.application.stock.usecase.CollectIntradayPricesUseCase
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.article.DisclosureTypeWeights
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockRepository
import com.telenews.domain.stock.StockTag
import com.telenews.domain.stock.StockTagRepository
import com.telenews.domain.stock.TagSource
import com.telenews.infrastructure.stock.NaverFinanceIntradayClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneId

/**
 * DART 전자공시 수집 UseCase
 *
 * - DartCollectorPort (포트)를 통해 DART 공시 수집
 * - dart_rcept_no 기반 중복 방지
 * - 상장사 공시만 수집 (종목코드 있는 것)
 * - 중요도 HIGH 공시 자동 발행 (AUTO_PUBLISHED)
 * - 종목 자동 태깅 (StockTag)
 */
@Service
class CollectDartDisclosuresUseCase(
    private val dartCollectorPort: DartCollectorPort,
    private val articleRepository: ArticleRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
    private val channelRepository: ChannelRepository,
    private val stockRepository: StockRepository,
    private val stockTagRepository: StockTagRepository,
    private val autoPublishSettings: DartAutoPublishSettings,
    private val collectIntradayPricesUseCase: CollectIntradayPricesUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 오늘 날짜의 공시 수집
     */
    @Transactional
    fun collectTodayDisclosures(): DartCollectionResult =
        collectDisclosures(
            beginDate = LocalDate.now(),
            endDate = LocalDate.now(),
        )

    /**
     * 지정 기간의 공시 수집
     *
     * @param beginDate 시작일
     * @param endDate 종료일
     * @param stockCode 특정 종목코드 (null이면 전체)
     */
    @Transactional
    fun collectDisclosures(
        beginDate: LocalDate = LocalDate.now(),
        endDate: LocalDate = LocalDate.now(),
        stockCode: String? = null,
    ): DartCollectionResult {
        if (!dartCollectorPort.isConfigured()) {
            log.warn("DART API Key 미설정 — 수집 건너뜀")
            return DartCollectionResult.empty("DART API Key가 설정되지 않았습니다.")
        }

        log.info("===== DART 공시 수집 시작: $beginDate ~ $endDate (stockCode=$stockCode) =====")

        // DART 소스 채널 조회 또는 생성
        val dartChannel = getOrCreateDartChannel()

        val settings = dartCollectorPort.getCollectionSettings()
        var totalCollected = 0
        var totalSkipped = 0
        var totalErrors = 0
        var totalAutoPublished = 0
        val errors = mutableListOf<String>()

        // 복수 페이지 조회
        val maxPages = settings.pageCount
        for (pageNo in 1..maxPages) {
            try {
                val response =
                    dartCollectorPort.getDisclosureList(
                        beginDate = beginDate,
                        endDate = endDate,
                        pageNo = pageNo,
                        pageCount = 100,
                    )

                if (response.status != "000" || response.items.isEmpty()) {
                    if (pageNo == 1) {
                        log.info("DART API 조회 결과 없음: status=${response.status}, message=${response.message}")
                    }
                    break
                }

                // 상장사 공시만 필터링
                val listedDisclosures = response.items.filter { it.isListed() }
                log.info("DART 페이지 $pageNo: ${response.items.size}건 중 상장사 ${listedDisclosures.size}건")

                for (item in listedDisclosures) {
                    try {
                        val result = processDisclosureItem(item, dartChannel, settings.autoPublishHighImpact)
                        when (result) {
                            ProcessResult.COLLECTED -> totalCollected++
                            ProcessResult.AUTO_PUBLISHED -> {
                                totalCollected++
                                totalAutoPublished++
                            }
                            ProcessResult.SKIPPED -> totalSkipped++
                            ProcessResult.ERROR -> totalErrors++
                        }
                    } catch (e: Exception) {
                        totalErrors++
                        errors.add("[${item.corpName}] ${item.reportNm}: ${e.message}")
                        log.error("공시 처리 실패: ${item.rceptNo} — ${e.message}", e)
                    }
                }

                // 마지막 페이지면 종료
                if (pageNo >= response.totalPage) {
                    break
                }
            } catch (e: Exception) {
                errors.add("[페이지 $pageNo] ${e.message}")
                log.error("DART 페이지 $pageNo 조회 실패: ${e.message}", e)
                break
            }
        }

        log.info("===== DART 공시 수집 완료: 수집 ${totalCollected}건, 중복 ${totalSkipped}건, 자동발행 ${totalAutoPublished}건, 오류 ${totalErrors}건 =====")

        return DartCollectionResult(
            totalCollected = totalCollected,
            totalSkipped = totalSkipped,
            totalAutoPublished = totalAutoPublished,
            totalErrors = totalErrors,
            errors = errors,
            dailyApiCallCount = dartCollectorPort.getDailyApiCallCount(),
            beginDate = beginDate.toString(),
            endDate = endDate.toString(),
        )
    }

    /**
     * 수집 진행 상황 콜백을 포함한 수집 (Job Service용)
     */
    @Transactional
    fun collectWithProgress(
        onProgress: ((DartCollectionProgress) -> Unit)?,
        beginDate: LocalDate = LocalDate.now(),
        endDate: LocalDate = LocalDate.now(),
    ): DartCollectionResult {
        if (!dartCollectorPort.isConfigured()) {
            log.warn("DART API Key 미설정 — 수집 건너뜀")
            return DartCollectionResult.empty("DART API Key가 설정되지 않았습니다.")
        }

        val dartChannel = getOrCreateDartChannel()
        val settings = dartCollectorPort.getCollectionSettings()
        var totalCollected = 0
        var totalSkipped = 0
        var totalErrors = 0
        var totalAutoPublished = 0
        val errors = mutableListOf<String>()

        val maxPages = settings.pageCount

        for (pageNo in 1..maxPages) {
            onProgress?.invoke(
                DartCollectionProgress(
                    totalPages = maxPages,
                    processedPages = pageNo - 1,
                    currentPage = pageNo,
                    collectedSoFar = totalCollected,
                ),
            )

            try {
                val response =
                    dartCollectorPort.getDisclosureList(
                        beginDate = beginDate,
                        endDate = endDate,
                        pageNo = pageNo,
                        pageCount = 100,
                    )

                if (response.status != "000" || response.items.isEmpty()) {
                    break
                }

                val listedDisclosures = response.items.filter { it.isListed() }
                for (item in listedDisclosures) {
                    try {
                        when (processDisclosureItem(item, dartChannel, settings.autoPublishHighImpact)) {
                            ProcessResult.COLLECTED -> totalCollected++
                            ProcessResult.AUTO_PUBLISHED -> {
                                totalCollected++
                                totalAutoPublished++
                            }
                            ProcessResult.SKIPPED -> totalSkipped++
                            ProcessResult.ERROR -> totalErrors++
                        }
                    } catch (e: Exception) {
                        totalErrors++
                        errors.add("[${item.corpName}] ${e.message}")
                    }
                }

                if (pageNo >= response.totalPage) break
            } catch (e: Exception) {
                errors.add("[페이지 $pageNo] ${e.message}")
                break
            }
        }

        onProgress?.invoke(
            DartCollectionProgress(
                totalPages = maxPages,
                processedPages = maxPages,
                currentPage = null,
                collectedSoFar = totalCollected,
            ),
        )

        return DartCollectionResult(
            totalCollected = totalCollected,
            totalSkipped = totalSkipped,
            totalAutoPublished = totalAutoPublished,
            totalErrors = totalErrors,
            errors = errors,
            dailyApiCallCount = dartCollectorPort.getDailyApiCallCount(),
            beginDate = beginDate.toString(),
            endDate = endDate.toString(),
        )
    }

    // ==================
    // Private 메서드
    // ==================

    private enum class ProcessResult {
        COLLECTED,
        AUTO_PUBLISHED,
        SKIPPED,
        ERROR,
    }

    /**
     * 단일 공시 항목 처리
     * 1. dart_rcept_no 중복 체크
     * 2. Article 생성 (DRAFT)
     * 3. DisclosureDetail 생성
     * 4. 종목 자동 태깅 (StockTag)
     * 5. 중요도 HIGH → 자동 발행 (AUTO_PUBLISHED) — 런타임 설정 기반
     */
    private fun processDisclosureItem(
        item: DartDisclosureItemDto,
        dartChannel: Channel,
        @Suppress("UNUSED_PARAMETER") autoPublishHighImpact: Boolean,
    ): ProcessResult {
        // 1. 중복 체크: dart_rcept_no 기반
        if (disclosureDetailRepository.existsByDartRceptNo(item.rceptNo)) {
            return ProcessResult.SKIPPED
        }

        // content_hash 기반 추가 중복 체크
        val contentHash = generateContentHash(item)
        if (articleRepository.existsByContentHash(contentHash)) {
            return ProcessResult.SKIPPED
        }

        // 2. Article 생성
        val importanceScore = item.estimateImportanceScore()
        val article =
            Article
                .createFromDisclosure(
                    channelId = dartChannel.id!!,
                    title = "[${item.corpName}] ${item.reportNm}",
                    content = buildDisclosureContent(item),
                    originalUrl = item.documentUrl(),
                    contentHash = contentHash,
                ).copy(
                    importanceScore = importanceScore,
                    // 공시는 별도 카테고리로 분리 — 일반 뉴스 카테고리(경제/주식)에 섞이지 않도록 명시적 할당
                    category = ArticleCategory.DISCLOSURE,
                )

        val savedArticle = articleRepository.save(article)

        // 3. DisclosureDetail 생성 — 유형별 가중치 사전으로 impactLevel/impactDirection 자동 채움
        val classifiedType = item.classifyDisclosureType()
        val disclosureDetail =
            DisclosureDetail.create(
                articleId = savedArticle.id!!,
                dartRceptNo = item.rceptNo,
                dartCorpCode = item.corpCode,
                disclosureType = classifiedType,
                filingDate = item.filingDate(),
                reporterName = item.flrNm.ifBlank { null },
                stockCode = item.stockCode.trim().ifBlank { null },
                stockName = item.corpName.ifBlank { null },
                impactLevel = DisclosureTypeWeights.impactLevelFor(classifiedType),
                impactDirection = DisclosureTypeWeights.directionHintFor(classifiedType),
            )
        disclosureDetailRepository.save(disclosureDetail)

        // 4. 종목 자동 태깅
        tagStock(savedArticle, item)

        // 4-1. 분봉 lazy-fetch hook — 공시 종목의 발행시각 ±30분 분봉을 즉시 적재.
        //      이게 있어야 RecomputeClusterIntradayImpactUseCase 가 캐시 hit 으로 임팩트 계산 가능.
        //      실패는 swallow (수집 사이클의 진행을 막지 않음).
        //      참고: eval/2026-05-24-pipeline-audit.md §2.6
        try {
            fetchIntradayHook(item, savedArticle)
        } catch (e: Exception) {
            log.debug("분봉 lazy-fetch 실패 (무시): code={}, error={}", item.stockCode, e.message)
        }

        // 5. 중요도 HIGH → 자동 발행 (런타임 설정 기반)
        val autoPublishEnabled = autoPublishSettings.isEnabled()
        val threshold = autoPublishSettings.getImportanceThreshold()
        if (autoPublishEnabled && importanceScore >= threshold && savedArticle.status.canAutoPublish()) {
            val autoPublished = savedArticle.autoPublish()
            articleRepository.save(autoPublished)
            log.info("공시 자동 발행: [${item.corpName}] ${item.reportNm} (중요도: $importanceScore, 임계값: $threshold)")
            return ProcessResult.AUTO_PUBLISHED
        }

        return ProcessResult.COLLECTED
    }

    /**
     * 분봉 lazy-fetch hook — 공시 종목의 발행시각 ±30분 분봉을 캐시에 미리 적재.
     * - 한국 종목(KOSPI/KOSDAQ)만 Naver Finance 호출 (미국 종목은 일단 스킵)
     * - 적재 실패는 swallow (호출자에서 try-catch)
     */
    private fun fetchIntradayHook(
        item: DartDisclosureItemDto,
        savedArticle: Article,
    ) {
        val stockCode = item.stockCode.trim()
        if (stockCode.isBlank()) return
        val stock = stockRepository.findByCode(stockCode) ?: return
        if (!NaverFinanceIntradayClient.supports(stock.market)) return // 미국/코넥스는 일단 스킵

        val publishedAt =
            (savedArticle.publishedAt ?: savedArticle.createdAt)
                .atZone(SEOUL_ZONE)
                .toLocalDateTime()
        val from = publishedAt.minusMinutes(30)
        val to = publishedAt.plusMinutes(30)
        collectIntradayPricesUseCase.ensureRange(
            stockCode = stockCode,
            market = stock.market,
            interval = IntradayInterval.MIN_1,
            from = from,
            to = to,
        )
    }

    /**
     * 종목 자동 태깅
     * - 종목코드로 stocks 테이블에서 종목 조회
     * - 없으면 신규 종목 등록
     * - article_stock_tags에 태그 생성
     */
    private fun tagStock(
        article: Article,
        item: DartDisclosureItemDto,
    ) {
        val stockCode = item.stockCode.trim()
        if (stockCode.isBlank()) return

        try {
            // 종목 조회 또는 신규 등록
            val stock =
                stockRepository.findByCode(stockCode)
                    ?: stockRepository.save(
                        Stock.create(
                            code = stockCode,
                            name = item.corpName,
                            dartCorpCode = item.corpCode,
                        ),
                    )

            // 이미 태깅되어 있으면 스킵
            if (stockTagRepository.existsByArticleIdAndStockId(article.id!!, stock.id!!)) {
                return
            }

            // 공시는 종목과 100% 관련 → relevance 1.0, confidence 1.0 (DART_CODE)
            stockTagRepository.save(
                StockTag.create(
                    articleId = article.id,
                    stockId = stock.id,
                    relevance = 1.0,
                    confidence = 1.0,
                    matchMethod = com.telenews.domain.instrument.MatchMethod.DART_CODE,
                    taggedBy = TagSource.AI,
                ),
            )
        } catch (e: Exception) {
            log.warn("종목 태깅 실패: ${item.stockCode} — ${e.message}")
        }
    }

    /**
     * DART 소스 채널 조회 또는 생성
     */
    private fun getOrCreateDartChannel(): Channel {
        val existingChannels = channelRepository.findActiveBySourceType(SourceType.DART)
        if (existingChannels.isNotEmpty()) {
            return existingChannels.first()
        }

        // DART 채널 자동 생성
        val dartChannel = Channel.createDartSource()
        val saved = channelRepository.save(dartChannel)
        log.info("DART 소스 채널 자동 생성: id=${saved.id}")
        return saved
    }

    /**
     * 공시 내용 텍스트 빌드
     */
    private fun buildDisclosureContent(item: DartDisclosureItemDto): String =
        buildString {
            appendLine("공시 제목: ${item.reportNm}")
            appendLine("회사명: ${item.corpName}")
            if (item.stockCode.isNotBlank()) {
                appendLine("종목코드: ${item.stockCode.trim()}")
            }
            appendLine("접수번호: ${item.rceptNo}")
            appendLine("접수일자: ${item.rceptDt}")
            appendLine("공시 제출인: ${item.flrNm}")
            if (item.rm.isNotBlank()) {
                appendLine("비고: ${item.rm}")
            }
            appendLine("공시 유형: ${item.classifyDisclosureType()}")
            appendLine("원문 URL: ${item.documentUrl()}")
        }

    /**
     * 콘텐츠 해시 생성 (SHA-256)
     * - dart_rcept_no 기반으로 유일성 보장
     */
    private fun generateContentHash(item: DartDisclosureItemDto): String {
        val content = "DART:${item.rceptNo}"
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(content.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")
    }
}

// ==================
// DTOs
// ==================

/**
 * DART 수집 결과
 */
data class DartCollectionResult(
    val totalCollected: Int,
    val totalSkipped: Int,
    val totalAutoPublished: Int,
    val totalErrors: Int,
    val errors: List<String>,
    val dailyApiCallCount: Int,
    val beginDate: String,
    val endDate: String,
    val message: String? = null,
) {
    companion object {
        fun empty(message: String? = null): DartCollectionResult =
            DartCollectionResult(
                totalCollected = 0,
                totalSkipped = 0,
                totalAutoPublished = 0,
                totalErrors = 0,
                errors = emptyList(),
                dailyApiCallCount = 0,
                beginDate = LocalDate.now().toString(),
                endDate = LocalDate.now().toString(),
                message = message,
            )
    }
}

/**
 * DART 수집 진행 상황
 */
data class DartCollectionProgress(
    val totalPages: Int = 0,
    val processedPages: Int = 0,
    val currentPage: Int? = null,
    val collectedSoFar: Int = 0,
)
