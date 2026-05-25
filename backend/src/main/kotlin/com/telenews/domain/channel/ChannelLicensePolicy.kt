package com.telenews.domain.channel

/**
 * 채널별 저작권 정책 세부 설정.
 *
 * [LicenseTier]가 거시적인 등급이라면, 이 구조체는 등급 내에서 채널별로
 * 미세 조정할 수 있는 옵션을 담는다 (예: 발췌 길이, 보존 기간, 이미지 프록시 허용).
 *
 * 모든 옵션은 보수적 기본값을 가진다. tier만 지정하면 합리적 동작이 보장된다.
 */
data class ChannelLicensePolicy(
    val tier: LicenseTier = LicenseTier.STANDARD,
    /** 본문 전문(`full_content`)을 articles 테이블에 저장할지 여부. */
    val allowFullContentStorage: Boolean = false,
    /**
     * 본문을 LLM 요약/임베딩 입력으로 전달할지 여부.
     * false면 헤드라인 + RSS description만으로 요약 생성.
     */
    val allowAiInput: Boolean = true,
    /** 자체 생성한 요약문을 임베딩/RAG에 사용할지 여부 (보통 항상 true). */
    val allowDerivativeEmbedding: Boolean = true,
    /** 썸네일 URL을 articles에 저장할지 여부 (외부 핫링크). */
    val allowImageStorage: Boolean = true,
    /** 이미지를 자체 호스트로 프록시·캐시할지 여부. */
    val allowImageProxy: Boolean = false,
    /** 노출/저장 시 허용 발췌 최대 길이 (자). */
    val maxQuoteChars: Int = 200,
    /** 출처(매체명) 표기 의무. UI는 항상 노출. */
    val attributionRequired: Boolean = true,
    /** 원문 URL을 함께 노출해야 하는지. */
    val sourceUrlRequired: Boolean = true,
    /** null = 무기한 메타 보관, 숫자 = N일 후 본문/요약 마스킹. */
    val retentionDays: Int? = null,
    /** 약관 URL 또는 정책 결정 근거 메모. */
    val policyNote: String? = null,
) {
    /** 본문 저장 가능 여부 (tier가 우선). */
    fun storesFullContent(): Boolean = tier == LicenseTier.OPEN || (tier == LicenseTier.STANDARD && allowFullContentStorage)

    /** RSS description을 articles에 저장 가능한지. */
    fun storesQuote(): Boolean = tier != LicenseTier.HEADLINE_ONLY && tier != LicenseTier.BLOCKED

    /** 본문을 LLM에 직접 투입 가능한지. */
    fun allowsBodyInLlm(): Boolean =
        when (tier) {
            LicenseTier.OPEN -> true
            LicenseTier.STANDARD -> allowAiInput
            LicenseTier.AI_RESTRICTED, LicenseTier.HEADLINE_ONLY, LicenseTier.BLOCKED -> false
        }

    /** 헤드라인+요약 수준의 LLM 호출 자체가 가능한지. */
    fun allowsAnyLlmCall(): Boolean = tier != LicenseTier.BLOCKED

    /** 수집 자체가 가능한지. */
    fun allowsCollection(): Boolean = tier != LicenseTier.BLOCKED

    companion object {
        /** 안전 기본값 — 명시되지 않은 채널은 STANDARD. */
        val DEFAULT = ChannelLicensePolicy()

        /** Tier별 권장 기본 정책 빌더. */
        fun forTier(
            tier: LicenseTier,
            note: String? = null,
        ): ChannelLicensePolicy =
            when (tier) {
                LicenseTier.OPEN ->
                    ChannelLicensePolicy(
                        tier = tier,
                        allowFullContentStorage = true,
                        allowAiInput = true,
                        allowImageProxy = true,
                        maxQuoteChars = Int.MAX_VALUE,
                        policyNote = note,
                    )
                LicenseTier.STANDARD ->
                    ChannelLicensePolicy(
                        tier = tier,
                        allowFullContentStorage = false,
                        allowAiInput = true,
                        allowImageProxy = false,
                        maxQuoteChars = 200,
                        policyNote = note,
                    )
                LicenseTier.AI_RESTRICTED ->
                    ChannelLicensePolicy(
                        tier = tier,
                        allowFullContentStorage = false,
                        allowAiInput = false,
                        allowImageStorage = true,
                        allowImageProxy = false,
                        maxQuoteChars = 150,
                        policyNote = note,
                    )
                LicenseTier.HEADLINE_ONLY ->
                    ChannelLicensePolicy(
                        tier = tier,
                        allowFullContentStorage = false,
                        allowAiInput = false,
                        allowImageStorage = false,
                        allowImageProxy = false,
                        maxQuoteChars = 0,
                        policyNote = note,
                    )
                LicenseTier.BLOCKED ->
                    ChannelLicensePolicy(
                        tier = tier,
                        allowFullContentStorage = false,
                        allowAiInput = false,
                        allowDerivativeEmbedding = false,
                        allowImageStorage = false,
                        allowImageProxy = false,
                        maxQuoteChars = 0,
                        policyNote = note,
                    )
            }
    }
}
