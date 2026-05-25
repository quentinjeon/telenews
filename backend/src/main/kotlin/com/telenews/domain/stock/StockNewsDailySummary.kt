package com.telenews.domain.stock

import java.time.Instant
import java.time.LocalDate

/**
 * 종목별 일일 뉴스 밀도 요약 도메인 엔티티
 * - 차트 위 뉴스 마커 표시용 캐시 데이터
 */
data class StockNewsDailySummary(
    val id: Long? = null,
    val stockCode: String,
    val summaryDate: LocalDate,
    val newsCount: Int = 0,
    val disclosureCount: Int = 0,
    val researchCount: Int = 0,
    val totalCount: Int = 0,
    val positiveCount: Int = 0,
    val negativeCount: Int = 0,
    val neutralCount: Int = 0,
    val topKeywords: List<String> = emptyList(),
    val maxImportance: Double = 0.0,
    val hasHighDisclosure: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * 해당 날짜의 다수 감성(dominant sentiment) 반환
     */
    fun dominantSentiment(): String =
        when {
            positiveCount > negativeCount && positiveCount > neutralCount -> "POSITIVE"
            negativeCount > positiveCount && negativeCount > neutralCount -> "NEGATIVE"
            else -> "NEUTRAL"
        }
}
