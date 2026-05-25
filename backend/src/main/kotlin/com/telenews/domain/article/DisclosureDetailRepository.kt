package com.telenews.domain.article

import java.time.Instant
import java.time.LocalDate

/**
 * 공시 상세 Repository 포트 (인터페이스)
 */
interface DisclosureDetailRepository {
    fun findByArticleId(articleId: Long): DisclosureDetail?

    fun findByArticleIds(articleIds: Collection<Long>): List<DisclosureDetail>

    fun findByDartRceptNo(dartRceptNo: String): DisclosureDetail?

    fun save(detail: DisclosureDetail): DisclosureDetail

    fun existsByDartRceptNo(dartRceptNo: String): Boolean

    fun deleteByArticleId(articleId: Long)

    /**
     * 동일 종목 + filing_date 윈도우 내 공시 — 정정공시 원본 탐지용.
     */
    fun findByStockCodeAndFilingDateBetween(
        stockCode: String,
        from: LocalDate,
        to: LocalDate,
    ): List<DisclosureDetail>

    /**
     * 종목 오염 모니터링 — 한 DISCLOSURE 클러스터에 서로 다른 종목 멤버가 2개 이상 섞인 케이스.
     * P0-1 가드 추가 후에도 우회 경로(예: 기존 contaminated 클러스터 잔존, 룰 외 흡수)가 있는지 감시용.
     * @return 오염된 클러스터 정보 (없으면 빈 리스트)
     */
    fun findContaminatedDisclosureClusters(
        since: Instant,
        limit: Int = 50,
    ): List<DisclosureClusterContamination>
}

/**
 * 종목 오염 감지 결과 — 한 클러스터 안에 여러 종목이 섞여 있는 경우의 정보.
 */
data class DisclosureClusterContamination(
    val clusterId: Long,
    val distinctStockCount: Int,
    val stockCodes: String, // 콤마 구분
    val stockNames: String, // 콤마 구분
    val memberCount: Int,
)
