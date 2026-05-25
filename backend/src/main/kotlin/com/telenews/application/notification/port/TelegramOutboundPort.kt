package com.telenews.application.notification.port

/**
 * Telegram bot 으로 메시지를 발송하는 outbound port.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D2
 *      Docs/prd/20260525-wow-moments-integration-prd.md §9.2 (Telegram 발신)
 *
 * 인바운드(scrape)는 [com.telenews.application.scraper.port.TelegramScraperPort]
 * 가 담당. 두 포트는 같은 bot token 을 공유하지만 *책임이 다르므로* 분리한다.
 *
 * 사용처:
 *  - Brief dispatch (Why Moved? · Silent Move · Morning Signal · Diary)
 *  - 환영 메시지 (사용자가 deep link 로 bot 시작 시)
 *  - 운영자 검수 큐 알림 (운영자 chat_id 지정 시)
 *
 * 안전 제약 — caller 가 책임지는 것:
 *  - text 안에 PII / 비밀 금지 (로그에 남음)
 *  - text 길이 ≤ 4096 chars (Bot API 한도)
 *  - inlineKeyboard 의 callback_data ≤ 64 bytes (Bot API 한도)
 */
interface TelegramOutboundPort {
    /**
     * 단일 chat 에 메시지 발송. 성공 시 [SendResult.Success] 와
     * Telegram 이 부여한 messageId 반환. 실패 시 [SendResult.Failure] 와
     * 에러 사유 (Bot API description) 반환.
     */
    suspend fun sendMessage(
        chatId: Long,
        text: String,
        parseMode: ParseMode = ParseMode.MARKDOWN_V2,
        inlineKeyboard: InlineKeyboard? = null,
        disableLinkPreview: Boolean = true,
    ): SendResult

    enum class ParseMode { PLAIN, MARKDOWN_V2, HTML }
}

/**
 * Bot API InlineKeyboardMarkup 의 도메인 표현.
 *
 * 각 row 는 button 리스트, 각 button 은 (label, callback_data | url) 1쌍.
 * Brief 발송 시:
 *   - 상단 row: 행동 버튼 (예: [DART 원문] [관련 보도] — 보통 1~2개)
 *   - 하단 row: 피드백 4개 [👍][👎][🚩][📤] (callback_data 로 응답)
 */
data class InlineKeyboard(
    val rows: List<List<Button>>,
) {
    sealed interface Button {
        val label: String

        /** Bot 내부 처리용 callback. payload ≤ 64 bytes. */
        data class Callback(
            override val label: String,
            val data: String,
        ) : Button

        /** 외부 URL 로 점프. */
        data class Url(
            override val label: String,
            val url: String,
        ) : Button
    }
}

sealed interface SendResult {
    data class Success(
        val messageId: Long,
    ) : SendResult

    data class Failure(
        val errorCode: Int?,
        val description: String,
    ) : SendResult
}
