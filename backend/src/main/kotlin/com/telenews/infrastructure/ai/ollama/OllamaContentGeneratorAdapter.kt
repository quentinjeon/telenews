package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.content.ArticleSourceExcerptSupport
import com.telenews.application.content.port.ContentGeneratorPort
import com.telenews.application.content.port.ContentRefinerPort.RefinedContext
import com.telenews.domain.content.ContentJobSource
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
        private const val MAX_PROMPT_OVERRIDE_LENGTH = 10_000
    }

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
        val systemPrompt = resolveSystemPrompt(promptKey, promptOverride)
        val userContent = buildUserContent(refinedContext, sources)

        // PRD 20260518-content-make-prompt-control-prd.md F2:
        // TWITTER 는 V29 이후 자유 텍스트 6~10줄 X 스타일 → jsonMode=false
        // BLOG/NEWSLETTER/REPORT 는 여전히 JSON (title/body_markdown 등 파싱 필요)
        val jsonMode = outputFormat != OutputFormat.TWITTER

        val raw =
            ollama.chat(
                systemPrompt = systemPrompt,
                userContent = userContent,
                jsonMode = jsonMode,
                maxTokens = 2500,
                temperature = 0.55,
            )
        if (raw.isNullOrBlank()) {
            log.warn("Ollama generate 응답 없음 — fallback 사용 format={}", outputFormat)
            return buildFallbackResult(outputFormat)
        }

        return when (outputFormat) {
            OutputFormat.TWITTER -> parseTwitterFreeText(raw)
            OutputFormat.BLOG -> parseBlogResponse(raw)
            else -> parseBlogResponse(raw)
        }
    }

    private fun resolveSystemPrompt(
        promptKey: PromptTemplateKey,
        promptOverride: String?,
    ): String {
        val override = promptOverride?.trim()
        if (!override.isNullOrEmpty()) {
            if (override.length > MAX_PROMPT_OVERRIDE_LENGTH) {
                log.warn(
                    "promptOverride 길이 초과 (key={}, length={}) — DB 활성 프롬프트로 폴백",
                    promptKey,
                    override.length,
                )
            } else {
                log.info("promptOverride 사용 (key={}, length={})", promptKey, override.length)
                return override
            }
        }
        return promptTemplateLoader.load(promptKey)
    }

    /**
     * X 스타일 자유 텍스트 응답 파서.
     *
     * V29 이후 GENERATE_TWITTER 는 JSON 이 아닌 6~10줄 자유 텍스트를 반환한다.
     * - 본문은 그대로 contentBody 로 저장
     * - 줄 수가 6~10 범위면 quality 0.9, 그 외 0.6
     * - 280자 초과 줄이 있으면 warnings 에 기록 (X 표시 길이 기준은 별도 검증 필요하므로 단순 char 길이만)
     */
    private fun parseTwitterFreeText(raw: String): ContentGeneratorPort.GeneratedContentResult {
        val cleaned = raw.trim().trim('`').trim()
        val lines = cleaned.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        val warnings = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            if (line.length > TWITTER_MAX_CHARS) {
                warnings.add("${index + 1}번째 줄이 280자를 초과합니다 (${line.length}자)")
            }
        }
        val quality =
            when (lines.size) {
                in 6..10 -> 0.9
                in 4..5, in 11..14 -> 0.7
                else -> 0.5
            }
        return ContentGeneratorPort.GeneratedContentResult(
            contentBody = cleaned,
            contentMeta =
                mapOf(
                    "line_count" to lines.size,
                    "format_style" to "X_FREE_TEXT_V29",
                ),
            qualityScore = quality,
            warnings = warnings,
        )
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

    @Suppress("UNCHECKED_CAST")
    private fun parseBlogResponse(raw: String): ContentGeneratorPort.GeneratedContentResult =
        try {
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

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    private fun calculateBlogQuality(wordCount: Int): Double =
        when {
            wordCount >= 700 -> 0.9
            wordCount >= 400 -> 0.75
            wordCount >= 300 -> 0.6
            else -> 0.4
        }

    private fun buildFallbackResult(outputFormat: OutputFormat): ContentGeneratorPort.GeneratedContentResult {
        val body =
            when (outputFormat) {
                OutputFormat.TWITTER -> "콘텐츠 생성 실패\n→ 로컬 LLM 응답이 없습니다\n- 잠시 후 다시 시도\n핵심: 재시도 권장\n결론: 새로고침 후 재실행"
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
