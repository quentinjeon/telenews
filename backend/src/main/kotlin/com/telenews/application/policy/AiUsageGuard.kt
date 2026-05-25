package com.telenews.application.policy

import com.telenews.domain.article.Article
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelLicensePolicy
import org.slf4j.LoggerFactory

/**
 * LLM 호출 전에 채널 정책을 확인하고 사용 가능한 입력 텍스트를 결정한다.
 *
 * 모든 AI 진입점(요약, 임베딩, RAG, 분류)이 이 가드를 거치도록 한다.
 */
object AiUsageGuard {
    private val log = LoggerFactory.getLogger(AiUsageGuard::class.java)

    enum class AiUsageKind { SUMMARY, EMBEDDING, RAG_RETRIEVAL, CLASSIFICATION }

    enum class Decision { ALLOW_FULL, ALLOW_QUOTE_ONLY, DENY }

    data class GuardResult(
        val decision: Decision,
        val inputText: String,
        val reason: String,
    )

    /**
     * [article]을 [usage] 목적으로 LLM에 보내려는 시점에 호출.
     *
     * 정책에 따라:
     *   - ALLOW_FULL: 본문 그대로 사용 가능
     *   - ALLOW_QUOTE_ONLY: 헤드라인 + RSS description 발췌만 사용 (본문 차단)
     *   - DENY: LLM 호출 자체 금지 (BLOCKED)
     */
    fun evaluate(
        article: Article,
        policy: ChannelLicensePolicy,
        usage: AiUsageKind,
    ): GuardResult {
        if (!policy.allowsAnyLlmCall()) {
            return GuardResult(Decision.DENY, "", "channel tier=BLOCKED")
        }

        // 임베딩/RAG는 우리가 생성한 요약문에 대한 것은 항상 허용 (파생 저작물)
        // 단, 본문 자체를 임베딩하려는 경우만 차단
        when (usage) {
            AiUsageKind.SUMMARY, AiUsageKind.CLASSIFICATION -> {
                return if (policy.allowsBodyInLlm()) {
                    GuardResult(
                        decision = Decision.ALLOW_FULL,
                        inputText = "${article.title}\n\n${article.originalContent}",
                        reason = "policy.allowsBodyInLlm=true",
                    )
                } else {
                    val quote =
                        (article.rssDescription ?: "")
                            .take(policy.maxQuoteChars)
                    GuardResult(
                        decision = Decision.ALLOW_QUOTE_ONLY,
                        inputText = "${article.title}\n\n$quote",
                        reason = "tier=${policy.tier}: body 입력 금지, 헤드라인+발췌만 전달",
                    )
                }
            }
            AiUsageKind.EMBEDDING, AiUsageKind.RAG_RETRIEVAL -> {
                // 임베딩 대상은 우리 요약(article.summary)이지만, 만약 summary가 없으면 차단
                if (article.summary.isBlank()) {
                    return GuardResult(Decision.DENY, "", "no derivative summary yet — 임베딩 보류")
                }
                if (!policy.allowDerivativeEmbedding) {
                    return GuardResult(Decision.DENY, "", "policy.allowDerivativeEmbedding=false")
                }
                return GuardResult(
                    decision = Decision.ALLOW_FULL,
                    inputText = "${article.title}\n\n${article.summary}",
                    reason = "embedding 대상은 자체 요약문",
                )
            }
        }
    }

    fun logDecision(
        article: Article,
        channel: Channel?,
        result: GuardResult,
        usage: AiUsageKind,
    ) {
        if (result.decision == Decision.DENY) {
            log.info(
                "[AI_GUARD_DENY] articleId={} channel={} usage={} reason={}",
                article.id,
                channel?.name,
                usage,
                result.reason,
            )
        } else if (result.decision == Decision.ALLOW_QUOTE_ONLY) {
            log.debug(
                "[AI_GUARD_QUOTE_ONLY] articleId={} channel={} usage={} reason={}",
                article.id,
                channel?.name,
                usage,
                result.reason,
            )
        }
    }
}
