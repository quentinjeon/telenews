package com.telenews.domain.article

import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

/**
 * 아티클 Repository 포트 (인터페이스)
 */
interface ArticleRepository {
    fun findById(id: Long): Article?
    fun findAllPublished(pageable: Pageable): Page<Article>
    fun findByCategory(category: ArticleCategory, pageable: Pageable): Page<Article>
    fun findByKeyword(keyword: String, pageable: Pageable): Page<Article>
    fun findByChannelId(channelId: Long, pageable: Pageable): Page<Article>
    fun findBySourceType(sourceType: SourceType, pageable: Pageable): Page<Article>
    fun findByStatus(status: ArticleStatus, pageable: Pageable): Page<Article>
    fun findByStatusIn(statuses: List<ArticleStatus>, pageable: Pageable): Page<Article>
    fun findDrafts(): List<Article>
    fun findAllByStatusIn(statuses: List<ArticleStatus>): List<Article>
    fun save(article: Article): Article
    fun saveAll(articles: List<Article>): List<Article>
    fun deleteById(id: Long)
    fun existsByRawMessageId(rawMessageId: Long): Boolean
    fun existsByOriginalUrl(originalUrl: String): Boolean
    fun countByStatus(status: ArticleStatus): Long
}
