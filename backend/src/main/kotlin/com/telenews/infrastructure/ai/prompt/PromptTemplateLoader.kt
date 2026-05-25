package com.telenews.infrastructure.ai.prompt

import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration

/**
 * 프롬프트 템플릿 로더 — Redis 캐시 → DB 조회 → 코드 Fallback 3단계 전략
 * - Redis 장애가 서비스를 중단시키지 않도록 모든 Redis 조작을 try-catch로 감쌈
 */
@Component
class PromptTemplateLoader(
    private val promptTemplateRepository: PromptTemplateRepository,
    private val redisTemplate: RedisTemplate<String, String>,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val cacheTtl = Duration.ofSeconds(30)

    fun load(key: PromptTemplateKey): String {
        val cacheKey = "prompt:${key.name}:active"

        // 1단계: Redis 캐시
        val cached =
            try {
                redisTemplate.opsForValue().get(cacheKey)
            } catch (e: Exception) {
                log.warn("Redis 조회 실패, DB 직접 조회로 fallthrough: key=$cacheKey, error=${e.message}")
                null
            }
        if (cached != null) return cached

        // 2단계: DB 조회
        val template =
            try {
                promptTemplateRepository.findActiveByKey(key)
            } catch (e: Exception) {
                log.error("DB 프롬프트 조회 실패, Fallback 사용: key=$key, error=${e.message}")
                null
            }

        if (template == null) {
            log.warn("활성 프롬프트 없음, 코드 내장 Fallback 사용: key=$key")
            return getFallbackPrompt(key)
        }

        // 3단계: Redis 캐시 저장 (실패해도 무시)
        try {
            redisTemplate.opsForValue().set(cacheKey, template.systemPrompt, cacheTtl)
        } catch (e: Exception) {
            log.warn("Redis 캐시 저장 실패 (무시, 30초 후 자동 갱신): key=$cacheKey")
        }

        return template.systemPrompt
    }

    fun invalidate(key: PromptTemplateKey) {
        try {
            redisTemplate.delete("prompt:${key.name}:active")
        } catch (e: Exception) {
            log.warn("Redis 캐시 무효화 실패 (30초 후 자동 만료): key=${key.name}")
        }
    }

    private fun getFallbackPrompt(key: PromptTemplateKey): String =
        when (key) {
            PromptTemplateKey.SUMMARIZE_NEWS ->
                """
                당신은 금융 뉴스 분석 전문가입니다. 뉴스 기사를 분석하여 JSON 형태로 응답하세요.
                반드시 유효한 JSON만 출력하세요.
                """.trimIndent()
            PromptTemplateKey.SUMMARIZE_DISCLOSURE ->
                """
                당신은 한국 전자공시(DART) 분석 전문가입니다. 공시 내용을 JSON 형태로 분석하세요.
                반드시 유효한 JSON만 출력하세요.
                """.trimIndent()
            PromptTemplateKey.SUMMARIZE_RESEARCH ->
                """
                당신은 증권사 리서치 리포트 분석 전문가입니다. 리포트를 JSON 형태로 분석하세요.
                반드시 유효한 JSON만 출력하세요.
                """.trimIndent()
            PromptTemplateKey.REFINE_COMMON ->
                """
                당신은 투자 인사이트 전문 편집자입니다.
                주어진 복수의 투자 관련 뉴스/공시/리서치 요약들을 분석하여 JSON으로 핵심 인사이트를 응축하세요.
                반드시 유효한 JSON만 출력하세요.
                """.trimIndent()
            PromptTemplateKey.GENERATE_CLUSTER_HOOK ->
                """
                당신은 한국 증시 헤드라인 카피라이터입니다.
                클러스터의 기사 묶음을 보고 1줄 임팩트 헤드라인(한국어 12~30자, 60자 하드캡)을 작성하세요.
                형식: "주체+동작…시장 효과". 이모지/물음표/느낌표/따옴표/클릭베이트 금지.
                반드시 {"hook": "한 줄 헤드라인"} JSON으로만 응답하세요.
                """.trimIndent()
            PromptTemplateKey.GENERATE_TWITTER ->
                """
                당신은 투자 인사이트 트위터 전문 계정의 에디터입니다.
                주어진 정제된 인사이트를 트위터 스레드 JSON으로 변환하세요.
                """.trimIndent()
            PromptTemplateKey.GENERATE_BLOG, PromptTemplateKey.GENERATE_NEWSLETTER, PromptTemplateKey.GENERATE_REPORT ->
                """
                당신은 투자 인사이트 블로그 전문 작가입니다.
                주어진 정제된 인사이트를 블로그 포스트 JSON으로 변환하세요.
                """.trimIndent()
        }
}
