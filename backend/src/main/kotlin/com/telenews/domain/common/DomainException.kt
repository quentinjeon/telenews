package com.telenews.domain.common

/**
 * 도메인 예외 계층 — sealed class로 모든 도메인 에러를 타입 안전하게 관리
 */
sealed class DomainException(
    override val message: String,
    val errorCode: String,
) : RuntimeException(message) {
    // Article 관련 예외
    class ArticleNotFound(
        id: Long,
    ) : DomainException("아티클을 찾을 수 없습니다: $id", "ARTICLE_NOT_FOUND")

    class ArticleAlreadyPublished(
        id: Long,
    ) : DomainException("이미 발행된 아티클입니다: $id", "ARTICLE_ALREADY_PUBLISHED")

    class InvalidArticleTransition(
        id: Long,
        from: String,
        to: String,
    ) : DomainException("아티클 상태 전환 불가: $id ($from → $to)", "INVALID_ARTICLE_TRANSITION")

    // Channel 관련 예외
    class ChannelNotFound(
        id: Long,
    ) : DomainException("채널을 찾을 수 없습니다: $id", "CHANNEL_NOT_FOUND")

    class ChannelAlreadyExists(
        telegramId: String,
    ) : DomainException("이미 등록된 채널입니다: $telegramId", "CHANNEL_ALREADY_EXISTS")

    class InvalidChannelUrl(
        url: String,
    ) : DomainException("유효하지 않은 텔레그램 URL입니다: $url", "INVALID_CHANNEL_URL")

    class NewsOutletAlreadyExists(
        rssUrl: String,
    ) : DomainException("이미 등록된 신문사입니다: $rssUrl", "NEWS_OUTLET_ALREADY_EXISTS")

    // RawMessage 관련 예외
    class MessageNotFound(
        id: Long,
    ) : DomainException("메시지를 찾을 수 없습니다: $id", "MESSAGE_NOT_FOUND")

    class MessageAlreadyProcessed(
        id: Long,
    ) : DomainException("이미 처리된 메시지입니다: $id", "MESSAGE_ALREADY_PROCESSED")

    // AI 요약 관련 예외
    class SummarizationFailed(
        reason: String,
    ) : DomainException("AI 요약 실패: $reason", "SUMMARIZATION_FAILED")

    // Stock 관련 예외
    class StockNotFound : DomainException {
        constructor(id: Long) : super("종목을 찾을 수 없습니다: $id", "STOCK_NOT_FOUND")
        constructor(code: String) : super("종목을 찾을 수 없습니다: $code", "STOCK_NOT_FOUND")
    }

    class StockAlreadyExists(
        code: String,
    ) : DomainException("이미 등록된 종목입니다: $code", "STOCK_ALREADY_EXISTS")

    // Theme 관련 예외
    class ThemeNotFound(
        id: Long,
    ) : DomainException("테마를 찾을 수 없습니다: $id", "THEME_NOT_FOUND")

    class ThemeAlreadyExists(
        name: String,
    ) : DomainException("이미 등록된 테마입니다: $name", "THEME_ALREADY_EXISTS")

    class ThemeSlugAlreadyExists(
        slug: String,
    ) : DomainException("이미 사용 중인 슬러그입니다: $slug", "THEME_SLUG_ALREADY_EXISTS")

    class InvalidRssUrl(
        url: String,
    ) : DomainException("유효하지 않은 RSS URL입니다: $url", "INVALID_RSS_URL")

    // CategoryRule 관련 예외
    class CategoryRuleNotFound(
        id: Long,
    ) : DomainException("분류 규칙을 찾을 수 없습니다: $id", "CATEGORY_RULE_NOT_FOUND")

    class CategoryRuleAlreadyExists(
        name: String,
    ) : DomainException("이미 등록된 분류 규칙입니다: $name", "CATEGORY_RULE_ALREADY_EXISTS")

    class CategoryRuleStillActive(
        id: Long,
    ) : DomainException(
            "활성 상태의 분류 규칙은 삭제할 수 없습니다. 먼저 비활성화하세요. (id=$id)",
            "CATEGORY_RULE_STILL_ACTIVE",
        )

    // User 관련 예외
    class UserNotFound(
        id: Long,
    ) : DomainException("사용자를 찾을 수 없습니다: $id", "USER_NOT_FOUND")

    class UserAlreadyExists(
        username: String,
    ) : DomainException("이미 등록된 사용자입니다: $username", "USER_ALREADY_EXISTS")

    // Agent 관련 예외
    class SignalNotFound(
        id: Long,
    ) : DomainException("시그널을 찾을 수 없습니다: $id", "SIGNAL_NOT_FOUND")

    class WatchlistLimitExceeded(
        maxSize: Int,
    ) : DomainException("관심종목은 최대 ${maxSize}개까지 등록할 수 있습니다", "WATCHLIST_LIMIT_EXCEEDED")

    class WatchlistAlreadyExists(
        stockCode: String,
    ) : DomainException("이미 등록된 관심종목입니다: $stockCode", "WATCHLIST_ALREADY_EXISTS")

    class PortfolioNotFound(
        id: Long,
    ) : DomainException("포트폴리오를 찾을 수 없습니다: $id", "PORTFOLIO_NOT_FOUND")

    // 인증 관련 예외
    class Unauthorized(
        reason: String = "인증이 필요합니다",
    ) : DomainException(reason, "UNAUTHORIZED")

    class AccessDenied(
        reason: String = "접근 권한이 없습니다",
    ) : DomainException(reason, "ACCESS_DENIED")

    // Content 생성 관련 예외
    class ContentJobNotFound(
        id: Long,
    ) : DomainException("콘텐츠 생성 작업을 찾을 수 없습니다: $id", "CONTENT_JOB_NOT_FOUND")

    class ContentJobAlreadyRunning : DomainException("이미 실행 중인 콘텐츠 생성 작업이 있습니다", "CONTENT_JOB_ALREADY_RUNNING")

    class ContentJobInvalidTransition(
        id: Long,
        from: String,
        to: String,
    ) : DomainException("콘텐츠 작업 상태 전환 불가: $id ($from → $to)", "CONTENT_JOB_INVALID_TRANSITION")

    class ContentJobRetryExceeded(
        id: Long,
        retryCount: Int,
    ) : DomainException("최대 재시도 횟수를 초과했습니다: $id (retry=$retryCount)", "CONTENT_JOB_RETRY_EXCEEDED")

    class GeneratedContentNotFound(
        id: Long,
    ) : DomainException("생성된 콘텐츠를 찾을 수 없습니다: $id", "GENERATED_CONTENT_NOT_FOUND")

    class ContentInvalidTransition(
        id: Long,
        from: String,
        to: String,
    ) : DomainException("콘텐츠 상태 전환 불가: $id ($from → $to)", "CONTENT_INVALID_TRANSITION")

    class ContentSourcesEmpty : DomainException("선택된 소스 기사가 없습니다", "CONTENT_SOURCES_EMPTY")

    class ContentSourcesTooMany(
        max: Int,
    ) : DomainException("소스 기사는 최대 ${max}개까지 선택할 수 있습니다", "CONTENT_SOURCES_TOO_MANY")

    // 프롬프트 템플릿 관련 예외
    class PromptTemplateNotFound(
        key: String,
    ) : DomainException("프롬프트 템플릿을 찾을 수 없습니다: $key", "PROMPT_TEMPLATE_NOT_FOUND")

    class PromptVersionNotFound(
        key: String,
        version: Int,
    ) : DomainException("프롬프트 버전을 찾을 수 없습니다: $key v$version", "PROMPT_VERSION_NOT_FOUND")

    class PromptKeyAlreadyActive(
        key: String,
        version: Int,
    ) : DomainException("이미 활성화된 버전입니다: $key v$version", "PROMPT_KEY_ALREADY_ACTIVE")

    class DryRunLimitExceeded(
        createdBy: String,
    ) : DomainException("오늘 드라이런 한도를 초과했습니다: $createdBy (최대 20회/일)", "DRY_RUN_LIMIT_EXCEEDED")

    // 자동 발행 규칙 관련 예외
    class PublishRuleNotFound(
        id: Long,
    ) : DomainException("자동 발행 규칙을 찾을 수 없습니다: $id", "PUBLISH_RULE_NOT_FOUND")

    // 일반 리소스
    class ResourceNotFound(
        resourceType: String,
        key: String,
    ) : DomainException("$resourceType not found: $key", "${resourceType.uppercase()}_NOT_FOUND")
}
