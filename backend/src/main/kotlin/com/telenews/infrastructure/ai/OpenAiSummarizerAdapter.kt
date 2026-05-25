package com.telenews.infrastructure.ai

import com.telenews.application.scraper.port.AiSummarizerPort
import com.telenews.application.scraper.port.StockTagResult
import com.telenews.application.scraper.port.SummarizationResult
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.Sentiment
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.*
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * OpenAI GPT-4o-mini 기반 AI 요약 어댑터 (유료, Fallback 전용)
 * - 기본 동작은 OllamaSummarizerAdapter(@Primary)가 담당
 * - OpenAI API 키가 설정된 경우에만 활성화되며, ai.use-openai-fallback=true 일 때만 빈 등록
 *
 * 단, 빈은 등록되지만 Spring Primary 충돌을 피하기 위해 별도 qualifier로만 주입 가능하게 함
 */
@Component("openAiSummarizerAdapter")
class OpenAiSummarizerAdapter(
    @Value("\${openai.api-key:}")
    private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}")
    private val model: String,
    private val restTemplate: RestTemplate,
    private val promptTemplateLoader: PromptTemplateLoader,
) : AiSummarizerPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper =
        com.fasterxml.jackson.databind
            .ObjectMapper()

    companion object {
        private const val API_URL = "https://api.openai.com/v1/chat/completions"
    }

    override suspend fun summarize(content: String): SummarizationResult = summarize(content, ContentType.NEWS)

    override suspend fun summarize(
        content: String,
        contentType: ContentType,
    ): SummarizationResult {
        if (apiKey.isBlank()) {
            log.error(
                "[OPENAI_FALLBACK_ATTEMPTED] OpenAiSummarizerAdapter — Ollama가 처리하지 못해 OpenAI로 폴백이 시도됨 (contentType={}, contentLen={}). 키가 없어서 트리비얼 요약을 반환함.",
                contentType,
                content.length,
            )
            return createFallbackResult(content, contentType)
        }

        val systemPrompt = getSystemPrompt(contentType)

        val requestBody =
            mapOf(
                "model" to model,
                "messages" to
                    listOf(
                        mapOf("role" to "system", "content" to systemPrompt),
                        mapOf("role" to "user", "content" to content),
                    ),
                "temperature" to 0.3,
                "max_tokens" to 800,
                "response_format" to mapOf("type" to "json_object"),
            )

        val headers =
            HttpHeaders().apply {
                this.contentType = MediaType.APPLICATION_JSON
                setBearerAuth(apiKey)
            }

        return try {
            val response =
                restTemplate.exchange(
                    API_URL,
                    HttpMethod.POST,
                    HttpEntity(requestBody, headers),
                    Map::class.java,
                )

            parseResponse(response.body, contentType)
        } catch (e: Exception) {
            log.error("OpenAI API 호출 실패 (contentType=$contentType): ${e.message}", e)
            createFallbackResult(content, contentType)
        }
    }

    override suspend fun isAvailable(): Boolean = apiKey.isNotBlank()

    /**
     * Prompt Layer 0 — 수집 시 자동 요약
     *
     * content_type에 따라 다른 프롬프트를 로드하여 적용:
     *   NEWS        → SUMMARIZE_NEWS        (표준 뉴스 요약)
     *   DISCLOSURE  → SUMMARIZE_DISCLOSURE  (공시 법적 용어 → 쉬운 표현)
     *   RESEARCH    → SUMMARIZE_RESEARCH    (목표가·투자의견 추출)
     *
     * 결과는 articles 테이블의 summary / keywords / importanceScore에 저장되며,
     * "콘텐츠 만들기" 시 ContentJobSource.articleSummary로 복사되어
     * Prompt Layer 1(정제)의 입력으로 사용됨
     */
    private fun getSystemPrompt(contentType: ContentType): String =
        when (contentType) {
            ContentType.NEWS -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_NEWS)
            ContentType.DISCLOSURE -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_DISCLOSURE)
            ContentType.RESEARCH -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_RESEARCH)
        }

    /**
     * OpenAI 응답 파싱 (content_type별 확장 필드 포함)
     */
    @Suppress("UNCHECKED_CAST")
    private fun parseResponse(
        body: Map<*, *>?,
        contentType: ContentType,
    ): SummarizationResult {
        val choices = body?.get("choices") as? List<Map<String, Any>> ?: return createFallbackResult("", contentType)
        val message = choices.firstOrNull()?.get("message") as? Map<String, Any> ?: return createFallbackResult("", contentType)
        val contentStr = message["content"] as? String ?: return createFallbackResult("", contentType)

        return try {
            val json = parseJson(contentStr)

            // 종목 태그 파싱
            val stockTags = parseStockTags(json["stockTags"])

            SummarizationResult(
                title = json["title"] as? String ?: "제목 없음",
                summary = json["summary"] as? String ?: "요약 없음",
                keywords = (json["keywords"] as? List<*>)?.map { it.toString() } ?: emptyList(),
                category = ArticleCategory.fromString(json["category"] as? String ?: "OTHERS"),
                importanceScore = (json["importanceScore"] as? Number)?.toDouble() ?: 0.5,
                sentiment = Sentiment.fromString(json["sentiment"] as? String ?: "NEUTRAL"),
                disclosureType = json["disclosureType"] as? String,
                targetPrice = (json["targetPrice"] as? Number)?.toLong(),
                investmentOpinion = json["investmentOpinion"] as? String,
                stockTags = stockTags,
            )
        } catch (e: Exception) {
            log.error("AI 응답 파싱 실패 (contentType=$contentType): ${e.message}", e)
            createFallbackResult(contentStr, contentType)
        }
    }

    /**
     * stockTags JSON 배열 파싱
     */
    @Suppress("UNCHECKED_CAST")
    private fun parseStockTags(raw: Any?): List<StockTagResult> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapNotNull { item ->
            val map = item as? Map<String, Any> ?: return@mapNotNull null
            val code = map["stockCode"] as? String ?: return@mapNotNull null
            val name = map["stockName"] as? String ?: return@mapNotNull null
            StockTagResult(
                stockCode = code,
                stockName = name,
                relevanceScore = (map["relevanceScore"] as? Number)?.toDouble() ?: 0.5,
            )
        }
    }

    /**
     * JSON 문자열을 Map으로 변환 (Jackson ObjectMapper 활용)
     */
    @Suppress("UNCHECKED_CAST")
    private fun parseJson(json: String): Map<String, Any> = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

    /**
     * API 키 없거나 실패 시 기본 요약 생성
     */
    private fun createFallbackResult(
        content: String,
        contentType: ContentType = ContentType.NEWS,
    ): SummarizationResult {
        val truncated = if (content.length > 200) content.substring(0, 200) + "..." else content
        return SummarizationResult(
            title = truncated.take(50),
            summary = truncated,
            keywords = emptyList(),
            category = if (contentType == ContentType.NEWS) ArticleCategory.OTHERS else ArticleCategory.STOCK,
            importanceScore =
                when (contentType) {
                    ContentType.DISCLOSURE -> 0.6
                    ContentType.RESEARCH -> 0.5
                    else -> 0.3
                },
            sentiment = Sentiment.NEUTRAL,
        )
    }
}
