package com.telenews.application.content

import com.telenews.domain.article.Article
import com.telenews.domain.content.ContentJobSource

/**
 * 콘텐츠 생성 파이프라인용 원문 발췌 유틸.
 *
 * - 기사 선택 시 [resolveExcerpt] 로 스냅샷 저장
 * - Layer 1/2 user 메시지에 [appendExcerptsBlock] 으로 주입
 */
object ArticleSourceExcerptSupport {
    const val PER_ARTICLE_MAX_CHARS = 1_000
    const val TOTAL_EXCERPT_BUDGET_CHARS = 3_500

    /**
     * articles.originalContent → summary → title 순으로 원문 후보를 고르고 정규화·발췌한다.
     */
    fun resolveExcerpt(article: Article): String {
        val raw =
            article.originalContent
                .trim()
                .ifBlank { article.summary.trim() }
                .ifBlank { article.title.trim() }
        return normalizePlainText(raw).take(PER_ARTICLE_MAX_CHARS)
    }

    /**
     * 스냅샷된 소스 목록에서 원문 발췌 블록을 user 프롬프트에 추가한다.
     * 총 길이가 [TOTAL_EXCERPT_BUDGET_CHARS] 를 넘으면 기사별 균등 축소한다.
     */
    fun appendExcerptsBlock(
        builder: StringBuilder,
        sources: List<ContentJobSource>,
    ) {
        val excerpts =
            sources
                .sortedBy { it.priorityRank }
                .mapNotNull { source ->
                    val text = source.articleOriginalExcerpt?.trim().orEmpty()
                    if (text.isBlank()) return@mapNotNull null
                    source.priorityRank to Pair(source.articleTitle, text)
                }
        if (excerpts.isEmpty()) return

        val trimmed = trimExcerptsToBudget(excerpts)
        builder.appendLine()
        builder.appendLine("【참고 원문 발췌】")
        trimmed.forEach { (rank, title, text) ->
            builder.appendLine("[$rank] $title")
            builder.appendLine(text)
            builder.appendLine()
        }
    }

    internal fun normalizePlainText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun trimExcerptsToBudget(excerpts: List<Pair<Int, Pair<String, String>>>): List<Triple<Int, String, String>> {
        var total = excerpts.sumOf { it.second.second.length }
        if (total <= TOTAL_EXCERPT_BUDGET_CHARS) {
            return excerpts.map { (rank, pair) -> Triple(rank, pair.first, pair.second) }
        }
        val perCap = (TOTAL_EXCERPT_BUDGET_CHARS / excerpts.size).coerceAtLeast(200)
        return excerpts.map { (rank, pair) ->
            Triple(rank, pair.first, pair.second.take(perCap))
        }
    }
}
