package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.content.port.ContentGeneratorPort
import com.telenews.application.content.port.ContentRefinerPort.RefinedContext
import com.telenews.domain.content.OutputFormat
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

/**
 * Prompt Layer 2 — 포맷 생성 레이어 Ollama 어댑터 (Primary, 무료)
 */
@Component
@Primary
class OllamaContentGeneratorAdapter(
    private val ollama: OllamaChatClient,
    private val promptTemplateLoader: PromptTemplateLoader,
) : ContentGeneratorPort {

    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    companion object {
        private const val TWITTER_MAX_CHARS = 280
        private const val BLOG_MIN_WORDS = 300
    }

    override suspend fun generate(
        refinedContext: RefinedContext,
        outputFormat: OutputFormat,
    ): ContentGeneratorPort.GeneratedContentResult {
        val promptKey = when (outputFormat) {
            OutputFormat.TWITTER -> PromptTemplateKey.GENERATE_TWITTER
            OutputFormat.BLOG -> PromptTemplateKey.GENERATE_BLOG
            OutputFormat.NEWSLETTER -> PromptTemplateKey.GENERATE_NEWSLETTER
            OutputFormat.REPORT -> PromptTemplateKey.GENERATE_REPORT
        }
        val systemPrompt = promptTemplateLoader.load(promptKey)
        val userContent = buildUserContent(refinedContext)

        val raw = ollama.chat(
            systemPrompt = systemPrompt,
            userContent = userContent,
            jsonMode = true,
            maxTokens = 2500,
            temperature = 0.55,
        )
        if (raw.isNullOrBlank()) {
            log.warn("Ollama generate 응답 없음 — fallback 사용 format={}", outputFormat)
            return buildFallbackResult(outputFormat)
        }

        return when (outputFormat) {
            OutputFormat.TWITTER -> parseTwitterResponse(raw)
            OutputFormat.BLOG -> parseBlogResponse(raw)
            else -> parseBlogResponse(raw)
        }
    }

    private fun buildUserContent(ctx: RefinedContext): String = buildString {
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
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseTwitterResponse(raw: String): ContentGeneratorPort.GeneratedContentResult {
        return try {
            val json = extractJson(raw)
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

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
            log.warn("트위터 응답 파싱 실패: {}", e.message)
            ContentGeneratorPort.GeneratedContentResult(
                contentBody = raw,
                contentMeta = null,
                qualityScore = 0.5,
                warnings = listOf("JSON 파싱 실패 — 원시 텍스트 저장됨"),
            )
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseBlogResponse(raw: String): ContentGeneratorPort.GeneratedContentResult {
        return try {
            val json = extractJson(raw)
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any>

            val wordCount = (map["word_count"] as? Int) ?: 0
            val warnings = mutableListOf<String>()
            if (wordCount in 1..(BLOG_MIN_WORDS - 1)) {
                warnings.add("블로그 분량이 부족합니다 (${wordCount}자, 권장 300자 이상)")
            }

            val bodyMarkdown = map["body_markdown"]?.toString() ?: raw
            val title = map["title"]?.toString() ?: ""
            val contentBody = if (title.isNotBlank()) "# $title\n\n$bodyMarkdown" else bodyMarkdown

            ContentGeneratorPort.GeneratedContentResult(
                contentBody = contentBody,
                contentMeta = map,
                qualityScore = calculateBlogQuality(wordCount.coerceAtLeast(contentBody.length / 2)),
                warnings = warnings,
            )
        } catch (e: Exception) {
            log.warn("블로그 응답 파싱 실패: {}", e.message)
            ContentGeneratorPort.GeneratedContentResult(
                contentBody = raw,
                contentMeta = null,
                qualityScore = 0.5,
                warnings = listOf("JSON 파싱 실패 — 원시 텍스트 저장됨"),
            )
        }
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

    private fun calculateBlogQuality(wordCount: Int): Double = when {
        wordCount >= 700 -> 0.9
        wordCount >= 400 -> 0.75
        wordCount >= 300 -> 0.6
        else -> 0.4
    }

    private fun buildFallbackResult(outputFormat: OutputFormat): ContentGeneratorPort.GeneratedContentResult {
        val body = when (outputFormat) {
            OutputFormat.TWITTER -> "[1/3] AI 콘텐츠 생성에 실패해 임시 메시지를 표시합니다.\n\n[2/3] TeleNews 백엔드에서 자동 재시도 예정입니다.\n\n[3/3] #TeleNews #투자"
            else -> "# 콘텐츠 생성 실패\n\n현재 로컬 LLM이 응답하지 않아 임시 콘텐츠를 표시합니다. 다시 시도해 주세요."
        }
        return ContentGeneratorPort.GeneratedContentResult(
            contentBody = body,
            contentMeta = null,
            qualityScore = 0.3,
            warnings = listOf("Ollama 응답 실패 — fallback 콘텐츠"),
        )
    }
}
