package com.telenews.application.scraper.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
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

            val article = Article.createFromRss(
                channelId = source.id!!,
                title = item.title,
                content = item.description ?: item.title,
                originalUrl = item.link,
                author = item.author,
            )

            articleRepository.save(article)
            collected++
        }

        return SourceCollectionResult(collected, skipped)
    }

    private fun parseRssItem(node: org.w3c.dom.Node): RssItem? {
        if (node !is org.w3c.dom.Element) return null
        return RssItem(
            title = getChildText(node, "title") ?: return null,
            link = getChildText(node, "link"),
            description = getChildText(node, "description"),
            author = getChildText(node, "dc:creator") ?: getChildText(node, "author"),
            pubDate = getChildText(node, "pubDate"),
        )
    }

    private fun parseAtomEntry(node: org.w3c.dom.Node): RssItem? {
        if (node !is org.w3c.dom.Element) return null
        val link = node.getElementsByTagName("link").let { links ->
            if (links.length > 0) {
                val linkEl = links.item(0) as? org.w3c.dom.Element
                linkEl?.getAttribute("href")?.takeIf { it.isNotBlank() }
            } else null
        }
        return RssItem(
            title = getChildText(node, "title") ?: return null,
            link = link,
            description = getChildText(node, "summary") ?: getChildText(node, "content"),
            author = getChildText(node, "name"),
            pubDate = getChildText(node, "published") ?: getChildText(node, "updated"),
        )
    }

    private fun getChildText(node: org.w3c.dom.Element, tagName: String): String? {
        val elements = node.getElementsByTagName(tagName)
        if (elements.length > 0) {
            return elements.item(0)?.textContent?.trim()?.takeIf { it.isNotBlank() }
        }
        return null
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
