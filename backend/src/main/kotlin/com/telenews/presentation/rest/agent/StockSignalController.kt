package com.telenews.presentation.rest.agent

import com.telenews.application.agent.dto.*
import com.telenews.application.agent.service.TechnicalIndicatorService
import com.telenews.application.agent.usecase.*
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.agent.SignalFactorRepository
import com.telenews.domain.agent.TechnicalIndicatorRepository
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

/**
 * 에이전트 기반 종목 시그널 API
 * - 3개 에이전트(News, Chart, Portfolio) 개별/통합 시그널
 * - 기술적 지표 조회
 * - 시그널 이력 조회
 */
@Tag(name = "Stock Signals", description = "에이전트 기반 종목 시그널 API")
@RestController
@RequestMapping("/api/v1/stocks")
class StockSignalController(
    private val signalAggregator: SignalAggregatorUseCase,
    private val newsAgent: NewsAgentUseCase,
    private val chartAgent: ChartAgentUseCase,
    private val portfolioAgent: PortfolioAgentUseCase,
    private val signalRepository: AgentSignalRepository,
    private val factorRepository: SignalFactorRepository,
    private val indicatorRepository: TechnicalIndicatorRepository,
    private val indicatorService: TechnicalIndicatorService,
) {
    /**
     * 종합 시그널 생성 (3개 에이전트 통합)
     * POST /api/v1/stocks/{code}/signals/generate
     */
    @Operation(summary = "종합 시그널 생성 (NewsAgent + ChartAgent + PortfolioAgent 통합)")
    @PostMapping("/{code}/signals/generate")
    fun generateAggregatedSignal(
        @PathVariable
        @Parameter(description = "종목코드 (예: 005930)", required = true)
        code: String,
        @RequestBody request: GenerateSignalRequest,
    ): ResponseEntity<ApiResponse<AggregatedSignalResponse>> {
        val userId = request.userId ?: 1L // TODO: JWT에서 userId 추출 (Phase 4)
        val result = signalAggregator.generateAggregatedSignal(userId, code)
        return ResponseEntity.ok(ApiResponse.success(AggregatedSignalResponse.from(result)))
    }

    /**
     * 뉴스 에이전트 시그널 단독 생성
     * POST /api/v1/stocks/{code}/signals/news
     */
    @Operation(summary = "뉴스 에이전트 시그널 생성")
    @PostMapping("/{code}/signals/news")
    fun generateNewsSignal(
        @PathVariable code: String,
        @RequestParam(defaultValue = "7") days: Int,
    ): ResponseEntity<ApiResponse<AgentSignalResponse>> {
        val signal = newsAgent.generateSignal(code, days)
        val factors = factorRepository.findBySignalId(signal.id!!)
        return ResponseEntity.ok(ApiResponse.success(AgentSignalResponse.from(signal, factors)))
    }

    /**
     * 차트 에이전트 시그널 단독 생성
     * POST /api/v1/stocks/{code}/signals/chart
     */
    @Operation(summary = "차트 에이전트 시그널 생성")
    @PostMapping("/{code}/signals/chart")
    fun generateChartSignal(
        @PathVariable code: String,
    ): ResponseEntity<ApiResponse<AgentSignalResponse>> {
        val signal = chartAgent.generateSignal(code)
        val factors = factorRepository.findBySignalId(signal.id!!)
        return ResponseEntity.ok(ApiResponse.success(AgentSignalResponse.from(signal, factors)))
    }

    /**
     * 포트폴리오 에이전트 시그널 단독 생성
     * POST /api/v1/stocks/{code}/signals/portfolio
     */
    @Operation(summary = "포트폴리오 에이전트 시그널 생성")
    @PostMapping("/{code}/signals/portfolio")
    fun generatePortfolioSignal(
        @PathVariable code: String,
        @RequestBody request: GenerateSignalRequest,
    ): ResponseEntity<ApiResponse<AgentSignalResponse>> {
        val userId = request.userId ?: 1L
        val signal = portfolioAgent.generateSignal(userId, code)
        val factors = factorRepository.findBySignalId(signal.id!!)
        return ResponseEntity.ok(ApiResponse.success(AgentSignalResponse.from(signal, factors)))
    }

    /**
     * 종목별 시그널 이력 조회
     * GET /api/v1/stocks/{code}/signals
     */
    @Operation(summary = "종목별 시그널 이력 조회")
    @GetMapping("/{code}/signals")
    fun getSignalHistory(
        @PathVariable code: String,
        @RequestParam(required = false)
        @Parameter(description = "에이전트 유형 필터: NEWS_AGENT, CHART_AGENT, PORTFOLIO_AGENT, AGGREGATED")
        agentType: String?,
    ): ResponseEntity<ApiResponse<List<AgentSignalResponse>>> {
        // 종목코드 기반 시그널 이력 조회
        val signals = signalRepository.findLatestByStockCode(code, 50)
        val filtered =
            if (agentType != null) {
                signals.filter { it.agentType.name == agentType.uppercase() }
            } else {
                signals
            }

        val responses =
            filtered.map { signal ->
                val factors = factorRepository.findBySignalId(signal.id!!)
                AgentSignalResponse.from(signal, factors)
            }
        return ResponseEntity.ok(ApiResponse.success(responses))
    }

    /**
     * 기술적 지표 조회
     * GET /api/v1/stocks/{code}/indicators
     */
    @Operation(summary = "기술적 지표 조회 (RSI, MACD, 볼린저, 이동평균)")
    @GetMapping("/{code}/indicators")
    fun getTechnicalIndicators(
        @PathVariable code: String,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(description = "기준일 (기본: 오늘)")
        date: LocalDate?,
    ): ResponseEntity<ApiResponse<TechnicalIndicatorResponse>> {
        val tradeDate = date ?: LocalDate.now()
        val indicator =
            indicatorRepository.findByStockCodeAndDate(code, tradeDate)
                ?: indicatorService.calculateAndSave(code, tradeDate)

        if (indicator == null) {
            return ResponseEntity.ok(ApiResponse.error("INDICATOR_NOT_FOUND", "기술적 지표 계산 불가 (데이터 부족)"))
        }

        return ResponseEntity.ok(ApiResponse.success(TechnicalIndicatorResponse.from(indicator)))
    }

    /**
     * 기술적 지표 기간별 조회 (차트 오버레이용)
     * GET /api/v1/stocks/{code}/indicators/range
     */
    @Operation(summary = "기술적 지표 기간별 조회 (차트 오버레이용)")
    @GetMapping("/{code}/indicators/range")
    fun getIndicatorRange(
        @PathVariable code: String,
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        startDate: LocalDate,
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        endDate: LocalDate,
    ): ResponseEntity<ApiResponse<List<TechnicalIndicatorResponse>>> {
        val indicators = indicatorRepository.findByStockCodeAndDateRange(code, startDate, endDate)
        val responses = indicators.map { TechnicalIndicatorResponse.from(it) }
        return ResponseEntity.ok(ApiResponse.success(responses))
    }
}
