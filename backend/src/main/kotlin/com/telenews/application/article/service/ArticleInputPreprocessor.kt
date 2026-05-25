package com.telenews.application.article.service

import org.jsoup.Jsoup

/**
 * AI 요약 입력 텍스트 전처리기
 *
 * 파이프라인:
 *   1. HTML 태그 제거 (Jsoup)
 *   2. 보일러플레이트 제거 (기자 = , Copyright, 무단 전재, "공유하기" 등)
 *   3. 공백 정규화 (연속 줄바꿈/공백 축약, zero-width 제거)
 *   4. 스마트 트림 (문장 경계 기준, "제목 + 본문 앞 + 마지막 단락" 결합)
 */
object ArticleInputPreprocessor {
    private val BOILERPLATE_REGEXES =
        listOf(
            Regex("""[가-힣A-Za-z]+\s*기자\s*=\s*"""),
            Regex("""[가-힣A-Za-z]+\s*기자\s+[\w.+-]+@[\w.-]+\.\w+"""),
            Regex("""\[[가-힣A-Za-z]+\s*=\s*[가-힣A-Za-z]+\s*기자\]"""),
            Regex("""Copyright\s*[©Ⓒc].*""", RegexOption.IGNORE_CASE),
            Regex("""ⓒ\s*[\w가-힣].*"""),
            Regex("""무단\s*전재.*?금지\.?"""),
            Regex("""재배포\s*금지\.?"""),
            Regex("""▶\s*.*?기사\s*더보기"""),
            Regex("""▶\s*관련\s*기사.*"""),
            Regex("""공유하기"""),
            Regex("""구독하기"""),
            Regex("""\[\s*저작권자.*?\]"""),
            Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL),
        )

    private val ZERO_WIDTH_REGEX = Regex("[​‌‍]")
    private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")
    private val SENTENCE_END_REGEX = Regex("[.?!。]")

    fun preprocess(
        title: String,
        originalContent: String,
        maxChars: Int = 4_000,
    ): String {
        val cleanTitle = title.trim().let { stripHtml(it) }.let { normalizeWhitespace(it) }
        val cleanBody =
            originalContent
                .let { stripHtml(it) }
                .let { removeBoilerplate(it) }
                .let { normalizeWhitespace(it) }
                .trim()

        val titleBudget = cleanTitle.length + 2
        val bodyBudget = (maxChars - titleBudget).coerceAtLeast(0)
        val truncatedBody = smartTruncate(cleanBody, bodyBudget)

        return if (cleanTitle.isBlank()) {
            truncatedBody
        } else {
            "$cleanTitle\n\n$truncatedBody"
        }
    }

    internal fun stripHtml(s: String): String {
        if (s.isBlank()) return ""
        if (!s.contains('<')) return s
        return Jsoup.parse(s).text()
    }

    internal fun removeBoilerplate(s: String): String {
        var result = s
        for (regex in BOILERPLATE_REGEXES) {
            result = regex.replace(result, "")
        }
        return result
    }

    internal fun normalizeWhitespace(s: String): String =
        s
            .replace(ZERO_WIDTH_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .lines()
            .joinToString("\n") { it.trim() }
            .trim()

    /**
     * 문장 경계 기준 트림.
     * - max 이하면 그대로
     * - 초과시: 앞부분 70% + "…[중략]…" + 마지막 단락 일부로 압축
     * - 본문 끝의 종합·결론 단락을 보존하여 요약 품질 향상
     */
    internal fun smartTruncate(
        s: String,
        max: Int,
    ): String {
        if (s.length <= max) return s
        if (max <= 0) return ""
        if (max < 200) return cutOnSentenceBoundary(s, max)

        val headBudget = (max * 0.7).toInt()
        val tailBudget = (max * 0.2).toInt()
        val gap = "\n…[중략]…\n"

        val head = cutOnSentenceBoundary(s, headBudget)
        val tailStart = (s.length - tailBudget).coerceAtLeast(head.length)
        val tailRaw = s.substring(tailStart)
        val tail = cutOnSentenceBoundary(tailRaw, tailBudget, fromStart = false)

        val combined = head + gap + tail
        return if (combined.length <= max) combined else s.take(max)
    }

    private fun cutOnSentenceBoundary(
        s: String,
        budget: Int,
        fromStart: Boolean = true,
    ): String {
        if (s.length <= budget) return s
        return if (fromStart) {
            val candidate = s.take(budget)
            val lastBoundary =
                SENTENCE_END_REGEX
                    .findAll(candidate)
                    .lastOrNull()
                    ?.range
                    ?.last
            if (lastBoundary != null && lastBoundary >= budget / 2) {
                candidate.substring(0, lastBoundary + 1)
            } else {
                candidate
            }
        } else {
            val candidate = s.takeLast(budget)
            val firstBoundary = SENTENCE_END_REGEX.find(candidate)?.range?.last
            if (firstBoundary != null && firstBoundary < budget / 2) {
                candidate.substring(firstBoundary + 1).trimStart()
            } else {
                candidate
            }
        }
    }
}
