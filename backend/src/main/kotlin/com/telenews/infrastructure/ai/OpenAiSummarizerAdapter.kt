package com.telenews.infrastructure.ai

import com.telenews.application.scraper.port.AiSummarizerPort
import com.telenews.application.scraper.port.SummarizationResult
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.Sentiment
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.*
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * OpenAI GPT-4o-mini 기반 AI 요약 어댑터
 */
@Component
class OpenAiSummarizerAdapter(
    @Value("\${openai.api-key:}")
    private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}")
    private val model: String,
    private val restTemplate: RestTemplate,
) : AiSummarizerPort {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val API_URL = "https://api.openai.com/v1/chat/completions"
        private val SYSTEM_PROMPT = """
            당신은 금융 뉴스 분석 전문가입니다. 텔레그램 채널의 메시지를 분석하여 다음 JSON 형태로 응답하세요:
            {
                "title": "뉴스 제목 (한국어, 50자 이내)",
                "summary": "핵심 요약 (한국어, 200자 이내)",
                "keywords": ["키워드1", "키워드2", "키워드3"],
                "category": "ECONOMY|STOCK|CRYPTO|FOREX|REAL_ESTATE|TECH|STARTUP|POLITICS|GLOBAL|OTHERS",
                "importanceScore": 0.0~1.0,
                "sentiment": "POSITIVE|NEGATIVE|NEUTRAL"
            }
            - 반드시 유효한 JSON만 출력하세요.
            - 금융/경제적 중요도를 importanceScore로 평가하세요.
            - 감성 분석(sentiment)은 시장 영향 기준으로 판단하세요.
        """.trimIndent()
    }

    override suspend fun summarize(content: String): SummarizationResult {
        if (apiKey.isBlank()) {
            log.warn("OpenAI API 키가 설정되지 않았습니다. 기본 요약을 반환합니다.")
            return createFallbackResult(content)
        }

        val requestBody = mapOf(
            "model" to model,
            "messages" to listOf(
                mapOf("role" to "system", "content" to SYSTEM_PROMPT),
                mapOf("role" to "user", "content" to content),
            ),
            "temperature" to 0.3,
            "max_tokens" to 500,
            "response_format" to mapOf("type" to "json_object"),
        )

        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
            setBearerAuth(apiKey)
        }

        return try {
            val response = restTemplate.exchange(
                API_URL,
                HttpMethod.POST,
                HttpEntity(requestBody, headers),
                Map::class.java,
            )

            parseResponse(response.body)
        } catch (e: Exception) {
            log.error("OpenAI API 호출 실패: ${e.message}", e)
            createFallbackResult(content)
        }
    }

    override suspend fun isAvailable(): Boolean {
        return apiKey.isNotBlank()
    }

    /**
     * OpenAI 응답 파싱
     */
    @Suppress("UNCHECKED_CAST")
    private fun parseResponse(body: Map<*, *>?): SummarizationResult {
        val choices = body?.get("choices") as? List<Map<String, Any>> ?: return createFallbackResult("")
        val message = choices.firstOrNull()?.get("message") as? Map<String, Any> ?: return createFallbackResult("")
        val contentStr = message["content"] as? String ?: return createFallbackResult("")

        // JSON 파싱 (간단한 수동 파싱 — Jackson이 classpath에 있으므로 ObjectMapper도 가능)
        return try {
            val json = parseJsonManually(contentStr)
            SummarizationResult(
                title = json["title"] as? String ?: "제목 없음",
                summary = json["summary"] as? String ?: "요약 없음",
                keywords = (json["keywords"] as? List<*>)?.map { it.toString() } ?: emptyList(),
                category = ArticleCategory.fromString(json["category"] as? String ?: "OTHERS"),
                importanceScore = (json["importanceScore"] as? Number)?.toDouble() ?: 0.5,
                sentiment = Sentiment.fromString(json["sentiment"] as? String ?: "NEUTRAL"),
            )
        } catch (e: Exception) {
            log.error("AI 응답 파싱 실패: ${e.message}", e)
            createFallbackResult(contentStr)
        }
    }

    /**
     * JSON 문자열을 Map으로 변환 (Jackson ObjectMapper 활용)
     */
    @Suppress("UNCHECKED_CAST")
    private fun parseJsonManually(json: String): Map<String, Any> {
        val mapper = com.fasterxml.jackson.databind.ObjectMapper()
        return mapper.readValue(json, Map::class.java) as Map<String, Any>
    }

    /**
     * API 키 없거나 실패 시 기본 요약 생성
     */
    private fun createFallbackResult(content: String): SummarizationResult {
        val truncated = if (content.length > 200) content.substring(0, 200) + "..." else content
        return SummarizationResult(
            title = truncated.take(50),
            summary = truncated,
            keywords = emptyList(),
            category = ArticleCategory.OTHERS,
            importanceScore = 0.3,
            sentiment = Sentiment.NEUTRAL,
        )
    }
}
