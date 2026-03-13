package com.telenews.application.scraper.port

import com.telenews.domain.message.RawMessage

/**
 * 텔레그램 스크래핑 포트 (출력 어댑터 인터페이스)
 * - Application 레이어에서 정의, Infrastructure 레이어에서 구현
 */
interface TelegramScraperPort {

    /**
     * 특정 채널에서 최신 메시지 스크래핑
     * @param channelUsername 텔레그램 채널 username (e.g., "cryptonews")
     * @param afterMessageId 이 메시지 ID 이후의 메시지만 가져옴 (증분 스크래핑)
     * @return 수집된 원본 메시지 목록
     */
    suspend fun scrapeChannel(
        channelUsername: String,
        channelId: Long,
        afterMessageId: Long? = null,
    ): List<RawMessage>

    /**
     * Bot API 연결 상태 확인
     */
    suspend fun isConnected(): Boolean
}
