package com.telenews.application.policy

import com.telenews.domain.article.ArticleCopyrightAuditRepository
import com.telenews.domain.article.ArticleRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 저작권 보존 기간(retentionDays) 만료 기사의 본문·요약·썸네일을 마스킹한다.
 *
 * 채널 정책에 retentionDays가 설정된 경우에만 동작하며, 만료 시각이 지난
 * 감사 로그를 찾아 해당 기사의 민감 필드를 NULL로 비운다.
 *
 * 메타데이터(제목, 원문 URL, 게시 시각, 통계)는 보존한다.
 */
@Service
class CopyrightRetentionJob(
    private val articleRepository: ArticleRepository,
    private val auditRepository: ArticleCopyrightAuditRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 하루 한 번 (자정 5분 후) 실행.
     * 실측 데이터가 많아지면 cron 설정값을 외부화한다.
     */
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    fun runRetentionSweep() {
        val now = Instant.now()
        val expired = auditRepository.findExpiredBefore(now, BATCH_LIMIT)
        if (expired.isEmpty()) {
            log.debug("저작권 보존 만료 대상 없음")
            return
        }

        log.info("===== 저작권 보존 만료 처리 시작: {}건 =====", expired.size)
        var masked = 0
        for (audit in expired) {
            try {
                val article = articleRepository.findById(audit.articleId) ?: continue
                val maskedArticle =
                    article.copy(
                        originalContent = article.title,
                        rssDescription = null,
                        fullContent = null,
                        thumbnailUrl = null,
                        contentLength = article.title.length,
                        updatedAt = now,
                    )
                articleRepository.save(maskedArticle)
                auditRepository.deleteByArticleId(audit.articleId)
                masked++
            } catch (e: Exception) {
                log.error("보존 만료 마스킹 실패 [articleId=${audit.articleId}]: ${e.message}")
            }
        }
        log.info("===== 저작권 보존 만료 처리 완료: {}건 마스킹 =====", masked)
    }

    companion object {
        private const val BATCH_LIMIT = 500
    }
}
