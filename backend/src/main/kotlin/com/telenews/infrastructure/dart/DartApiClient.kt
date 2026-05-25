package com.telenews.infrastructure.dart

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.disclosure.port.DartCollectionSettings
import com.telenews.application.disclosure.port.DartCollectorPort
import com.telenews.application.disclosure.port.DartDisclosureItemDto
import com.telenews.application.disclosure.port.DartDisclosureListResult
import org.slf4j.LoggerFactory
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger

/**
 * DART OpenAPI 클라이언트
 *
 * - `/api/list.json`: 공시 목록 조회 (최신 → 과거 순)
 * - DartCollectorPort 구현체 (어댑터)
 * - 일일 호출 수 카운팅 (20,000건 한도 관리)
 * - 타임아웃 30초, 재시도 2회
 */
@Component
@EnableConfigurationProperties(DartApiProperties::class)
class DartApiClient(
    private val properties: DartApiProperties,
    private val objectMapper: ObjectMapper,
) : DartCollectorPort {
    private val log = LoggerFactory.getLogger(javaClass)

    private val httpClient: HttpClient =
        HttpClient
            .newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build()

    /** 오늘의 API 호출 수 (자정에 리셋) */
    private val dailyApiCallCount = AtomicInteger(0)

    /** 마지막 리셋 날짜 */
    @Volatile
    private var lastResetDate: LocalDate = LocalDate.now()

    companion object {
        private const val MAX_RETRIES = 2
        private const val RETRY_DELAY_MS = 1000L
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd")
    }

    // ============================
    // DartCollectorPort 구현
    // ============================

    override fun getDisclosureList(
        beginDate: LocalDate,
        endDate: LocalDate,
        corpCode: String?,
        pageNo: Int,
        pageCount: Int,
    ): DartDisclosureListResult {
        if (!properties.isConfigured()) {
            log.warn("DART API Key가 설정되지 않았습니다. 수집을 건너뜁니다.")
            return DartDisclosureListResult.empty()
        }

        checkAndResetDailyCount()

        if (dailyApiCallCount.get() >= properties.collection.maxDailyApiCalls) {
            log.warn("DART API 일일 호출 한도(${properties.collection.maxDailyApiCalls})에 도달했습니다.")
            return DartDisclosureListResult.empty()
        }

        val url = buildListUrl(beginDate, endDate, corpCode, pageNo, pageCount)
        val response = executeWithRetry(url)

        // Infrastructure DTO → Port DTO 변환
        return response.toPortResult()
    }

    override fun getDailyApiCallCount(): Int {
        checkAndResetDailyCount()
        return dailyApiCallCount.get()
    }

    override fun isConfigured(): Boolean = properties.isConfigured()

    override fun getCollectionSettings(): DartCollectionSettings =
        DartCollectionSettings(
            intervalMs = properties.collection.intervalMs,
            maxDailyApiCalls = properties.collection.maxDailyApiCalls,
            autoPublishHighImpact = properties.collection.autoPublishHighImpact,
            pageCount = properties.collection.pageCount,
        )

    // ============================
    // Private 메서드
    // ============================

    private fun buildListUrl(
        beginDate: LocalDate,
        endDate: LocalDate,
        corpCode: String?,
        pageNo: Int,
        pageCount: Int,
    ): String {
        val sb = StringBuilder("${properties.baseUrl}/list.json")
        sb.append("?crtfc_key=${properties.apiKey}")
        sb.append("&bgn_de=${beginDate.format(DATE_FORMAT)}")
        sb.append("&end_de=${endDate.format(DATE_FORMAT)}")
        sb.append("&page_no=$pageNo")
        sb.append("&page_count=$pageCount")
        if (!corpCode.isNullOrBlank()) {
            sb.append("&corp_code=$corpCode")
        }
        return sb.toString()
    }

    private fun executeWithRetry(url: String): DartListResponse {
        var lastException: Exception? = null

        for (attempt in 1..MAX_RETRIES + 1) {
            try {
                val request =
                    HttpRequest
                        .newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", "TeleNews DART Collector/1.0")
                        .timeout(Duration.ofSeconds(30))
                        .GET()
                        .build()

                val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
                dailyApiCallCount.incrementAndGet()

                if (response.statusCode() != 200) {
                    throw RuntimeException("DART API HTTP ${response.statusCode()} 응답")
                }

                val body = response.body()
                val result = objectMapper.readValue(body, DartListResponse::class.java)

                // DART API 상태 코드 확인
                when (result.status) {
                    "000" -> {
                        log.debug("DART API 정상 응답: ${result.list?.size ?: 0}건 (페이지 ${result.pageNo}/${result.totalPage})")
                        return result
                    }
                    "010" -> {
                        log.info("DART API: 등록된 키가 없습니다 (status=010)")
                        return DartListResponse.empty()
                    }
                    "011" -> {
                        log.warn("DART API: 사용할 수 없는 키입니다 (status=011)")
                        return DartListResponse.empty()
                    }
                    "013" -> {
                        log.info("DART API: 조회된 데이터가 없습니다 (status=013)")
                        return DartListResponse.empty()
                    }
                    "020" -> {
                        log.warn("DART API: 요청 제한 초과 (status=020)")
                        return DartListResponse.empty()
                    }
                    else -> {
                        log.warn("DART API 알 수 없는 상태: ${result.status} — ${result.message}")
                        return result
                    }
                }
            } catch (e: Exception) {
                lastException = e
                if (attempt <= MAX_RETRIES) {
                    log.warn("DART API 호출 실패 (시도 $attempt/${MAX_RETRIES + 1}): ${e.message}")
                    Thread.sleep(RETRY_DELAY_MS * attempt)
                }
            }
        }

        log.error("DART API 호출 최종 실패: ${lastException?.message}", lastException)
        return DartListResponse.empty()
    }

    private fun checkAndResetDailyCount() {
        val today = LocalDate.now()
        if (today != lastResetDate) {
            dailyApiCallCount.set(0)
            lastResetDate = today
            log.info("DART API 일일 호출 수 리셋 (날짜: $today)")
        }
    }
}

