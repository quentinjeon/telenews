package com.telenews.application.content.usecase

import com.telenews.application.content.dto.SuggestJobTitleRequest
import com.telenews.application.content.dto.SuggestJobTitleResponse
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.common.DomainException
import com.telenews.infrastructure.ai.ollama.OllamaChatClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.format.DateTimeFormatter

/**
 * PRD 20260518-content-make-prompt-control-prd.md F3:
 * 콘텐츠 만들기 위저드 Step 2 진입 시 소스 기사 기반으로 작업 제목을 AI 가 한 줄 추천.
 *
 * - 입력: articleIds (MANUAL 모드) 또는 LATEST_N 필터
 * - 출력: 15~30자 한국어 단일 문장
 * - Ollama qwen2.5:3b 단발 호출 (max_tokens=80, temperature=0.5)
 * - 후처리: 따옴표 제거, 30자 절단, 줄바꿈 제거
 */
@Service
class SuggestJobTitleUseCase(
    private val articleRepository: ArticleRepository,
    private val ollama: OllamaChatClient,
) {
    private val logger = LoggerFactory.getLogger(this::class.java)

    fun execute(request: SuggestJobTitleRequest): SuggestJobTitleResponse {
        val articles = resolveArticles(request)
        if (articles.isEmpty()) {
            throw DomainException.ContentSourcesEmpty()
        }

        val systemPrompt = SYSTEM_PROMPT
        val userContent = buildUserContent(articles)

        val raw =
            ollama.chat(
                systemPrompt = systemPrompt,
                userContent = userContent,
                jsonMode = false,
                maxTokens = 80,
                temperature = 0.5,
            )

        val title = postProcess(raw, articles)
        logger.info(
            "작업 제목 추천 완료 sources={} suggested='{}'",
            articles.size,
            title,
        )
        return SuggestJobTitleResponse(suggestedTitle = title)
    }

    private fun resolveArticles(request: SuggestJobTitleRequest): List<Article> {
        val ids = request.articleIds
        if (!ids.isNullOrEmpty()) {
            return articleRepository.findByIds(ids).take(SAMPLE_SIZE)
        }
        // LATEST_N 필터 기반
        return articleRepository.findForContentGeneration(
            contentType = request.filterContentType?.let { ContentType.fromString(it) },
            category = request.filterCategory?.let { ArticleCategory.fromString(it) },
            minImportanceScore = request.filterMinScore,
            hoursAgo = request.filterHoursAgo,
            limit = minOf(request.filterN, SAMPLE_SIZE),
        )
    }

    private fun buildUserContent(articles: List<Article>): String =
        buildString {
            appendLine("다음 ${articles.size}개 뉴스 기사의 공통 핵심을 15~30자 한국어 한 줄로 요약하라.")
            appendLine("- 이모지/따옴표/마침표/괄호 금지")
            appendLine("- 명사형 종결 (예: '...가속', '...전환', '...돌파')")
            appendLine("- 종목명/기업명/숫자 활용 가능")
            appendLine()
            articles.forEachIndexed { index, article ->
                val publishedAt =
                    article.publishedAt
                        ?.atZone(java.time.ZoneId.systemDefault())
                        ?.toLocalDateTime()
                        ?.format(DATE_FORMATTER) ?: "최근"
                appendLine("[기사 ${index + 1}] ($publishedAt) ${article.title.take(80)}")
                val snippet = article.summary.take(160).replace("\n", " ")
                if (snippet.isNotBlank()) appendLine("  요약: $snippet")
            }
            appendLine()
            appendLine("출력: 한 줄 제목 (다른 텍스트/따옴표/번호 일절 금지).")
        }

    private fun postProcess(
        raw: String?,
        fallbackArticles: List<Article>,
    ): String {
        if (raw.isNullOrBlank()) {
            logger.warn("작업 제목 추천 LLM 응답 없음 — fallback 사용")
            return buildFallbackTitle(fallbackArticles)
        }
        val firstLine =
            raw
                .lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() }
                ?: return buildFallbackTitle(fallbackArticles)
        val cleaned =
            firstLine
                .trim('"', '\'', '`', '“', '”', '‘', '’', '.', ' ')
                .replace(Regex("^\\d+[.)]\\s*"), "")
                .trim()
        if (cleaned.isBlank()) return buildFallbackTitle(fallbackArticles)
        return cleaned.take(MAX_TITLE_LENGTH)
    }

    private fun buildFallbackTitle(articles: List<Article>): String {
        val first = articles.firstOrNull() ?: return "오늘의 콘텐츠"
        return first.title
            .take(MAX_TITLE_LENGTH)
            .trim()
            .ifBlank { "오늘의 콘텐츠" }
    }

    companion object {
        private const val SAMPLE_SIZE = 5
        private const val MAX_TITLE_LENGTH = 36
        private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
        private val SYSTEM_PROMPT =
            """
            당신은 한국어 뉴스 큐레이션 콘텐츠의 제목을 작성하는 편집자다.
            여러 기사들의 공통 핵심을 15~30자 한국어 단일 문장으로 요약하라.
            - 이모지/따옴표/괄호/마침표/접속사 금지
            - 명사형 종결 권장 (예: '...가속', '...전환', '...돌파')
            - 단 한 줄만 출력. 어떠한 설명/번호/접미사도 출력 금지.
            """.trimIndent()
    }
}
