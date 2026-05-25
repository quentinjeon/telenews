package com.telenews.infrastructure.ai.content

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.content.port.ContentRefinerPort
import com.telenews.domain.content.ContentJobSource
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.*
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * Prompt Layer 1 — 정제 레이어 OpenAI 어댑터 (유료, Fallback 전용)
 * - 기본 동작은 OllamaContentRefinerAdapter(@Primary)가 담당
 * - OpenAI API 키가 설정된 경우에만 활성화되며, qualifier로 명시 주입 시에만 사용
 */
@Component("openAiContentRefinerAdapter")
class OpenAiContentRefinerAdapter(
    @Value("\${openai.api-key:}")
    private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}")
    private val model: String,
    private val restTemplate: RestTemplate,
    private val promptTemplateLoader: PromptTemplateLoader,
) : ContentRefinerPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    companion object {
        private const val API_URL = "https://api.openai.com/v1/chat/completions"
        private const val MAX_TOKENS = 1000
        private const val IMPORTANCE_FLOOR = 0.3
    }

    /**
     * Prompt Layer 1 — 정제 레이어
     *
     * 입력: ContentJobSource 목록
     *   - articleSummary: Prompt Layer 0(SUMMARIZE_*)가 생성한 articles.summary의 스냅샷
     *   - articleImportance / articleSentiment: Layer 0 결과 활용
     *
     * 처리: REFINE_COMMON 프롬프트 → N개 기사 → 하나의 핵심 인사이트 JSON
     *
     * 출력: RefinedContext (core_message, key_points, market_impact 등)
     *   → CreateContentJobUseCase가 DB에 저장 후 즉시 Layer 2 입력으로 전달
     */
    override suspend fun refine(sources: List<ContentJobSource>): ContentRefinerPort.RefinedContext {
        val systemPrompt = promptTemplateLoader.load(PromptTemplateKey.REFINE_COMMON)
        val userContent = buildUserContent(sources)
        val response = callOpenAi(systemPrompt, userContent)
        return parseResponse(response, sources)
    }

    private fun buildUserContent(sources: List<ContentJobSource>): String =
        buildString {
            sources.forEachIndexed { index, source ->
                appendLine(
                    "[기사 ${index + 1}] 제목: ${source.articleTitle}, 카테고리: ${source.articleCategory}, 중요도: ${source.articleImportance}",
                )
                appendLine("요약: ${source.articleSummary}")
                val excerpt = source.articleOriginalExcerpt?.trim().orEmpty()
                if (excerpt.isNotBlank()) {
                    appendLine("원문 발췌:")
                    appendLine(excerpt)
                }
                appendLine("감성: ${source.articleSentiment}, 유형: ${source.articleContentType}")
                appendLine()
            }
        }

    private fun callOpenAi(
        systemPrompt: String,
        userContent: String,
    ): String {
        if (apiKey.isBlank()) {
            log.error(
                "[OPENAI_FALLBACK_ATTEMPTED] OpenAiContentRefinerAdapter — Layer1 정제 레이어가 OpenAI를 호출하려 함. 키가 없어서 목업 RefinedContext를 반환함. (Ollama 정제 경로가 왜 안 탔는지 확인 필요)",
            )
            return buildMockRefinedContext()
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

    private fun parseResponse(
        rawResponse: String,
        sources: List<ContentJobSource>,
    ): ContentRefinerPort.RefinedContext =
        try {
            val json = extractJson(rawResponse)

            @Suppress("UNCHECKED_CAST")
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

            val coreMessage =
                map["core_message"]?.toString()
                    ?: sources.firstOrNull()?.articleTitle
                    ?: "핵심 인사이트를 생성했습니다"

            @Suppress("UNCHECKED_CAST")
            val keyPoints =
                (map["key_points"] as? List<Map<String, Any>>)?.map { kp ->
                    ContentRefinerPort.KeyPoint(
                        point = kp["point"]?.toString() ?: "",
                        sourceIndices = (kp["source_indices"] as? List<Int>) ?: emptyList(),
                        importance = (kp["importance"] as? Number)?.toDouble() ?: 0.5,
                    )
                } ?: emptyList()

            @Suppress("UNCHECKED_CAST")
            val stockMentions =
                (map["stock_mentions"] as? List<Map<String, Any>>)?.map { sm ->
                    ContentRefinerPort.StockMention(
                        code = sm["code"]?.toString() ?: "",
                        name = sm["name"]?.toString() ?: "",
                        context = sm["context"]?.toString() ?: "",
                    )
                } ?: emptyList()

            val overallImportance =
                ((map["overall_importance"] as? Number)?.toDouble() ?: 0.5)
                    .coerceAtLeast(IMPORTANCE_FLOOR)

            ContentRefinerPort.RefinedContext(
                coreMessage = coreMessage,
                keyPoints = keyPoints,
                marketImpact = map["market_impact"]?.toString() ?: "",
                riskFactors =
                    @Suppress("UNCHECKED_CAST")
                    (map["risk_factors"] as? List<String>)
                        ?: emptyList(),
                stockMentions = stockMentions,
                overallSentiment = map["overall_sentiment"]?.toString() ?: "NEUTRAL",
                overallImportance = overallImportance,
                suggestedTags =
                    @Suppress("UNCHECKED_CAST")
                    (map["suggested_tags"] as? List<String>)
                        ?: emptyList(),
            )
        } catch (e: Exception) {
            log.error("정제 레이어 응답 파싱 실패: {}", e.message)
            buildFallbackContext(sources)
        }

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    private fun buildFallbackContext(sources: List<ContentJobSource>): ContentRefinerPort.RefinedContext =
        ContentRefinerPort.RefinedContext(
            coreMessage = sources.firstOrNull()?.articleTitle ?: "투자 인사이트",
            keyPoints =
                sources.take(3).mapIndexed { i, s ->
                    ContentRefinerPort.KeyPoint(point = s.articleTitle, sourceIndices = listOf(i), importance = s.articleImportance)
                },
            marketImpact = "수집된 ${sources.size}개 기사 기반 분석",
            riskFactors = emptyList(),
            stockMentions = emptyList(),
            overallSentiment = "NEUTRAL",
            overallImportance = IMPORTANCE_FLOOR,
            suggestedTags = listOf("#TeleNews", "#투자"),
        )

    private fun buildMockRefinedContext(): String =
        """
        {
          "core_message": "주요 경제 지표와 기업 실적 발표가 시장에 긍정적 신호를 보내고 있습니다.",
          "key_points": [{"point": "핵심 지표 개선", "source_indices": [0], "importance": 0.8}],
          "market_impact": "단기적으로 투자 심리 개선이 예상됩니다.",
          "risk_factors": ["글로벌 불확실성"],
          "stock_mentions": [],
          "overall_sentiment": "POSITIVE",
          "overall_importance": 0.75,
          "suggested_tags": ["#TeleNews", "#투자", "#경제"]
        }
        """.trimIndent()
}
