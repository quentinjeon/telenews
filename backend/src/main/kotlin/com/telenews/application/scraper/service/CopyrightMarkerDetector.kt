package com.telenews.application.scraper.service

import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.LicenseTier

/**
 * 본문/이미지 텍스트에서 저작권 제한 마커를 감지하여 채널 정책을 강등한다.
 *
 * 채널 단위 정책이 OPEN 또는 STANDARD라도, 개별 기사에 "AI 학습 금지" /
 * "재판매 및 DB 금지" 등 마커가 보이면 자동으로 등급을 한 단계 낮춘다.
 *
 * 채널 정책 자체가 AI_RESTRICTED 이상이면 추가 강등하지 않는다.
 */
object CopyrightMarkerDetector {
    private val AI_BAN_MARKERS =
        listOf(
            Regex("""AI\s*학습.*?금지""", RegexOption.IGNORE_CASE),
            Regex("""AI\s*활용.*?금지""", RegexOption.IGNORE_CASE),
            Regex("""기계\s*학습.*?금지"""),
            Regex("""machine\s*learning.*?prohibit""", RegexOption.IGNORE_CASE),
        )

    private val DB_BAN_MARKERS =
        listOf(
            Regex("""재판매\s*및\s*DB\s*금지"""),
            Regex("""DB\s*구축.*?금지"""),
            Regex("""데이터베이스.*?금지"""),
        )

    /**
     * 본문에 마커가 발견되면 정책을 한 단계 강등한다.
     *
     * 강등 규칙:
     *   - OPEN → STANDARD (AI 입력은 여전히 허용하되 본문 저장은 금지)
     *   - STANDARD → AI_RESTRICTED (AI 입력 금지)
     *   - 이미 AI_RESTRICTED 이상은 변경 없음
     */
    fun downgradeIfNeeded(
        policy: ChannelLicensePolicy,
        content: String?,
    ): ChannelLicensePolicy {
        if (content.isNullOrBlank()) return policy
        if (policy.tier == LicenseTier.AI_RESTRICTED ||
            policy.tier == LicenseTier.HEADLINE_ONLY ||
            policy.tier == LicenseTier.BLOCKED
        ) {
            return policy
        }

        val hasAiBan = AI_BAN_MARKERS.any { it.containsMatchIn(content) }
        val hasDbBan = DB_BAN_MARKERS.any { it.containsMatchIn(content) }

        return when {
            hasAiBan ->
                ChannelLicensePolicy.forTier(
                    LicenseTier.AI_RESTRICTED,
                    note = "본문 내 'AI 학습 금지' 마커 감지로 자동 강등 (원래: ${policy.tier})",
                )
            hasDbBan && policy.tier == LicenseTier.OPEN ->
                ChannelLicensePolicy.forTier(
                    LicenseTier.STANDARD,
                    note = "본문 내 '재판매·DB 금지' 마커 감지로 강등 (원래: ${policy.tier})",
                )
            else -> policy
        }
    }

    /**
     * 이미지 캡션/alt에 "독자 제공" 또는 "재판매 및 DB 금지"가 있는지.
     * thumbnailUrl 저장 여부 결정에 사용한다.
     */
    fun isImageRestricted(caption: String?): Boolean {
        if (caption.isNullOrBlank()) return false
        return caption.contains("독자 제공") ||
            caption.contains("재판매 및 DB 금지") ||
            caption.contains("재판매·DB 금지")
    }
}
