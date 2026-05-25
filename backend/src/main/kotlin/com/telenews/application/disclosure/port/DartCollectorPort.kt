package com.telenews.application.disclosure.port

import java.time.LocalDate

/**
 * DART 공시 수집 포트 인터페이스
 *
 * - Application 레이어에서 정의 (포트)
 * - Infrastructure 레이어의 DartApiClient가 구현 (어댑터)
 * - Clean Architecture: application → infrastructure 의존 역전
 */
interface DartCollectorPort {
    /**
     * DART 공시 목록 조회
     *
     * @param beginDate 시작일
     * @param endDate 종료일
     * @param corpCode DART 고유번호 (null이면 전체)
     * @param pageNo 페이지 번호 (1부터 시작)
     * @param pageCount 페이지당 건수 (최대 100)
     * @return 공시 목록 응답
     */
    fun getDisclosureList(
        beginDate: LocalDate = LocalDate.now(),
        endDate: LocalDate = LocalDate.now(),
        corpCode: String? = null,
        pageNo: Int = 1,
        pageCount: Int = 100,
    ): DartDisclosureListResult

    /**
     * 오늘의 API 호출 수 조회
     */
    fun getDailyApiCallCount(): Int

    /**
     * API 키 설정 여부 확인
     */
    fun isConfigured(): Boolean

    /**
     * 수집 설정 조회
     */
    fun getCollectionSettings(): DartCollectionSettings
}

/**
 * DART 공시 목록 조회 결과 (포트 레벨 DTO)
 */
data class DartDisclosureListResult(
    val status: String,
    val message: String,
    val pageNo: Int,
    val totalPage: Int,
    val totalCount: Int,
    val items: List<DartDisclosureItemDto>,
) {
    companion object {
        fun empty(message: String = "조회된 데이타가 없습니다."): DartDisclosureListResult =
            DartDisclosureListResult(
                status = "013",
                message = message,
                pageNo = 0,
                totalPage = 0,
                totalCount = 0,
                items = emptyList(),
            )
    }
}

/**
 * DART 개별 공시 항목 (포트 레벨 DTO)
 */
data class DartDisclosureItemDto(
    val corpCode: String,
    val stockCode: String,
    val corpName: String,
    val reportNm: String,
    val rceptNo: String,
    val flrNm: String,
    val rceptDt: String,
    val rm: String,
) {
    fun isListed(): Boolean = stockCode.isNotBlank() && stockCode.trim().isNotEmpty()

    fun filingDate(): LocalDate? =
        try {
            LocalDate.parse(
                rceptDt,
                java.time.format.DateTimeFormatter
                    .ofPattern("yyyyMMdd"),
            )
        } catch (e: Exception) {
            null
        }

    fun documentUrl(): String = "https://dart.fss.or.kr/dsaf001/main.do?rcpNo=$rceptNo"

    fun classifyDisclosureType(): String {
        val title = reportNm
        return when {
            title.contains("합병") || title.contains("분할") -> "합병/분할"
            title.contains("유상증자") || title.contains("무상증자") -> "증자"
            title.contains("자기주식") -> "자사주"
            title.contains("최대주주") -> "최대주주변경"
            title.contains("사업보고서") || title.contains("분기보고서") || title.contains("반기보고서") -> "정기보고서"
            title.contains("감사보고서") -> "감사보고서"
            title.contains("주요사항보고서") -> "주요사항"
            title.contains("공개매수") -> "공개매수"
            title.contains("전환사채") || title.contains("신주인수권") -> "전환증권"
            title.contains("[정정]") || rm.contains("정정") -> "정정공시"
            title.contains("배당") -> "배당"
            title.contains("매출액") || title.contains("영업이익") || title.contains("실적") -> "실적공시"
            else -> "기타"
        }
    }

    fun estimateImportanceScore(): Double {
        val title = reportNm
        return when {
            title.contains("합병") || title.contains("분할") -> 0.95
            title.contains("최대주주") -> 0.90
            title.contains("상장폐지") -> 0.95
            title.contains("감사의견") && (title.contains("거절") || title.contains("부적정")) -> 0.95
            title.contains("유상증자") -> 0.85
            title.contains("공개매수") -> 0.85
            title.contains("주요사항보고서") -> 0.80
            title.contains("전환사채") || title.contains("신주인수권") -> 0.70
            title.contains("자기주식") -> 0.65
            title.contains("매출액") || title.contains("영업이익") || title.contains("실적") -> 0.60
            title.contains("[정정]") -> 0.55
            title.contains("배당") -> 0.50
            title.contains("사업보고서") || title.contains("분기보고서") || title.contains("반기보고서") -> 0.40
            title.contains("감사보고서") -> 0.35
            else -> 0.30
        }
    }
}

/**
 * DART 수집 설정 (포트 레벨)
 */
data class DartCollectionSettings(
    val intervalMs: Long,
    val maxDailyApiCalls: Int,
    val autoPublishHighImpact: Boolean,
    val pageCount: Int,
)
