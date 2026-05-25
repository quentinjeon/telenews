package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.port.ClusterHookGeneratorPort
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 클러스터 AI 헤드라인 훅 일괄 생성 UseCase (Layer 1.5)
 *
 * 처리 흐름:
 *   1) findHookPending: ai_hook IS NULL + status ∈ {PENDING_REVIEW, AUTO_PUBLISHED, PUBLISHED}
 *      + memberCount ≥ 2 + 1시간 backoff
 *   2) 멤버 기사 중요도 top-5 로드 → HookInput 구성
 *   3) generator.generate(...) 호출
 *   4) 결과 검증 후 cluster.withHook() → save
 *
 * 실패 시 ai_hook = null, ai_hook_generated_at = now 로 저장하여 1시간 백오프.
 */
@Service
class GenerateClusterHookUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val hookGenerator: ClusterHookGeneratorPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    suspend fun executeBatch(batchSize: Int = DEFAULT_BATCH_SIZE): Result {
        val backoffCutoff = Instant.now().minus(BACKOFF_HOURS, ChronoUnit.HOURS)
        val candidates =
            clusterRepository.findHookPending(
                minMembers = MIN_MEMBERS,
                backoffCutoff = backoffCutoff,
                limit = batchSize,
            )

        if (candidates.isEmpty()) return Result(0, 0, 0)

        var succeeded = 0
        var failed = 0

        for (cluster in candidates) {
            val clusterId = cluster.id ?: continue
            try {
                val members = loadTopMembers(clusterId)
                if (members.isEmpty()) {
                    log.warn("훅 생성 스킵 — 멤버 0 [clusterId={}]", clusterId)
                    persistFailed(clusterId)
                    failed++
                    continue
                }

                val result = hookGenerator.generate(members)
                val validated = validate(result.hook)

                if (validated != null) {
                    clusterRepository.save(cluster.withHook(validated, result.model))
                    succeeded++
                    log.debug("훅 생성 성공 [clusterId={}, model={}]: {}", clusterId, result.model, validated)
                } else {
                    persistFailed(clusterId)
                    failed++
                    log.debug("훅 생성 실패 (검증 탈락) [clusterId={}]: raw={}", clusterId, result.hook)
                }
            } catch (e: Exception) {
                log.error("훅 생성 예외 [clusterId={}]: {}", clusterId, e.message)
                try {
                    persistFailed(clusterId)
                } catch (_: Exception) {
                }
                failed++
            }
        }

        log.info("클러스터 훅 생성 배치: total={}, ok={}, fail={}", candidates.size, succeeded, failed)
        return Result(total = candidates.size, succeeded = succeeded, failed = failed)
    }

    /**
     * 어드민 강제 재생성 (단일 클러스터, NULL 필터 무시)
     */
    @Transactional
    suspend fun regenerate(clusterId: Long): String? {
        val cluster = clusterRepository.findById(clusterId) ?: return null
        val members = loadTopMembers(clusterId)
        if (members.isEmpty()) return null

        val result = hookGenerator.generate(members)
        val validated =
            validate(result.hook) ?: run {
                persistFailed(clusterId)
                return null
            }

        clusterRepository.save(cluster.withHook(validated, result.model))
        return validated
    }

    private fun loadTopMembers(clusterId: Long): List<ClusterHookGeneratorPort.HookInput> {
        val members = memberRepository.findByClusterId(clusterId)
        return members
            .asSequence()
            .mapNotNull { m -> articleRepository.findById(m.articleId)?.let { it to m } }
            .sortedByDescending { (article, _) -> article.importanceScore }
            .take(TOP_MEMBERS)
            .map { (article, _) ->
                ClusterHookGeneratorPort.HookInput(
                    title = article.title,
                    summary = article.summary,
                    importance = article.importanceScore,
                )
            }.toList()
    }

    /**
     * LLM 출력 검증
     * - null/공백 → null
     * - 8자 미만 또는 80자 초과 → null
     * - 60자 초과는 soft trim
     * - 끝 구두점(. ! ?) 제거
     * - 금지 문자(이모지/물음표/느낌표/따옴표) 포함 시 제거 후 재검증
     */
    private fun validate(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var cleaned = raw.trim()

        cleaned = cleaned.replace(Regex("[?!\"'“”‘’]"), "").trim()

        if (cleaned.length < MIN_HOOK_LENGTH) return null
        if (cleaned.length > MAX_HOOK_HARD_LENGTH) return null

        if (cleaned.length > MAX_HOOK_SOFT_LENGTH) cleaned = cleaned.take(MAX_HOOK_SOFT_LENGTH)

        cleaned = cleaned.trimEnd('.', ',', ' ', '。')

        return cleaned.takeIf { it.isNotBlank() }
    }

    private fun persistFailed(clusterId: Long) {
        val cluster = clusterRepository.findById(clusterId) ?: return
        clusterRepository.save(cluster.withHook(null, null))
    }

    data class Result(
        val total: Int,
        val succeeded: Int,
        val failed: Int,
    )

    companion object {
        const val DEFAULT_BATCH_SIZE = 5
        const val MIN_MEMBERS = 2
        const val TOP_MEMBERS = 5
        const val BACKOFF_HOURS = 1L
        const val MIN_HOOK_LENGTH = 8
        const val MAX_HOOK_SOFT_LENGTH = 60
        const val MAX_HOOK_HARD_LENGTH = 80
    }
}
