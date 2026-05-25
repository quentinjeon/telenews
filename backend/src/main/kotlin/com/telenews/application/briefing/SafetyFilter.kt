package com.telenews.application.briefing

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

/**
 * Brief 안전 필터 — wedge 의 "투자 권유 ❌, 정보 제공 ✅" 원칙을 기계적으로
 * 강제한다. v1 PRD §15 + v2 PRD §8 + wow PRD §13.3 모두 동일한 금지어 리스트.
 *
 * 동작:
 *  - banned 단어가 *원형* 으로 들어가면 violation (단순 substring)
 *  - 강한 단언 (확실, 보장, 100%) 는 *예외 없이* 차단
 *  - 추천성 (매수/매도/목표가) 는 *예외 없이* 차단
 *
 * 적용:
 *  - LLM 출력 1차 검사 → 위반 시 GenerateBriefUseCase 가 1회 재생성
 *  - 재생성 후에도 위반 시 → 운영자 검수 큐로 (DeliveryStatus.REVIEW_PENDING)
 */
@Component
class SafetyFilter {
    private val log = LoggerFactory.getLogger(javaClass)

    fun check(text: String): SafetyCheckResult {
        val violations = BANNED.filter { text.contains(it) }
        return if (violations.isEmpty()) {
            SafetyCheckResult.Pass
        } else {
            log.warn("brief 안전 필터 위반: $violations · text=${text.take(200)}")
            SafetyCheckResult.Violation(violations)
        }
    }

    companion object {
        /**
         * 한국어 금지어 — v1 PRD §15.1 + wow PRD §13.3 verbatim.
         * 모두 *직접* 사용 금지. "추정", "참고", "관련", "영향" 등은 OK.
         */
        val BANNED = listOf(
            // 매매 권유
            "매수", "매도", "사야", "팔아야", "매수하세요", "매도하세요",
            // 목표가/예측 단언
            "목표가", "확실", "확정", "보장", "100%", "반드시", "분명",
            // 명시적 추천
            "추천합니다", "강력추천", "강추",
        )
    }
}

sealed interface SafetyCheckResult {
    data object Pass : SafetyCheckResult
    data class Violation(val terms: List<String>) : SafetyCheckResult
}
