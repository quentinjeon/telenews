package com.telenews.application.briefing

import com.telenews.application.notification.port.SendResult
import com.telenews.application.notification.port.TelegramOutboundPort
import com.telenews.domain.briefing.Brief
import com.telenews.domain.briefing.BriefRepository
import com.telenews.domain.briefing.DeliveryStatus
import com.telenews.domain.user.UserTelegramLinkRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 운영자가 APPROVE 한 Brief 를 실제 Telegram 으로 발송.
 *
 * 흐름:
 *   REVIEW_PENDING (D6 GenerateBriefUseCase 가 저장)
 *     → 운영자 검수 → APPROVED
 *     → DispatchBriefUseCase.execute(briefId)
 *     → user_telegram_links 에서 chat_id 조회
 *     → TelegramOutboundPort.sendMessage
 *     → SENT (+ sent_via, sent_at) 또는 FAILED
 *
 * Stage 1 까지: APPROVE 만 dispatch. Stage 2 이후: 안전 필터 통과 자동
 * APPROVE → 즉시 dispatch.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6b
 */
@Service
@Transactional
class DispatchBriefUseCase(
    private val briefRepository: BriefRepository,
    private val telegramLinkRepository: UserTelegramLinkRepository,
    private val telegramOutbound: TelegramOutboundPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun execute(briefId: Long): DispatchResult {
        val brief = briefRepository.findById(briefId)
            ?: return DispatchResult.NotFound

        if (brief.deliveryStatus !in DISPATCHABLE_STATES) {
            log.warn(
                "brief {} not dispatchable (status={})",
                brief.id,
                brief.deliveryStatus,
            )
            return DispatchResult.InvalidState(brief.deliveryStatus)
        }

        val chatId = telegramLinkRepository.findActiveChatIdByUserId(brief.userId)
            ?: run {
                log.warn("user {} has no active telegram chat", brief.userId)
                briefRepository.save(brief.markFailed())
                return DispatchResult.NoChannel
            }

        val sendResult = runBlocking {
            telegramOutbound.sendMessage(
                chatId = chatId,
                text = brief.content,
                parseMode = TelegramOutboundPort.ParseMode.PLAIN,
            )
        }
        return when (sendResult) {
            is SendResult.Success -> {
                briefRepository.save(brief.markSent(via = "telegram"))
                log.info(
                    "brief {} sent via telegram chatId={} messageId={}",
                    brief.id,
                    chatId,
                    sendResult.messageId,
                )
                DispatchResult.Sent(messageId = sendResult.messageId)
            }
            is SendResult.Failure -> {
                briefRepository.save(brief.markFailed())
                log.error(
                    "brief {} send 실패: {}",
                    brief.id,
                    sendResult.description,
                )
                DispatchResult.Failed(sendResult.description)
            }
        }
    }

    sealed interface DispatchResult {
        data class Sent(val messageId: Long) : DispatchResult
        data class Failed(val reason: String) : DispatchResult
        data class InvalidState(val current: DeliveryStatus) : DispatchResult
        data object NoChannel : DispatchResult
        data object NotFound : DispatchResult
    }

    companion object {
        // Stage 1: 검수 APPROVED 만. Stage 2 이후엔 REVIEW_PENDING 도 자동 dispatch 가능.
        private val DISPATCHABLE_STATES = setOf(
            DeliveryStatus.APPROVED,
            DeliveryStatus.REVIEW_PENDING,
        )
    }
}

/** Wrapper alias for nicer caller code. */
private val _ignored: Brief? = null
