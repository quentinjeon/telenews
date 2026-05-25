package com.telenews.application.trigger.detector

import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.trigger.Trigger
import com.telenews.domain.trigger.TriggerPayload
import com.telenews.domain.trigger.TriggerType
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * T3 — DART 공시 detector.
 *
 * PRD: Docs/prd/20260525-why-moved-wedge-v2-prd.md §7.3
 *
 * 룰: 종목코드 매칭 + impact_level 화이트리스트 (HIGH/MEDIUM 기본). 공시 본문
 * 다운로드/판단 부담은 V34/V39 backfill 에서 이미 처리됨 — impact_level 컬럼이
 * 채워져 있으면 그걸 신뢰. NULL 이면 skip (보수적).
 *
 * "오늘 발생한" 윈도우는 [windowMinutes] 분. 같은 공시(rceptNo) 가 두 번 발동
 * 하지 않도록 cron sweep 마다 sinceMinutes 윈도우로 한정 — 같은 rceptNo 가
 * 윈도우 안에 있어도 [com.telenews.application.trigger.TriggerDedupCache] 가
 * (user, ticker, T3) 30분 dedup 으로 막는다.
 */
@Component
class DartDisclosureDetector(
    private val disclosureRepo: DisclosureDetailRepository,
    @Value("\${trigger.t3.window-minutes:5}")
    private val windowMinutes: Int,
    @Value("\${trigger.t3.allowed-impact-levels:HIGH,MEDIUM}")
    private val allowedImpactLevels: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val zoneKst = ZoneId.of("Asia/Seoul")
    private val whitelist by lazy {
        allowedImpactLevels.split(",").map { it.trim().uppercase() }.toSet()
    }

    /**
     * Returns disclosures detected for [ticker] in the recent window.
     * Detector itself is per-ticker; orchestrator fans out to users.
     */
    fun detect(
        ticker: String,
        now: Instant = Instant.now(),
    ): List<TriggerPayload.DartDisclosure> {
        // disclosures 는 filing_date 가 LocalDate (일 단위) — 분 단위 윈도우는
        // filing_date 가 오늘이면서 createdAt 으로 정밀 필터링이 정확하나, 현재
        // DisclosureDetailRepository 인터페이스는 filing_date 윈도우만 노출함.
        // → 오늘 (KST) 공시 후보를 모두 가져온 뒤 createdAt 으로 windowMinutes
        //   안의 row 만 추림.
        val today = LocalDate.now(zoneKst)
        val all =
            try {
                disclosureRepo.findByStockCodeAndFilingDateBetween(
                    stockCode = ticker,
                    from = today.minusDays(1),
                    to = today,
                )
            } catch (e: Exception) {
                log.warn("DART 조회 실패 [$ticker]: ${e.message}")
                return emptyList()
            }
        if (all.isEmpty()) return emptyList()

        val windowStart = now.minusSeconds(windowMinutes * 60L)
        val recent = all.filter { it.createdAt.isAfter(windowStart) }
        if (recent.isEmpty()) return emptyList()

        val matched = recent.filter { passesWhitelist(it) }
        if (matched.isEmpty()) return emptyList()

        matched.forEach {
            log.info(
                "T3 발동 [$ticker] rcept_no=${it.dartRceptNo} type=${it.disclosureType} impact=${it.impactLevel}",
            )
        }

        return matched.map { it.toPayload() }
    }

    fun toTrigger(
        userId: Long,
        ticker: String,
        payload: TriggerPayload.DartDisclosure,
        at: Instant,
    ): Trigger =
        Trigger(
            userId = userId,
            ticker = ticker,
            type = TriggerType.T3_DART_DISCLOSURE,
            detectedAt = at,
            payload = payload,
        )

    private fun passesWhitelist(d: DisclosureDetail): Boolean {
        // impact_level NULL 이면 정보 부족으로 보수적으로 제외.
        val level = d.impactLevel?.uppercase() ?: return false
        return level in whitelist
    }

    private fun DisclosureDetail.toPayload(): TriggerPayload.DartDisclosure =
        TriggerPayload.DartDisclosure(
            rceptNo = dartRceptNo ?: "",
            disclosureType = disclosureType,
            reportName = null, // articles.title 로 매핑 가능 — D5 AttributionEngine 에서 채움
            impactLevel = impactLevel,
            impactDirection = impactDirection,
            filingAt = createdAt,
        )
}
