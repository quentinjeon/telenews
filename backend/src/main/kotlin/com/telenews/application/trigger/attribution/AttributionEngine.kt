package com.telenews.application.trigger.attribution

import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.briefing.AttributionCandidate
import com.telenews.domain.briefing.AttributionKind
import com.telenews.domain.briefing.BriefContext
import com.telenews.domain.briefing.BriefDraft
import com.telenews.domain.trigger.Trigger
import com.telenews.domain.trigger.TriggerPayload
import com.telenews.domain.trigger.TriggerType
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * 트리거가 발동했을 때 "왜 움직였는가" 후보를 모아 weight 로 ranking 한다.
 *
 * 가중치 (v2 PRD §9.3 verbatim):
 *   - DART_P0       5.0  (impact_level=HIGH)
 *   - DART_OTHER    3.0  (impact_level=MEDIUM/LOW)
 *   - NEWS_BURST    4.0  (1h ≥ 5 articles) — M2 에서 RSS 매칭 붙으면 활성
 *   - NEWS_MODERATE 2.0  (24h 2~4 articles)
 *   - SECTOR_PEER   2.5  (sector ETF z > 1.0) — M3 F1 에서 활성
 *   - INDEX_PEER    1.5  (KOSPI/KOSDAQ 동조)
 *   - TELEGRAM_BUZZ 1.5
 *
 * BriefDraft 안에 candidates 가 weight 내림차순으로 정렬돼 들어간다.
 * totalWeight < LOW_CONFIDENCE_THRESHOLD 면 "이유 미확정" 라벨 — wedge 의
 * 정직 모먼트 (v1 PRD §3 P5).
 *
 * D5 MVP 범위: DART 만 (P0/OTHER). RSS 보도·sector·index 는 M2/M3 에서 hook 추가.
 *
 * PRD: Docs/prd/20260525-why-moved-wedge-v2-prd.md §9.3
 *      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D5
 */
@Service
class AttributionEngine(
    private val disclosureRepo: DisclosureDetailRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val zoneKst = ZoneId.of("Asia/Seoul")

    fun attribute(trigger: Trigger, now: Instant = Instant.now()): BriefDraft {
        val candidates = mutableListOf<AttributionCandidate>()

        // 1. DART 공시 후보 — ±30분 윈도우 (트리거가 분봉 σ 이상치라 직전·직후
        //    공시 모두 의미 있음).
        candidates += dartCandidates(trigger.ticker, now)

        // 2. (트리거 자기 자신을 candidate 로도 포함) — 예: T3 DART trigger 면
        //    그 공시가 곧 attribution 의 1순위. 중복 제거를 위해 dartCandidates
        //    에서 이미 같은 rceptNo 면 skip.
        if (trigger.type == TriggerType.T3_DART_DISCLOSURE) {
            val payload = trigger.payload as TriggerPayload.DartDisclosure
            if (candidates.none { it.ref == payload.rceptNo }) {
                candidates += payload.toCandidate()
            }
        }

        // 3. TODO M2: RSS 보도 후보 — InstrumentResolutionLogRepository 에
        //    findRecentArticleIdsByStockCode(stockCode, since) 추가 필요
        // 4. TODO M3: Sector ETF, KOSPI/KOSDAQ 동조 비교 (F1 작업과 묶음)
        // 5. TODO 별도: Telegram 채널 언급 buzz

        // 정렬 + Context
        val ranked = candidates.sortedByDescending { it.weight }
        val context = BriefContext(
            recentDartCount = ranked.count { it.kind == AttributionKind.DART_P0 || it.kind == AttributionKind.DART_OTHER },
            recentArticleCount = 0, // M2 에서 채움
            stockName = null, // D6 에서 StockRepo lookup 시 채움
        )

        val draft = BriefDraft(
            trigger = trigger,
            candidates = ranked,
            context = context,
        )
        log.info(
            "attribute [{}] type={} candidates={} totalWeight={}",
            trigger.ticker,
            trigger.type,
            ranked.size,
            "%.2f".format(draft.totalWeight),
        )
        return draft
    }

    private fun dartCandidates(ticker: String, now: Instant): List<AttributionCandidate> {
        // filing_date 가 LocalDate (KST 일 단위) 이므로 today + yesterday 범위로
        // 폭넓게 가져온 뒤 createdAt 으로 ±30분 정밀 필터.
        val today = LocalDate.now(zoneKst)
        val recent = try {
            disclosureRepo.findByStockCodeAndFilingDateBetween(
                stockCode = ticker,
                from = today.minusDays(1),
                to = today,
            )
        } catch (e: Exception) {
            log.warn("DART 조회 실패 [$ticker]: ${e.message}")
            return emptyList()
        }
        val windowStart = now.minusSeconds(30 * 60L)
        val windowEnd = now.plusSeconds(30 * 60L)
        return recent
            .filter { it.createdAt.isAfter(windowStart) && it.createdAt.isBefore(windowEnd) }
            .map { it.toCandidate() }
    }

    private fun DisclosureDetail.toCandidate(): AttributionCandidate {
        val isP0 = (impactLevel?.uppercase() == "HIGH")
        return AttributionCandidate(
            kind = if (isP0) AttributionKind.DART_P0 else AttributionKind.DART_OTHER,
            weight = if (isP0) 5.0 else 3.0,
            summary = buildString {
                append("DART 공시")
                if (!disclosureType.isNullOrBlank()) append(" · $disclosureType")
                if (!impactLevel.isNullOrBlank()) append(" · impact=$impactLevel")
                if (!impactDirection.isNullOrBlank()) append(" · dir=$impactDirection")
            },
            ref = dartRceptNo ?: "",
            payload = mapOf(
                "rceptNo" to dartRceptNo,
                "disclosureType" to disclosureType,
                "impactLevel" to impactLevel,
                "impactDirection" to impactDirection,
                "filingAt" to createdAt.toString(),
            ),
        )
    }

    private fun TriggerPayload.DartDisclosure.toCandidate(): AttributionCandidate {
        val isP0 = (impactLevel?.uppercase() == "HIGH")
        return AttributionCandidate(
            kind = if (isP0) AttributionKind.DART_P0 else AttributionKind.DART_OTHER,
            weight = if (isP0) 5.0 else 3.0,
            summary = "DART 공시 · ${disclosureType ?: "기타"} (트리거 자체)",
            ref = rceptNo,
            payload = mapOf(
                "rceptNo" to rceptNo,
                "disclosureType" to disclosureType,
                "impactLevel" to impactLevel,
                "impactDirection" to impactDirection,
                "fromTrigger" to true,
            ),
        )
    }

    @Suppress("UnusedPrivateMember")
    private fun absChange(a: Double, b: Double) = abs(a - b)
}
