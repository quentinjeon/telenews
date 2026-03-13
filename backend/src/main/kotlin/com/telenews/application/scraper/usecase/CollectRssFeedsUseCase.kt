package com.telenews.application.scraper.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
import org.jsoup.Jsoup
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import javax.xml.parsers.DocumentBuilderFactory

/**
 * RSS 피드 자동 수집 UseCase
 * - 활성 RSS 소스를 순회하며 새 기사를 수집
 * - link URL 기반 중복 방지
 * - 수집된 기사는 DRAFT 상태로 저장
 */
@Service
class CollectRssFeedsUseCase(
    private val channelRepository: ChannelRepository,
    private val articleRepository: ArticleRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val httpClient: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(30))
        .build()

    /**
     * 활성 RSS 소스 중 수집 주기가 지난 것들에서 기사 수집
     */
    @Transactional
    fun collectFromAllActiveSources(): CollectionResult {
        val rssSources = channelRepository.findActiveBySourceType(SourceType.NEWS_OUTLET)
            .filter { it.needsScraping() }

        if (rssSources.isEmpty()) {
            log.debug("RSS 수집 대상 소스 없음")
            return CollectionResult(0, 0, 0, emptyList())
        }

        log.info("===== RSS 피드 수집 시작: ${rssSources.size}개 소스 =====")

        var totalCollected = 0
        var totalSkipped = 0
        val errors = mutableListOf<String>()

        for (source in rssSources) {
            try {
                val result = collectFromSource(source)
                totalCollected += result.collected
                totalSkipped += result.skipped
                log.info("RSS 수집 완료: ${source.name} — 신규 ${result.collected}건, 중복 ${result.skipped}건")

                // 수집 완료 시간 업데이트
                channelRepository.save(source.markScraped())
            } catch (e: Exception) {
                val errorMsg = "[${source.name}] ${e.message}"
                errors.add(errorMsg)
                log.error("RSS 수집 실패: $errorMsg", e)
            }
        }

        log.info("===== RSS 피드 수집 완료: 총 ${totalCollected}건 수집, ${totalSkipped}건 중복, ${errors.size}건 오류 =====")
        return CollectionResult(rssSources.size, totalCollected, totalSkipped, errors)
    }

    /**
     * 단일 RSS 소스에서 기사 수집
     */
    fun collectFromSource(source: Channel): SourceCollectionResult {
        val rssUrl = source.rssUrl ?: return SourceCollectionResult(0, 0)

        val request = HttpRequest.newBuilder()
            .uri(URI.create(rssUrl))
            .header("User-Agent", "TeleNews RSS Collector/1.0")
            .timeout(Duration.ofSeconds(30))
            .GET()
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())

        if (response.statusCode() != 200) {
            throw RuntimeException("HTTP ${response.statusCode()} 응답: $rssUrl")
        }

        val body = response.body()
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(body.byteInputStream())
        doc.documentElement.normalize()

        val rootTag = doc.documentElement.tagName
        val items = mutableListOf<RssItem>()

        if (rootTag == "rss") {
            // RSS 2.0
            val itemNodes = doc.getElementsByTagName("item")
            for (i in 0 until itemNodes.length) {
                val node = itemNodes.item(i)
                val item = parseRssItem(node)
                if (item != null) items.add(item)
            }
        } else if (rootTag == "feed") {
            // Atom
            val entryNodes = doc.getElementsByTagName("entry")
            for (i in 0 until entryNodes.length) {
                val node = entryNodes.item(i)
                val item = parseAtomEntry(node)
                if (item != null) items.add(item)
            }
        } else {
            throw RuntimeException("지원하지 않는 피드 형식: $rootTag")
        }

        var collected = 0
        var skipped = 0

        for (item in items) {
            if (item.link == null) {
                skipped++
                continue
            }

            // 중복 체크 (originalUrl 기반)
            if (articleRepository.existsByOriginalUrl(item.link)) {
                skipped++
                continue
            }

            // ── 기사 본문 추출: RSS 요약이 짧으면 실제 기사 페이지에서 전문 스크래핑 ──
            val rssContent = item.description ?: ""
            val fullContent = if (rssContent.length < MIN_CONTENT_LENGTH_FOR_SCRAPE && item.link != null) {
                try {
                    val extracted = extractArticleContent(item.link)
                    if (extracted != null) {
                        log.debug("기사 본문 추출 성공: ${item.title} (${extracted.length}자)")
                        extracted
                    } else {
                        rssContent
                    }
                } catch (e: Exception) {
                    log.warn("기사 본문 추출 실패: ${item.link} — ${e.message}")
                    rssContent
                }
            } else {
                rssContent
            }

            val article = Article.createFromRss(
                channelId = source.id!!,
                title = item.title,
                content = fullContent.ifBlank { item.title },
                originalUrl = item.link,
                author = item.author,
                thumbnailUrl = item.thumbnailUrl,
            )

            articleRepository.save(article)
            collected++
        }

        return SourceCollectionResult(collected, skipped)
    }

    private fun parseRssItem(node: org.w3c.dom.Node): RssItem? {
        if (node !is org.w3c.dom.Element) return null
        // content:encoded에 기사 전문이 들어있고, description은 짧은 요약문
        val contentEncoded = getChildText(node, "content:encoded")
        val description = getChildText(node, "description")
        // 전문 우선, 없으면 description 사용
        val fullContent = contentEncoded ?: description
        // 썸네일 추출은 원본 HTML에서 (태그 제거 전)
        val htmlForThumbnail = contentEncoded ?: description
        return RssItem(
            title = getChildText(node, "title") ?: return null,
            link = getChildText(node, "link"),
            description = fullContent?.let { stripHtmlToText(it) },
            author = getChildText(node, "dc:creator") ?: getChildText(node, "author"),
            pubDate = getChildText(node, "pubDate"),
            thumbnailUrl = extractThumbnailFromRssItem(node, htmlForThumbnail),
        )
    }

    private fun parseAtomEntry(node: org.w3c.dom.Node): RssItem? {
        if (node !is org.w3c.dom.Element) return null
        val link = node.getElementsByTagName("link").let { links ->
            if (links.length > 0) {
                val linkEl = links.item(0) as? org.w3c.dom.Element
                linkEl?.getAttribute("href")?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        }
        // content에 기사 전문이 들어있고, summary는 짧은 요약문 → 전문 우선
        val fullContent = getChildText(node, "content") ?: getChildText(node, "summary")
        val htmlForThumbnail = fullContent
        return RssItem(
            title = getChildText(node, "title") ?: return null,
            link = link,
            description = fullContent?.let { stripHtmlToText(it) },
            author = getChildText(node, "name"),
            pubDate = getChildText(node, "published") ?: getChildText(node, "updated"),
            thumbnailUrl = extractThumbnailFromAtomEntry(node, htmlForThumbnail),
        )
    }

    /**
     * RSS 2.0 아이템에서 썸네일 이미지 URL 추출
     * 우선순위: media:thumbnail > media:content(image) > enclosure(image) > description 내 <img>
     */
    private fun extractThumbnailFromRssItem(
        node: org.w3c.dom.Element,
        description: String?,
    ): String? {
        // 1. media:thumbnail
        getAttributeFromTag(node, "media:thumbnail", "url")?.let { return it }

        // 2. media:content (medium="image" 또는 type="image/...")
        val mediaContents = node.getElementsByTagName("media:content")
        for (i in 0 until mediaContents.length) {
            val el = mediaContents.item(i) as? org.w3c.dom.Element ?: continue
            val medium = el.getAttribute("medium")
            val type = el.getAttribute("type")
            val url = el.getAttribute("url")?.takeIf { it.isNotBlank() } ?: continue
            if (medium == "image" || type?.startsWith("image/") == true) {
                return url
            }
        }

        // 3. enclosure (type="image/...")
        val enclosures = node.getElementsByTagName("enclosure")
        for (i in 0 until enclosures.length) {
            val el = enclosures.item(i) as? org.w3c.dom.Element ?: continue
            val type = el.getAttribute("type")
            val url = el.getAttribute("url")?.takeIf { it.isNotBlank() } ?: continue
            if (type?.startsWith("image/") == true) {
                return url
            }
        }

        // 4. description 내 첫 <img src="...">
        return extractFirstImageFromHtml(description)
    }

    /**
     * Atom 엔트리에서 썸네일 이미지 URL 추출
     * 우선순위: media:thumbnail > media:content > content 내 <img>
     */
    private fun extractThumbnailFromAtomEntry(
        node: org.w3c.dom.Element,
        content: String?,
    ): String? {
        // 1. media:thumbnail
        getAttributeFromTag(node, "media:thumbnail", "url")?.let { return it }

        // 2. media:content
        val mediaContents = node.getElementsByTagName("media:content")
        for (i in 0 until mediaContents.length) {
            val el = mediaContents.item(i) as? org.w3c.dom.Element ?: continue
            val url = el.getAttribute("url")?.takeIf { it.isNotBlank() } ?: continue
            val medium = el.getAttribute("medium")
            val type = el.getAttribute("type")
            if (medium == "image" || type?.startsWith("image/") == true || medium.isNullOrBlank()) {
                return url
            }
        }

        // 3. content 내 첫 <img src="...">
        return extractFirstImageFromHtml(content)
    }

    /**
     * XML 요소에서 특정 태그의 속성값 추출
     */
    private fun getAttributeFromTag(
        node: org.w3c.dom.Element,
        tagName: String,
        attrName: String,
    ): String? {
        val elements = node.getElementsByTagName(tagName)
        if (elements.length > 0) {
            val el = elements.item(0) as? org.w3c.dom.Element
            return el?.getAttribute(attrName)?.takeIf { it.isNotBlank() }
        }
        return null
    }

    /**
     * HTML 문자열에서 첫 번째 <img src="..."> URL 추출 (정규식)
     */
    private fun extractFirstImageFromHtml(html: String?): String? {
        if (html.isNullOrBlank()) return null
        val imgPattern = Regex("""<img[^>]+src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        return imgPattern.find(html)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
    }

    /**
     * HTML 태그를 제거하고 읽기 좋은 텍스트로 변환
     * - <br>, </p>, </div> → 줄바꿈으로 변환
     * - HTML 엔티티 디코딩 (&amp; → &, &nbsp; → 공백 등)
     * - 연속 빈 줄 정리
     */
    private fun stripHtmlToText(html: String): String {
        return html
            // 블록 태그 닫힘 → 줄바꿈
            .replace(Regex("</p>\\s*<p[^>]*>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("</div>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</h[1-6]>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("</blockquote>", RegexOption.IGNORE_CASE), "\n\n")
            // 나머지 HTML 태그 모두 제거
            .replace(Regex("<[^>]+>"), "")
            // HTML 엔티티 디코딩
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace(Regex("&#(\\d+);")) { chr ->
                val code = chr.groupValues[1].toIntOrNull()
                if (code != null && code in 32..126) code.toChar().toString() else ""
            }
            // 연속 빈 줄 정리 (3개 이상 → 2개)
            .replace(Regex("\\n{3,}"), "\n\n")
            // 각 줄 앞뒤 공백 제거
            .lines().joinToString("\n") { it.trim() }
            .trim()
    }

    // ──────────────────────────────────────────────────────────
    //  기사 본문 추출 (실제 기사 URL → HTML → 텍스트)
    // ──────────────────────────────────────────────────────────

    /**
     * 기사 URL에서 본문 텍스트를 추출한다.
     * - 불필요 요소(광고, 메뉴, 사이드바 등) 제거
     * - <article>, [itemprop=articleBody], 본문 클래스 순으로 시도
     * - 최후 수단: 가장 긴 <p> 집합
     *
     * @return 추출된 본문 텍스트 (100자 미만이면 null)
     */
    private fun extractArticleContent(url: String): String? {
        val doc = Jsoup.connect(url)
            .userAgent("Mozilla/5.0 (compatible; TeleNews Bot/1.0)")
            .timeout(SCRAPE_TIMEOUT_MS)
            .followRedirects(true)
            .maxBodySize(MAX_BODY_SIZE)
            .get()

        // 불필요 요소 제거
        doc.select(NOISE_SELECTORS).remove()

        // 1순위: <article> 태그
        extractTextFromElement(doc.selectFirst("article"))?.let { return it }

        // 2순위: itemprop="articleBody"
        extractTextFromElement(doc.selectFirst("[itemprop=articleBody]"))?.let { return it }

        // 3순위: 본문 CSS 클래스/ID 패턴
        for (selector in BODY_SELECTORS) {
            extractTextFromElement(doc.selectFirst(selector))?.let { return it }
        }

        // 4순위: 가장 긴 <p> 태그 집합 (본문 후보)
        val paragraphs = doc.select("p")
            .filter { it.text().length > 30 }
            .joinToString("\n\n") { it.text() }

        return if (paragraphs.length >= MIN_EXTRACTED_LENGTH) paragraphs.trim() else null
    }

    /**
     * 특정 DOM 요소 내 <p> 태그를 수집하여 텍스트로 변환
     */
    private fun extractTextFromElement(el: org.jsoup.nodes.Element?): String? {
        if (el == null) return null
        val text = el.select("p").joinToString("\n\n") { it.text() }
        return if (text.length >= MIN_EXTRACTED_LENGTH) text.trim() else null
    }

    // ──────────────────────────────────────────────────────────

    private fun getChildText(node: org.w3c.dom.Element, tagName: String): String? {
        val elements = node.getElementsByTagName(tagName)
        if (elements.length > 0) {
            return elements.item(0)?.textContent?.trim()?.takeIf { it.isNotBlank() }
        }
        return null
    }

    companion object {
        /** RSS 요약이 이 길이보다 짧으면 기사 페이지에서 본문 추출 시도 */
        private const val MIN_CONTENT_LENGTH_FOR_SCRAPE = 200

        /** 추출된 본문이 이 길이 이상이어야 유효 */
        private const val MIN_EXTRACTED_LENGTH = 100

        /** 기사 페이지 스크래핑 타임아웃 (ms) */
        private const val SCRAPE_TIMEOUT_MS = 15_000

        /** 최대 수신 HTML 크기 (2MB) */
        private const val MAX_BODY_SIZE = 2 * 1024 * 1024

        /** 제거할 노이즈 셀렉터 */
        private const val NOISE_SELECTORS =
            "script, style, noscript, iframe, " +
                "nav, header, footer, aside, " +
                ".ad, .ads, .advertisement, .adsbygoogle, " +
                ".social-share, .sns-share, .share-btn, " +
                ".related-articles, .related-news, .related_news, " +
                ".comments, #comments, .comment-area, " +
                ".sidebar, #sidebar, .side-bar, " +
                ".breadcrumb, .pagination, .paging, " +
                ".copyright, .footer-area, " +
                ".pop-layer, .modal, .popup"

        /** 본문 영역으로 자주 쓰이는 CSS 셀렉터 (한국 언론사 + 해외) */
        private val BODY_SELECTORS = listOf(
            // 한국 언론사 공통
            ".article-body", ".article_body", ".article-content", ".article_content",
            ".article-text", ".article_text", "#article-body", "#article_body",
            "#articleBody", "#articleBodyContents", "#articeBody",
            ".news-body", ".news_body", ".news-content", ".news_content",
            ".newstext", ".news_text", "#newsEndContents", ".news_end",
            "#newsViewArea", ".newsViewArea", "#newsct",
            // 한국 주요 언론사 고유
            "#dic_area",                       // 네이버 뉴스
            ".article_view",                   // 한국경제
            "#article_body",                   // 조선일보
            "#news_body_area",                 // 동아일보
            ".article-body-content",           // 매일경제
            ".view_article",                   // SBS 뉴스
            "#textBody",                       // KBS 뉴스
            ".article-body-view",              // YTN
            // 해외 언론사
            ".story-body", ".story_body", ".story-content",
            ".post-content", ".entry-content", ".content-body",
            ".field--name-body",               // Drupal 기반
            ".StoryBodyCompanionColumn",       // NYT
            "[data-component=text-block]",     // BBC
        )
    }
}

/**
 * RSS 파싱된 아이템
 */
private data class RssItem(
    val title: String,
    val link: String?,
    val description: String?,
    val author: String?,
    val pubDate: String?,
    val thumbnailUrl: String? = null,
)

/**
 * 전체 수집 결과
 */
data class CollectionResult(
    val sourcesProcessed: Int,
    val totalCollected: Int,
    val totalSkipped: Int,
    val errors: List<String>,
)

/**
 * 단일 소스 수집 결과
 */
data class SourceCollectionResult(
    val collected: Int,
    val skipped: Int,
)
