package com.telenews.domain.common

/**
 * 도메인 예외 계층 — sealed class로 모든 도메인 에러를 타입 안전하게 관리
 */
sealed class DomainException(
    override val message: String,
    val errorCode: String,
) : RuntimeException(message) {

    // Article 관련 예외
    class ArticleNotFound(id: Long) :
        DomainException("아티클을 찾을 수 없습니다: $id", "ARTICLE_NOT_FOUND")

    class ArticleAlreadyPublished(id: Long) :
        DomainException("이미 발행된 아티클입니다: $id", "ARTICLE_ALREADY_PUBLISHED")

    class InvalidArticleTransition(id: Long, from: String, to: String) :
        DomainException("아티클 상태 전환 불가: $id ($from → $to)", "INVALID_ARTICLE_TRANSITION")

    // Channel 관련 예외
    class ChannelNotFound(id: Long) :
        DomainException("채널을 찾을 수 없습니다: $id", "CHANNEL_NOT_FOUND")

    class ChannelAlreadyExists(telegramId: String) :
        DomainException("이미 등록된 채널입니다: $telegramId", "CHANNEL_ALREADY_EXISTS")

    class InvalidChannelUrl(url: String) :
        DomainException("유효하지 않은 텔레그램 URL입니다: $url", "INVALID_CHANNEL_URL")

    class NewsOutletAlreadyExists(rssUrl: String) :
        DomainException("이미 등록된 신문사입니다: $rssUrl", "NEWS_OUTLET_ALREADY_EXISTS")

    // RawMessage 관련 예외
    class MessageNotFound(id: Long) :
        DomainException("메시지를 찾을 수 없습니다: $id", "MESSAGE_NOT_FOUND")

    class MessageAlreadyProcessed(id: Long) :
        DomainException("이미 처리된 메시지입니다: $id", "MESSAGE_ALREADY_PROCESSED")

    // AI 요약 관련 예외
    class SummarizationFailed(reason: String) :
        DomainException("AI 요약 실패: $reason", "SUMMARIZATION_FAILED")

    // Stock 관련 예외
    class StockNotFound(id: Long) :
        DomainException("종목을 찾을 수 없습니다: $id", "STOCK_NOT_FOUND")

    class StockAlreadyExists(code: String) :
        DomainException("이미 등록된 종목입니다: $code", "STOCK_ALREADY_EXISTS")

    // Theme 관련 예외
    class ThemeNotFound(id: Long) :
        DomainException("테마를 찾을 수 없습니다: $id", "THEME_NOT_FOUND")

    class ThemeAlreadyExists(name: String) :
        DomainException("이미 등록된 테마입니다: $name", "THEME_ALREADY_EXISTS")

    class ThemeSlugAlreadyExists(slug: String) :
        DomainException("이미 사용 중인 슬러그입니다: $slug", "THEME_SLUG_ALREADY_EXISTS")

    class InvalidRssUrl(url: String) :
        DomainException("유효하지 않은 RSS URL입니다: $url", "INVALID_RSS_URL")

    // CategoryRule 관련 예외
    class CategoryRuleNotFound(id: Long) :
        DomainException("분류 규칙을 찾을 수 없습니다: $id", "CATEGORY_RULE_NOT_FOUND")

    class CategoryRuleAlreadyExists(name: String) :
        DomainException("이미 등록된 분류 규칙입니다: $name", "CATEGORY_RULE_ALREADY_EXISTS")

    // 인증 관련 예외
    class Unauthorized(reason: String = "인증이 필요합니다") :
        DomainException(reason, "UNAUTHORIZED")

    class AccessDenied(reason: String = "접근 권한이 없습니다") :
        DomainException(reason, "ACCESS_DENIED")
}
