package com.telenews.application.user.usecase.telegram

import com.telenews.application.notification.port.TelegramOutboundPort
import com.telenews.domain.user.UserTelegramLinkRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Telegram bot 이 `/start {token}` 을 수신했을 때 호출되는 핸들러.
 *
 *  - token 으로 row 찾고, 이미 만료됐으면 expired 응답 메시지
 *  - 활성 가능하면 chat_id 채우고 환영 메시지 발송
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3
 *
 * 호출 측: Telegram inbound polling 흐름에서 `/start <token>` 텍스트를 만나면
 * 이 use case 호출. (현재 [com.telenews.infrastructure.telegram.TelegramBotAdapter]
 * 는 channel scrape 만 함 — 추후 별도 bot command 핸들러 추가 필요. 이번 W1
 * 에선 use case 자체만 깔아두고, command handler 는 D6 까지 마무리.)
 */
@Service
@Transactional
class ClaimTelegramLinkUseCase(
    private val repository: UserTelegramLinkRepository,
    private val telegramOutbound: TelegramOutboundPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** @return [Result] — caller(bot handler)가 사용자에게 회신 메시지를 결정. */
    fun execute(
        token: String,
        chatId: Long,
        telegramUsername: String?,
    ): Result {
        val link =
            repository.findByLinkToken(token)
                ?: return Result.NotFound

        if (link.isActive) {
            // 같은 사용자가 같은 chat 으로 재진입 — 환영만
            return Result.AlreadyLinked(userId = link.userId)
        }
        if (link.isExpired) {
            return Result.Expired
        }

        val claimed = repository.save(link.claim(chatId = chatId, username = telegramUsername))

        // 환영 메시지 — 발송 실패해도 link 자체는 성공 처리 (사용자 재시작 가능)
        runBlocking {
            val res =
                telegramOutbound.sendMessage(
                    chatId = chatId,
                    text = WELCOME_MESSAGE,
                    parseMode = TelegramOutboundPort.ParseMode.PLAIN,
                )
            if (res is com.telenews.application.notification.port.SendResult.Failure) {
                log.warn(
                    "환영 메시지 발송 실패 (userId=${claimed.userId}, chatId=$chatId): ${res.description}",
                )
            }
        }

        return Result.Claimed(userId = claimed.userId)
    }

    sealed interface Result {
        data class Claimed(
            val userId: Long,
        ) : Result

        data class AlreadyLinked(
            val userId: Long,
        ) : Result

        data object Expired : Result

        data object NotFound : Result
    }

    companion object {
        const val WELCOME_MESSAGE = """📡 OpenClaw 봇 연결 완료
이제 관심종목에 트리거가 발생하면 이 채팅으로 5줄 브리핑이 도착합니다.

· 가격 ±3% 이상 변동
· 거래량 평소 2배 이상 급증
· DART 공시 발생
· 집중 보도 24시간 내

※ 본 서비스는 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다."""
    }
}
