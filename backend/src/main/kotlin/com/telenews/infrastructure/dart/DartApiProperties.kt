package com.telenews.infrastructure.dart

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * DART OpenAPI 설정 프로퍼티
 *
 * - API Key: DART 전자공시 시스템 인증키 (https://opendart.fss.or.kr)
 * - 일일 호출 한도: 20,000건
 * - 장중: 3~10분 / 장외: 30분 / 주말: 6시간
 */
@ConfigurationProperties(prefix = "dart")
data class DartApiProperties(
    /** DART OpenAPI 인증키 */
    val apiKey: String = "",

    /** DART OpenAPI 기본 URL */
    val baseUrl: String = "https://opendart.fss.or.kr/api",

    /** 수집 설정 */
    val collection: CollectionSettings = CollectionSettings(),
) {
    data class CollectionSettings(
        /** 수집 주기 (밀리초, 기본 10분) */
        val intervalMs: Long = 600_000,

        /** 일일 최대 API 호출 수 */
        val maxDailyApiCalls: Int = 20_000,

        /** 중요도 HIGH 공시 자동 발행 여부 */
        val autoPublishHighImpact: Boolean = true,

        /** 한 번에 조회할 페이지 수 (각 페이지 100건) */
        val pageCount: Int = 5,
    )

    fun isConfigured(): Boolean = apiKey.isNotBlank()
}
