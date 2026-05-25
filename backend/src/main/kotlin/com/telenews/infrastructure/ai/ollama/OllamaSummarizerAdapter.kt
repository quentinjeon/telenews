package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.scraper.port.AiSummarizerPort
import com.telenews.application.scraper.port.StockTagResult
import com.telenews.application.scraper.port.SummarizationResult
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.Sentiment
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

/**
 * Ollama 기반 무료 AI 요약 어댑터 (Primary)
 *
 * - 로컬 qwen2.5:3b 모델 사용
 * - JSON 모드로 응답 → AI-OUTPUT 스키마 준수
 * - content_type별 프롬프트는 PromptTemplateLoader에서 동적 로드
 */
@Component
@Primary
class OllamaSummarizerAdapter(
    private val ollama: OllamaChatClient,
    private val promptTemplateLoader: PromptTemplateLoader,
) : AiSummarizerPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    companion object {
        // 네이티브 Ollama(Metal GPU) 기준 입력 상한
        // CPU 환경에서는 OLLAMA_SUMMARIZER_MAX_CHARS=1500 같이 별도 조정 가능
        private const val MAX_INPUT_CHARS = 3000
    }

    override suspend fun summarize(content: String): SummarizationResult = summarize(content, ContentType.NEWS)

    override suspend fun summarize(
        content: String,
        contentType: ContentType,
    ): SummarizationResult {
        val systemPrompt = getSystemPrompt(contentType)
        val truncated = if (content.length > MAX_INPUT_CHARS) content.take(MAX_INPUT_CHARS) else content
        val raw =
            ollama.chat(
                systemPrompt = systemPrompt,
                userContent = truncated,
                jsonMode = true,
                maxTokens = 600,
                temperature = 0.3,
            )
        if (raw.isNullOrBlank()) {
            log.warn("Ollama chat 응답 없음 — fallback 사용 contentType={}", contentType)
            return createFallbackResult(content, contentType)
        }
        return parseResponse(raw, content, contentType)
    }

    override suspend fun isAvailable(): Boolean = ollama.isHealthy()

    private fun getSystemPrompt(contentType: ContentType): String =
        when (contentType) {
            ContentType.NEWS -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_NEWS)
            ContentType.DISCLOSURE -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_DISCLOSURE)
            ContentType.RESEARCH -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_RESEARCH)
        }

    @Suppress("UNCHECKED_CAST")
    private fun parseResponse(
        raw: String,
        original: String,
        contentType: ContentType,
    ): SummarizationResult =
        try {
            val json = extractJson(raw)
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

            val stockTags = parseStockTags(map["stockTags"])
            val contentTypeSpecific = map["contentTypeSpecific"] as? Map<String, Any>

            SummarizationResult(
                title = map["title"] as? String ?: "제목 없음",
                summary = map["summary"] as? String ?: createFallbackResult(original, contentType).summary,
                keywords = (map["keywords"] as? List<*>)?.map { it.toString() } ?: emptyList(),
                category = ArticleCategory.fromString(map["category"] as? String ?: "OTHERS"),
                importanceScore = (map["importanceScore"] as? Number)?.toDouble() ?: 0.5,
                sentiment = Sentiment.fromString(map["sentiment"] as? String ?: "NEUTRAL"),
                disclosureType =
                    contentTypeSpecific?.get("disclosureType") as? String
                        ?: map["disclosureType"] as? String,
                targetPrice =
                    (contentTypeSpecific?.get("targetPrice") as? Number)?.toLong()
                        ?: (map["targetPrice"] as? Number)?.toLong(),
                investmentOpinion =
                    contentTypeSpecific?.get("investmentOpinion") as? String
                        ?: map["investmentOpinion"] as? String,
                stockTags = stockTags,
            )
        } catch (e: Exception) {
            log.warn("Ollama 응답 파싱 실패 contentType={}: {}", contentType, e.message)
            createFallbackResult(original, contentType)
        }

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

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    private fun createFallbackResult(
        content: String,
        contentType: ContentType,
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