// ============================
// DART API Response DTOs (Infrastructure 전용)
// ============================

/**
 * DART 공시 목록 API 응답
 * - `/api/list.json` 엔드포인트 응답 구조
 */
data class DartListResponse(
    val status: String = "",
    val message: String = "",
    @JsonProperty("page_no")
    val pageNo: Int = 0,
    @JsonProperty("page_count")
    val pageCount: Int = 0,
    @JsonProperty("total_count")
    val totalCount: Int = 0,
    @JsonProperty("total_page")
    val totalPage: Int = 0,
    val list: List<DartDisclosureItem>? = null,
) {
    companion object {
        fun empty(): DartListResponse = DartListResponse(status = "013", message = "조회된 데이타가 없습니다.")
    }

    /**
     * Infrastructure DTO → Port DTO 변환
     */
    fun toPortResult(): DartDisclosureListResult =
        DartDisclosureListResult(
            status = status,
            message = message,
            pageNo = pageNo,
            totalPage = totalPage,
            totalCount = totalCount,
            items = list?.map { it.toPortDto() } ?: emptyList(),
        )
}

/**
 * DART 개별 공시 항목
 */
data class DartDisclosureItem(
    /** DART 고유번호 (8자리) */
    @JsonProperty("corp_code")
    val corpCode: String = "",
    /** 종목코드 (상장사인 경우 6자리, 비상장사는 공백) */
    @JsonProperty("stock_code")
    val stockCode: String = "",
    /** 정식 회사명 */
    @JsonProperty("corp_name")
    val corpName: String = "",
    /** 종목명 (거래소에서 사용하는 이름) */
    @JsonProperty("corp_cls")
    val corpCls: String = "",
    /** 보고서명 */
    @JsonProperty("report_nm")
    val reportNm: String = "",
    /** 접수번호 (14자리, 중복 방지 키) */
    @JsonProperty("rcept_no")
    val rceptNo: String = "",
    /** 공시 제출인명 */
    @JsonProperty("flr_nm")
    val flrNm: String = "",
    /** 접수일자 (YYYYMMDD) */
    @JsonProperty("rcept_dt")
    val rceptDt: String = "",
    /** 비고 (정정공시 등) */
    @JsonProperty("rm")
    val rm: String = "",
) {
    /**
     * Infrastructure DTO → Port DTO 변환
     */
    fun toPortDto(): DartDisclosureItemDto =
        DartDisclosureItemDto(
            corpCode = corpCode,
            stockCode = stockCode,
            corpName = corpName,
            reportNm = reportNm,
            rceptNo = rceptNo,
            flrNm = flrNm,
            rceptDt = rceptDt,
            rm = rm,
        )
}
