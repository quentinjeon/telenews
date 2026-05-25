package com.telenews.application.scraper.usecase

import com.telenews.application.scraper.service.CopyrightMarkerDetector
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleCopyrightAudit
import com.telenews.domain.article.ArticleCopyrightAuditRepository
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentSource
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
import com.telenews.domain.classification.ArticleTheme
import com.telenews.domain.classification.ArticleThemeRepository
import com.telenews.domain.classification.CategoryRuleRepository
import com.telenews.domain.theme.ThemeRepository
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
 * - 수집 즉시 분류 규칙 적용하여 테마 매핑
 */
@Service
class CollectRssFeedsUseCase(
    private val channelRepository: ChannelRepository,
    private val articleRepository: ArticleRepository,
    private val categoryRuleRepository: CategoryRuleRepository,
    private val articleThemeRepository: ArticleThemeRepository,
    private val themeRepository: ThemeRepository,
    private val copyrightAuditRepository: ArticleCopyrightAuditRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val httpClient: HttpClient =
        HttpClient
            .newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build()

    /**
     * 활성 RSS 소스 중 수집 주기가 지난 것들에서 기사 수집
     */
    fun collectFromAllActiveSources(): CollectionResult = collectFromAllActiveSourcesWithProgress(null, forceCollect = false)

    /**
     * 활성 RSS 소스 중 수집 주기가 지난 것들에서 기사 수집 (진행 상황 콜백 포함)
     *
     * @Transactional을 메서드 전체에 걸지 않음 — HTTP 요청 동안 DB 커넥션을 점유하면 안 되므로
     * 트랜잭션은 collectFromSourceTransactional()에서 소스별로 개별 적용
     *
     * @param onProgress 진행 상황 콜백
     * @param forceCollect true이면 needsScraping() 필터를 무시하고 모든 활성 소스에서 수집
     */
    fun collectFromAllActiveSourcesWithProgress(
        onProgress: ((RssCollectionProgress) -> Unit)?,
        forceCollect: Boolean = false,
    ): CollectionResult {
        val allActiveSources =
            channelRepository
                .findActiveBySourceType(SourceType.NEWS_OUTLET)
                .filter { it.licensePolicy.allowsCollection() }
        val rssSources =
            if (forceCollect) {
                allActiveSources
            } else {
                allActiveSources.filter { it.needsScraping() }
            }

        if (forceCollect) {
            log.info("강제 수집 모드: needsScraping() 필터 무시, 전체 활성 소스 ${rssSources.size}개 대상")
        }

        val skippedSourceCount = allActiveSources.size - rssSources.size

        if (rssSources.isEmpty()) {
            log.debug("RSS 수집 대상 소스 없음 (활성: ${allActiveSources.size}개, 스킵: ${skippedSourceCount}개)")
            return CollectionResult(
                sourcesProcessed = 0,
                totalCollected = 0,
                totalSkipped = 0,
                errors = emptyList(),
                skippedSources = skippedSourceCount,
                totalActiveSources = allActiveSources.size,
                forceCollect = forceCollect,
            )
        }

        log.info("===== RSS 피드 수집 시작: ${rssSources.size}개 소스 (활성: ${allActiveSources.size}개, 스킵: ${skippedSourceCount}개) =====")

        var totalCollected = 0
        var totalSkipped = 0
        val errors = mutableListOf<String>()
        val sourceDetails = mutableListOf<SourceDetail>()

        for ((index, source) in rssSources.withIndex()) {
            // 진행 상황 콜백
            onProgress?.invoke(
                RssCollectionProgress(
                    totalSources = rssSources.size,
                    processedSources = index,
                    currentSource = source.name,
                ),
            )

            try {
                val result = collectFromSource(source)
                totalCollected += result.collected
                totalSkipped += result.skipped
                sourceDetails.add(
                    SourceDetail(
                        sourceId = source.id!!,
                        sourceName = source.name,
                        collected = result.collected,
                        skipped = result.skipped,
                    ),
                )
                log.info("RSS 수집 완료: ${source.name} — 신규 ${result.collected}건, 중복 ${result.skipped}건")
            } catch (e: Exception) {
                val errorMsg = "[${source.name}] ${e.message}"
                errors.add(errorMsg)
                sourceDetails.add(
                    SourceDetail(
                        sourceId = source.id!!,
                        sourceName = source.name,
                        collected = 0,
                        skipped = 0,
                        error = e.message,
                    ),
                )
                log.error("RSS 수집 실패: $errorMsg", e)
            }
        }

        // 최종 진행 상황 콜백
        onProgress?.invoke(
            RssCollectionProgress(
                totalSources = rssSources.size,
                processedSources = rssSources.size,
                currentSource = null,
            ),
        )

        log.info("===== RSS 피드 수집 완료: 총 ${totalCollected}건 수집, ${totalSkipped}건 중복, ${errors.size}건 오류 =====")
        return CollectionResult(
            sourcesProcessed = rssSources.size,
            totalCollected = totalCollected,
            totalSkipped = totalSkipped,
            errors = errors,
            sourceDetails = sourceDetails,
            skippedSources = skippedSourceCount,
            totalActiveSources = allActiveSources.size,
            forceCollect = forceCollect,
        )
    }

    /**
     * 단일 RSS 소스에서 기사 수집
     *
     * HTTP 요청(RSS fetch + 기사 스크래핑)은 트랜잭션 밖에서 실행하고,
     * DB 저장만 saveArticles()에서 트랜잭션으로 처리한다.
     * 이를 통해 HTTP I/O 동안 DB 커넥션을 점유하지 않는다.
     */
    fun collectFromSource(source: Channel): SourceCollectionResult {
        val rssUrl = source.rssUrl ?: return SourceCollectionResult(0, 0)
        val policy = source.licensePolicy
        if (!policy.allowsCollection()) {
            log.info("BLOCKED 정책 소스 스킵: ${source.name}")
            return SourceCollectionResult(0, 0)
        }

        val request =
            HttpRequest
                .newBuilder()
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
        // 비표준 HTML 태그(<meta>, <script async> 등)를 포함하는 RSS 피드 처리
        val sanitizedBody = sanitizeRssXml(body)
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        // XXE 방지
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(sanitizedBody.byteInputStream())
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

            // ── 전문 수집 전략 (HTTP I/O — 트랜잭션 밖) ─────────────────────
            // 정책이 본문 저장을 허용하지 않으면 웹 스크래핑 자체를 스킵하여
            // 불필요한 트래픽·법적 리스크를 줄인다.
            val rssDescription = item.description ?: ""
            val (fullContent, contentSource) =
                if (policy.storesFullContent()) {
                    resolveFullContent(item = item, rssDescription = rssDescription)
                } else {
                    null to ContentSource.RSS_FEED
                }

            // DB 저장은 트랜잭션 내에서 처리
            val saveResult =
                saveArticleIfNew(
                    channelId = source.id!!,
                    title = item.title,
                    link = item.link,
                    rssDescription = rssDescription,
                    fullContent = fullContent,
                    contentSource = contentSource,
                    author = item.author,
                    thumbnailUrl = item.thumbnailUrl,
                    policy = policy,
                )
            if (saveResult) collected++ else skipped++
        }

        // 수집 완료 시간 업데이트 (트랜잭션 내)
        markSourceScraped(source)

        return SourceCollectionResult(collected, skipped)
    }

    /**
     * 기사 중복 체크 후 저장 (소스별 트랜잭션)
     * @return true: 저장됨, false: 중복으로 스킵
     */
    @Transactional
    fun saveArticleIfNew(
        channelId: Long,
        title: String,
        link: String,
        rssDescription: String,
        fullContent: String?,
        contentSource: ContentSource,
        author: String?,
        thumbnailUrl: String?,
        policy: ChannelLicensePolicy = ChannelLicensePolicy.DEFAULT,
    ): Boolean {
        if (articleRepository.existsByOriginalUrl(link)) {
            return false
        }

        // 본문/이미지 내 저작권 마커 감지 → 정책 강등(downgrade) — Defense in Depth
        val effectivePolicy =
            CopyrightMarkerDetector.downgradeIfNeeded(
                policy = policy,
                content = fullContent ?: rssDescription,
            )

        val article =
            Article.createFromRss(
                channelId = channelId,
                title = title,
                rssDescription = rssDescription.ifBlank { title },
                fullContent = fullContent,
                contentSource = contentSource,
                originalUrl = link,
                author = author,
                thumbnailUrl = thumbnailUrl,
                policy = effectivePolicy,
            )

        val saved = articleRepository.save(article)
        classifyArticleByRules(saved)

        // 감사 로그 기록
        saved.id?.let { articleId ->
            val audit =
                ArticleCopyrightAudit.fromPolicy(
                    articleId = articleId,
                    channelId = channelId,
                    originalPolicy = policy,
                    effectivePolicy = effectivePolicy,
                    hadFullContent = !fullContent.isNullOrBlank(),
                    hadThumbnail = !thumbnailUrl.isNullOrBlank(),
                )
            try {
                copyrightAuditRepository.save(audit)
            } catch (e: Exception) {
                log.warn("저작권 감사 로그 저장 실패 [id=$articleId]: ${e.message}")
            }
        }
        return true
    }

    /**
     * 소스 수집 완료 시간 업데이트 (별도 트랜잭션)
     */
    @Transactional
    fun markSourceScraped(source: Channel) {
        channelRepository.save(source.markScraped())
    }

    private fun parseRssItem(node: org.w3c.dom.Node): RssItem? {
        if (node !is org.w3c.dom.Element) return null
        val contentEncoded = getChildText(node, "content:encoded")
        val description = getChildText(node, "description")
        val htmlForThumbnail = contentEncoded ?: description
        return RssItem(
            title = getChildText(node, "title") ?: return null,
            link = getChildText(node, "link"),
            // description: RSS 원본 요약 (반드시 description 태그 사용)
            description = description?.let { stripHtmlToText(it) },
            // contentEncoded: content:encoded 전문 (평문 변환)
            contentEncoded = contentEncoded?.let { stripHtmlToText(it) },
            author = getChildText(node, "dc:creator") ?: getChildText(node, "author"),
            pubDate = getChildText(node, "pubDate"),
            thumbnailUrl = extractThumbnailFromRssItem(node, htmlForThumbnail),
        )
    }

    private fun parseAtomEntry(node: org.w3c.dom.Node): RssItem? {
        if (node !is org.w3c.dom.Element) return null
        val link =
            node.getElementsByTagName("link").let { links ->
                if (links.length > 0) {
                    val linkEl = links.item(0) as? org.w3c.dom.Element
                    linkEl?.getAttribute("href")?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        val atomContent = getChildText(node, "content")
        val atomSummary = getChildText(node, "summary")
        val htmlForThumbnail = atomContent ?: atomSummary
        return RssItem(
            title = getChildText(node, "title") ?: return null,
            link = link,
            // Atom의 summary = 짧은 요약 (RSS description 역할)
            description = atomSummary?.let { stripHtmlToText(it) },
            // Atom의 content = 전문 (content:encoded 역할)
            contentEncoded = atomContent?.let { stripHtmlToText(it) },
            author = getChildText(node, "name"),
            pubDate = getChildText(node, "published") ?: getChildText(node, "updated"),
            thumbnailUrl = extractThumbnailFromAtomEntry(node, htmlForThumbnail),
        )
    }

    /**
     * 전문 콘텐츠 결정 전략
     *
     * 우선순위:
     * 1. RSS content:encoded / Atom content 가 충분히 길면 CONTENT_ENCODED
     * 2. 원문 URL 웹 스크래핑 시도 → 성공하면 WEB_SCRAPED
     * 3. paywall 감지 → PAYWALL (rssDescription만 사용)
     * 4. 스크래핑 실패 → SCRAPE_FAILED (rssDescription fallback)
     * 5. content:encoded도 없고 description만 있으면 → RSS_FEED
     *
     * @return Pair(fullContent: String?, contentSource: ContentSource)
     *         fullContent가 null이면 rssDescription을 original_content로 사용
     */
    private fun resolveFullContent(
        item: RssItem,
        rssDescription: String,
    ): Pair<String?, ContentSource> {
        // 1순위: content:encoded / Atom content 전문이 충분히 길면 그대로 사용
        val encodedContent = item.contentEncoded
        if (encodedContent != null && encodedContent.length >= MIN_FULL_CONTENT_LENGTH) {
            log.debug("전문 수집 (CONTENT_ENCODED): ${item.title?.take(40)} (${encodedContent.length}자)")
            return encodedContent to ContentSource.CONTENT_ENCODED
        }

        // 2순위: 원문 URL 웹 스크래핑
        val url = item.link ?: return (encodedContent ?: null) to ContentSource.RSS_FEED

        return try {
            val scraped = extractArticleContent(url)
            when {
                scraped != null && scraped.length >= MIN_FULL_CONTENT_LENGTH -> {
                    log.debug("전문 수집 (WEB_SCRAPED): ${item.title?.take(40)} (${scraped.length}자)")
                    scraped to ContentSource.WEB_SCRAPED
                }
                scraped != null && isPaywallIndicator(scraped) -> {
                    log.debug("Paywall 감지: ${item.title?.take(40)}")
                    null to ContentSource.PAYWALL
                }
                else -> {
                    // 스크래핑 결과가 짧음 → RSS description fallback
                    val fallback = encodedContent?.takeIf { it.isNotBlank() }
                    fallback to ContentSource.RSS_FEED
                }
            }
        } catch (e: Exception) {
            log.warn("웹 스크래핑 실패: $url — ${e.message}")
            val fallback = encodedContent?.takeIf { it.isNotBlank() }
            fallback to ContentSource.SCRAPE_FAILED
        }
    }

    /**
     * Paywall 가능성 감지 (스크래핑 결과가 너무 짧고 구독 관련 키워드 존재)
     */
    private fun isPaywallIndicator(text: String): Boolean {
        if (text.length > 300) return false
        val lower = text.lowercase()
        return PAYWALL_KEYWORDS.any { lower.contains(it) }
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
        return imgPattern
            .find(html)
            ?.groupValues
            ?.get(1)
            ?.takeIf { it.isNotBlank() }
    }

    /**
     * HTML 태그를 제거하고 읽기 좋은 텍스트로 변환
     * - <br>, </p>, </div> → 줄바꿈으로 변환
     * - HTML 엔티티 디코딩 (&amp; → &, &nbsp; → 공백 등)
     * - 연속 빈 줄 정리
     */
    private fun stripHtmlToText(html: String): String =
        html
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
            .lines()
            .joinToString("\n") { it.trim() }
            .trim()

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
        val doc =
            Jsoup
                .connect(url)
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
        val paragraphs =
            doc
                .select("p")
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

    private fun getChildText(
        node: org.w3c.dom.Element,
        tagName: String,
    ): String? {
        val elements = node.getElementsByTagName(tagName)
        if (elements.length > 0) {
            return elements
                .item(0)
                ?.textContent
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }
        return null
    }

    /**
     * 수집된 기사에 분류 규칙을 적용하여 테마 매핑 + Article.category 업데이트
     * - 우선순위가 가장 높은 (첫 번째) 매칭 테마의 slug로 ArticleCategory 결정
     */
    private fun classifyArticleByRules(article: Article) {
        try {
            val rules = categoryRuleRepository.findAllActiveOrderByPriority()
            if (rules.isEmpty()) return

            val articleId = article.id ?: return
            val matchedThemes = mutableSetOf<Long>()
            var primaryThemeId: Long? = null // 최고 우선순위 매칭 테마

            for (rule in rules) {
                if (rule.matches(article.title, article.originalContent, article.channelId)) {
                    if (rule.themeId in matchedThemes) continue
                    if (articleThemeRepository.existsByArticleIdAndThemeId(articleId, rule.themeId)) continue

                    val articleTheme =
                        ArticleTheme.createFromRule(
                            articleId = articleId,
                            themeId = rule.themeId,
                            ruleId = rule.id!!,
                        )
                    articleThemeRepository.save(articleTheme)
                    matchedThemes.add(rule.themeId)

                    // 첫 번째 매칭 = 최고 우선순위 테마
                    if (primaryThemeId == null) {
                        primaryThemeId = rule.themeId
                    }

                    categoryRuleRepository.save(rule.incrementMatchCount())
                }
            }

            // 최고 우선순위 매칭 테마의 slug → ArticleCategory 업데이트
            if (primaryThemeId != null) {
                val theme = themeRepository.findById(primaryThemeId)
                if (theme != null) {
                    val newCategory = ArticleCategory.fromThemeSlug(theme.slug)
                    if (newCategory != article.category) {
                        articleRepository.save(article.updateCategory(newCategory))
                        log.debug("기사 카테고리 변경: [${article.title.take(30)}] → ${newCategory.displayName}")
                    }
                }
                log.debug("기사 자동 분류: [${article.title.take(30)}] → ${matchedThemes.size}개 테마")
            }
        } catch (e: Exception) {
            log.warn("기사 자동 분류 실패: [${article.title.take(30)}] — ${e.message}")
        }
    }

    /**
     * 비표준 HTML 태그가 포함된 RSS XML을 정리
     * - <meta ...> → 제거 (self-closing이 아닌 HTML void 태그)
     * - <script ...>...</script> → 블록 전체 제거
     * - <br>, <hr>, <img> → self-closing으로 변환
     * - HTML void <link rel="..." href="..."> 태그만 self-closing (RSS <link>URL</link>는 보존)
     * - CDATA 밖의 이스케이프되지 않은 & → &amp;로 변환
     *
     * 주의: RSS의 정상적인 <link>URL</link>는 건드리지 않음
     */
    private fun sanitizeRssXml(xml: String): String {
        var result = xml
        // <meta ...> 태그 제거 (self-closing이 아닌 것)
        result = result.replace(Regex("<meta[^/]*?>"), "")
        result = result.replace(Regex("</meta>"), "")
        // <script ...>...</script> 블록 제거
        result = result.replace(Regex("<script[^>]*>.*?</script>", RegexOption.DOT_MATCHES_ALL), "")
        // <script ...> 닫히지 않은 태그도 제거
        result = result.replace(Regex("<script[^>]*>"), "")
        // <video ...>...</video> 블록 제거 (HTML boolean 속성이 XML에서 유효하지 않음)
        result = result.replace(Regex("<video[^>]*>.*?</video>", RegexOption.DOT_MATCHES_ALL), "")
        result = result.replace(Regex("<video[^>]*>"), "")
        // <iframe ...>...</iframe> 블록 제거
        result = result.replace(Regex("<iframe[^>]*>.*?</iframe>", RegexOption.DOT_MATCHES_ALL), "")
        result = result.replace(Regex("<iframe[^>]*>"), "")
        // HTML void <link rel="..." ...> 태그만 self-closing (속성이 있는 것만)
        // RSS의 <link>http://...</link>는 속성이 없으므로 매칭 안됨
        result = result.replace(Regex("<link\\s+([^>]*?)(?<!/)>"), "<link $1/>")
        // <br>, <hr>, <img> self-closing 변환
        result = result.replace(Regex("<(br|hr)(\\s[^/]*?)?>"), "<$1$2/>")
        // <img ...> 태그: self-closing으로 변환하고 </img> 제거
        result = result.replace(Regex("<img([^>]*?)(?<!/)>"), "<img$1/>")
        result = result.replace(Regex("</img>"), "")
        // <input ...> 태그도 self-closing
        result = result.replace(Regex("<input([^>]*?)(?<!/)>"), "<input$1/>")
        result = result.replace(Regex("</input>"), "")
        // HTML 블록/인라인 태그 제거 (RSS/Atom에 불필요한 HTML 요소)
        // <div ...>, </div>, <span ...>, </span>, <form ...>, </form>,
        // <section>, <article>, <aside>, <nav>, <header>, <footer>, <main>,
        // <figure>, <figcaption>, <button>, <label>, <fieldset>,
        // <table>, <thead>, <tbody>, <tr>, <td>, <th>,
        // <ul>, <ol>, <li>, <dl>, <dt>, <dd>,
        // <strong>, <em>, <b>, <i>, <u>, <small>, <sup>, <sub>, <s>, <del>, <ins>
        val htmlBlockTags =
            listOf(
                "div",
                "span",
                "form",
                "section",
                "article",
                "aside",
                "nav",
                "header",
                "footer",
                "main",
                "figure",
                "figcaption",
                "button",
                "label",
                "fieldset",
                "legend",
                "select",
                "option",
                "optgroup",
                "textarea",
                "table",
                "thead",
                "tbody",
                "tfoot",
                "tr",
                "td",
                "th",
                "caption",
                "colgroup",
                "col",
                "ul",
                "ol",
                "li",
                "dl",
                "dt",
                "dd",
                "strong",
                "em",
                "b",
                "i",
                "u",
                "small",
                "sup",
                "sub",
                "s",
                "del",
                "ins",
                "abbr",
                "cite",
                "code",
                "pre",
                "blockquote",
                "details",
                "summary",
                "dialog",
                "noscript",
            )
        val htmlTagPattern = htmlBlockTags.joinToString("|")
        result = result.replace(Regex("<(?:$htmlTagPattern)(\\s[^>]*)?>", RegexOption.IGNORE_CASE), "")
        result = result.replace(Regex("</(?:$htmlTagPattern)>", RegexOption.IGNORE_CASE), "")
        // <a href="...">...</a> — 앵커 태그 내용은 보존하되 태그 자체만 제거
        result = result.replace(Regex("<a\\s[^>]*>", RegexOption.IGNORE_CASE), "")
        result = result.replace(Regex("</a>", RegexOption.IGNORE_CASE), "")
        // <p ...>, </p> 태그 제거
        result = result.replace(Regex("<p(\\s[^>]*)?>", RegexOption.IGNORE_CASE), "")
        result = result.replace(Regex("</p>", RegexOption.IGNORE_CASE), "")
        // <style ...>...</style> 블록 제거
        result = result.replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
        result = result.replace(Regex("<style[^>]*>", RegexOption.IGNORE_CASE), "")
        // CDATA 밖의 이스케이프되지 않은 & 처리
        // &로 시작하되 이미 &amp; &lt; &gt; &quot; &apos; &#... 형태가 아닌 것만 변환
        result = result.replace(Regex("&(?!amp;|lt;|gt;|quot;|apos;|#)"), "&amp;")
        return result
    }

    companion object {
        /** 전문으로 인정하는 최소 글자 수 (이 이상이면 CONTENT_ENCODED 또는 WEB_SCRAPED로 판정) */
        private const val MIN_FULL_CONTENT_LENGTH = 500

        /** 추출된 본문이 이 길이 이상이어야 유효 */
        private const val MIN_EXTRACTED_LENGTH = 100

        /** 기사 페이지 스크래핑 타임아웃 (ms) */
        private const val SCRAPE_TIMEOUT_MS = 10_000

        /** 최대 수신 HTML 크기 (2MB) */
        private const val MAX_BODY_SIZE = 2 * 1024 * 1024

        /** Paywall 감지 키워드 */
        private val PAYWALL_KEYWORDS =
            listOf(
                "subscribe",
                "subscription",
                "premium",
                "paywall",
                "sign in to read",
                "구독",
                "유료",
                "프리미엄",
                "로그인이 필요",
                "회원 전용",
            )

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
        private val BODY_SELECTORS =
            listOf(
                // 한국 언론사 공통
                ".article-body",
                ".article_body",
                ".article-content",
                ".article_content",
                ".article-text",
                ".article_text",
                "#article-body",
                "#article_body",
                "#articleBody",
                "#articleBodyContents",
                "#articeBody",
                ".news-body",
                ".news_body",
                ".news-content",
                ".news_content",
                ".newstext",
                ".news_text",
                "#newsEndContents",
                ".news_end",
                "#newsViewArea",
                ".newsViewArea",
                "#newsct",
                // 한국 주요 언론사 고유
                "#dic_area", // 네이버 뉴스
                ".article_view", // 한국경제
                "#article_body", // 조선일보
                "#news_body_area", // 동아일보
                ".article-body-content", // 매일경제
                ".view_article", // SBS 뉴스
                "#textBody", // KBS 뉴스
                ".article-body-view", // YTN
                // 해외 언론사
                ".story-body",
                ".story_body",
                ".story-content",
                ".post-content",
                ".entry-content",
                ".content-body",
                ".field--name-body", // Drupal 기반
                ".StoryBodyCompanionColumn", // NYT
                "[data-component=text-block]", // BBC
            )
    }
}

/**
 * RSS 파싱된 아이템
 */
private data class RssItem(
    val title: String,
    val link: String?,
    /** RSS <description> 또는 Atom <summary> 원본 요약 */
    val description: String?,
    /** RSS <content:encoded> 또는 Atom <content> 전문 (없으면 null) */
    val contentEncoded: String? = null,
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
    /** 소스별 상세 수집 결과 */
    val sourceDetails: List<SourceDetail> = emptyList(),
    /** 수집 대상에서 needsScraping() 필터로 제외된 소스 수 */
    val skippedSources: Int = 0,
    /** 전체 활성 소스 수 */
    val totalActiveSources: Int = 0,
    /** 강제 수집 모드 여부 */
    val forceCollect: Boolean = false,
)

/**
 * 소스별 상세 수집 결과
 */
data class SourceDetail(
    val sourceId: Long,
    val sourceName: String,
    val collected: Int,
    val skipped: Int,
    val error: String? = null,
)

/**
 * 단일 소스 수집 결과
 */
data class SourceCollectionResult(
    val collected: Int,
    val skipped: Int,
)
