package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.content.port.ContentRefinerPort
import com.telenews.domain.content.ContentJobSource
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

/**
 * Prompt Layer 1 — 정제 레이어 Ollama 어댑터 (Primary, 무료)
 */
@Component
@Primary
class OllamaContentRefinerAdapter(
    private val ollama: OllamaChatClient,
    private val promptTemplateLoader: PromptTemplateLoader,
) : ContentRefinerPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    companion object {
        private const val IMPORTANCE_FLOOR = 0.3
    }

    override suspend fun refine(sources: List<ContentJobSource>): ContentRefinerPort.RefinedContext {
        val systemPrompt = promptTemplateLoader.load(PromptTemplateKey.REFINE_COMMON)
        val userContent = buildUserContent(sources)
        val raw =
            ollama.chat(
                systemPrompt = systemPrompt,
                userContent = userContent,
                jsonMode = true,
                maxTokens = 1800,
                temperature = 0.4,
            )
        if (raw.isNullOrBlank()) {
            log.warn("Ollama refine 응답 없음 — fallback context 사용")
            return buildFallbackContext(sources)
        }
        return parseResponse(raw, sources)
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

    @Suppress("UNCHECKED_CAST")
    private fun parseResponse(
        raw: String,
        sources: List<ContentJobSource>,
    ): ContentRefinerPort.RefinedContext =
        try {
            val json = extractJson(raw)
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

            val coreMessage =
                map["core_message"]?.toString()
                    ?: sources.firstOrNull()?.articleTitle
                    ?: "핵심 인사이트를 생성했습니다"

            val keyPoints =
                (map["key_points"] as? List<Map<String, Any>>)?.map { kp ->
                    ContentRefinerPort.KeyPoint(
                        point = kp["point"]?.toString() ?: "",
                        sourceIndices = (kp["source_indices"] as? List<Int>) ?: emptyList(),
                        importance = (kp["importance"] as? Number)?.toDouble() ?: 0.5,
                    )
                } ?: emptyList()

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
                riskFactors = (map["risk_factors"] as? List<String>) ?: emptyList(),
                stockMentions = stockMentions,
                overallSentiment = map["overall_sentiment"]?.toString() ?: "NEUTRAL",
                overallImportance = overallImportance,
                suggestedTags = (map["suggested_tags"] as? List<String>) ?: emptyList(),
            )
        } catch (e: Exception) {
            log.warn("Ollama refine 응답 파싱 실패: {}", e.message)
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
}
