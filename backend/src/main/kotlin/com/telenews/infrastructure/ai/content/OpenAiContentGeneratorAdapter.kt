package com.telenews.infrastructure.ai.content

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.content.ArticleSourceExcerptSupport
import com.telenews.application.content.port.ContentGeneratorPort
import com.telenews.application.content.port.ContentRefinerPort.RefinedContext
import com.telenews.domain.content.ContentJobSource
import com.telenews.domain.content.OutputFormat
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.*
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * Prompt Layer 2 — 포맷 생성 레이어 OpenAI 어댑터 (유료, Fallback 전용)
 * - 기본 동작은 OllamaContentGeneratorAdapter(@Primary)가 담당
 * - qualifier로 명시 주입 시에만 사용
 */
@Component("openAiContentGeneratorAdapter")
class OpenAiContentGeneratorAdapter(
    @Value("\${openai.api-key:}")
    private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}")
    private val model: String,
    private val restTemplate: RestTemplate,
    private val promptTemplateLoader: PromptTemplateLoader,
) : ContentGeneratorPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    companion object {
        private const val API_URL = "https://api.openai.com/v1/chat/completions"
        private const val MAX_TOKENS = 2000
        private const val TWITTER_MAX_CHARS = 280
        private const val BLOG_MIN_WORDS = 300
    }

    /**
     * Prompt Layer 2 — 포맷 생성 레이어
     *
     * 입력: Layer 1(REFINE_COMMON)이 생성한 RefinedContext
     *
     * 처리: outputFormat에 따라 프롬프트 선택 후 OpenAI 호출
     *   TWITTER    → GENERATE_TWITTER    (트윗 스레드 JSON, 280자 검증)
     *   BLOG       → GENERATE_BLOG       (마크다운 포스트 JSON)
     *   NEWSLETTER → GENERATE_NEWSLETTER
     *   REPORT     → GENERATE_REPORT
     *
     * 출력: GeneratedContentResult (contentBody, contentMeta, qualityScore)
     *   → CreateContentJobUseCase가 generated_contents 테이블에 status=DRAFT로 저장
     *
     * ※ 이후 발행은 ApproveContentUseCase(status DRAFT→APPROVED)가 담당하며 AI 호출 없음
     */
    override suspend fun generate(
        refinedContext: RefinedContext,
        outputFormat: OutputFormat,
        promptOverride: String?,
        sources: List<ContentJobSource>,
    ): ContentGeneratorPort.GeneratedContentResult {
        val promptKey =
            when (outputFormat) {
                OutputFormat.TWITTER -> PromptTemplateKey.GENERATE_TWITTER
                OutputFormat.BLOG -> PromptTemplateKey.GENERATE_BLOG
                OutputFormat.NEWSLETTER -> PromptTemplateKey.GENERATE_NEWSLETTER
                OutputFormat.REPORT -> PromptTemplateKey.GENERATE_REPORT
            }
        val systemPrompt = promptOverride ?: promptTemplateLoader.load(promptKey)

        val userContent = buildUserContent(refinedContext, sources)
        val rawResponse = callOpenAi(systemPrompt, userContent, outputFormat)

        return when (outputFormat) {
            OutputFormat.TWITTER -> parseTwitterResponse(rawResponse)
            OutputFormat.BLOG -> parseBlogResponse(rawResponse)
            else -> parseBlogResponse(rawResponse)
        }
    }

    private fun buildUserContent(
        ctx: RefinedContext,
        sources: List<ContentJobSource>,
    ): String =
        buildString {
            appendLine("핵심 메시지: ${ctx.coreMessage}")
            appendLine("시장 영향: ${ctx.marketImpact}")
            appendLine("핵심 포인트:")
            ctx.keyPoints.take(5).forEach { appendLine("  - ${it.point} (중요도: ${it.importance})") }
            if (ctx.riskFactors.isNotEmpty()) {
                appendLine("리스크 요인: ${ctx.riskFactors.joinToString(", ")}")
            }
            appendLine("전체 감성: ${ctx.overallSentiment}")
            appendLine("전체 중요도: ${ctx.overallImportance}")
            if (ctx.suggestedTags.isNotEmpty()) {
                appendLine("추천 태그: ${ctx.suggestedTags.joinToString(" ")}")
            }
            ArticleSourceExcerptSupport.appendExcerptsBlock(this, sources)
        }

    private fun callOpenAi(
        systemPrompt: String,
        userContent: String,
        outputFormat: OutputFormat,
    ): String {
        if (apiKey.isBlank()) {
            log.error(
                "[OPENAI_FALLBACK_ATTEMPTED] OpenAiContentGeneratorAdapter — Layer2 생성 레이어가 OpenAI를 호출하려 함 (format={}). 키가 없어서 목업 응답을 반환함. (Ollama 생성 경로가 왜 안 탔는지 확인 필요)",
                outputFormat,
            )
            return buildMockResponse(outputFormat)
        }

        val headers =
            HttpHeaders().apply {
                set("Authorization", "Bearer $apiKey")
                contentType = MediaType.APPLICATION_JSON
            }

        val body =
            mapOf(
                "model" to model,
                "max_tokens" to MAX_TOKENS,
                "messages" to
                    listOf(
                        mapOf("role" to "system", "content" to systemPrompt),
                        mapOf("role" to "user", "content" to userContent),
                    ),
            )

        val entity = HttpEntity(objectMapper.writeValueAsString(body), headers)
        val response = restTemplate.exchange(API_URL, HttpMethod.POST, entity, Map::class.java)

        @Suppress("UNCHECKED_CAST")
        val choices = response.body?.get("choices") as? List<Map<String, Any>>
        val message = (choices?.firstOrNull()?.get("message") as? Map<String, Any>)
        return message?.get("content")?.toString() ?: throw RuntimeException("OpenAI 응답 파싱 실패")
    }

    private fun parseTwitterResponse(rawResponse: String): ContentGeneratorPort.GeneratedContentResult =
        try {
            val json = extractJson(rawResponse)

            @Suppress("UNCHECKED_CAST")
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val tweets = (map["tweets"] as? List<Map<String, Any>>) ?: emptyList()
            val warnings = mutableListOf<String>()

            tweets.forEachIndexed { index, tweet ->
                val charCount = tweet["char_count"] as? Int ?: tweet["text"]?.toString()?.length ?: 0
                if (charCount > TWITTER_MAX_CHARS) {
                    warnings.add("트윗 ${index + 1}번이 280자를 초과합니다 (${charCount}자)")
                }
            }

            val contentBody = tweets.joinToString("\n\n") { it["text"]?.toString() ?: "" }

            ContentGeneratorPort.GeneratedContentResult(
                contentBody = contentBody,
                contentMeta = map,
                qualityScore = calculateTwitterQuality(tweets),
                warnings = warnings,
            )
        } catch (e: Exception) {
            log.error("트위터 포맷 응답 파싱 실패: {}", e.message)
            ContentGeneratorPort.GeneratedContentResult(
                contentBody = rawResponse,
                contentMeta = null,
                qualityScore = 0.5,
                warnings = listOf("JSON 파싱 실패 — 원시 텍스트 저장됨"),
            )
        }

    private fun parseBlogResponse(rawResponse: String): ContentGeneratorPort.GeneratedContentResult =
        try {
            val json = extractJson(rawResponse)

            @Suppress("UNCHECKED_CAST")
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

            val wordCount = (map["word_count"] as? Int) ?: 0
            val warnings = mutableListOf<String>()

            if (wordCount < BLOG_MIN_WORDS) {
                warnings.add("블로그 분량이 부족합니다 (${wordCount}자, 권장 300자 이상)")
            }

            val bodyMarkdown = map["body_markdown"]?.toString() ?: rawResponse
            val title = map["title"]?.toString() ?: ""
            val contentBody = if (title.isNotBlank()) "# $title\n\n$bodyMarkdown" else bodyMarkdown

            ContentGeneratorPort.GeneratedContentResult(
                contentBody = contentBody,
                contentMeta = map,
                qualityScore = calculateBlogQuality(wordCount),
                warnings = warnings,
            )
        } catch (e: Exception) {
            log.error("블로그 포맷 응답 파싱 실패: {}", e.message)
            ContentGeneratorPort.GeneratedContentResult(
                contentBody = rawResponse,
                contentMeta = null,
                qualityScore = 0.5,
                warnings = listOf("JSON 파싱 실패 — 원시 텍스트 저장됨"),
            )
        }

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    private fun calculateTwitterQuality(tweets: List<Map<String, Any>>): Double {
        val count = tweets.size
        return when {
            count >= 5 -> 0.9
            count >= 3 -> 0.75
            count > 0 -> 0.6
            else -> 0.3
        }
    }

    private fun calculateBlogQuality(wordCount: Int): Double =
        when {
            wordCount >= 700 -> 0.9
            wordCount >= 400 -> 0.75
            wordCount >= 300 -> 0.6
            else -> 0.4
        }

    private fun buildMockResponse(outputFormat: OutputFormat): String =
        when (outputFormat) {
            OutputFormat.TWITTER ->
                """
                {
                  "tweet_count": 4,
                  "tweets": [
                    {"index": 1, "text": "[1/4] 🔥 주요 경제 지표 호조, 시장 투자 심리 개선 기대!", "char_count": 35},
                    {"index": 2, "text": "[2/4] 📊 핵심 데이터: 수출 증가세 + 금리 안정화 신호", "char_count": 30},
                    {"index": 3, "text": "[3/4] 🏦 주요 수혜 종목 탐색 기회로 판단", "char_count": 25},
                    {"index": 4, "text": "[4/4] #TeleNews #투자 #경제 — 출처: TeleNews AI 분석", "char_count": 30}
                  ],
                  "hashtags": ["#TeleNews", "#투자", "#경제"],
                  "estimated_engagement": "MEDIUM"
                }
                """.trimIndent()
            else ->
                """
                {
                  "title": "오늘의 투자 인사이트: 주요 경제 지표 분석",
                  "meta_description": "TeleNews AI가 분석한 오늘의 핵심 투자 인사이트입니다.",
                  "seo_keywords": ["투자", "경제", "주식"],
                  "body_markdown": "## 핵심 요약\n오늘의 주요 경제 지표와 기업 실적 발표를 분석했습니다.\n\n## 주요 내용\n### 1. 경제 지표 분석\n긍정적인 경제 신호가 감지되었습니다.\n\n## 투자 인사이트\n단기적으로 긍정적인 투자 환경이 예상됩니다.\n\n## 출처\n- TeleNews 수집 기사",
                  "word_count": 150,
                  "reading_time_min": 1
                }
                """.trimIndent()
        }
}
