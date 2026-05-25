package com.telenews.presentation.common

import com.telenews.domain.common.DomainException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * 글로벌 예외 처리기
 * - DomainException을 HTTP 상태 코드로 매핑
 */
@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(DomainException::class)
    fun handleDomainException(e: DomainException): ResponseEntity<ApiResponse<Nothing>> {
        val status =
            when (e) {
                is DomainException.ArticleNotFound,
                is DomainException.ChannelNotFound,
                is DomainException.MessageNotFound,
                is DomainException.StockNotFound,
                is DomainException.ThemeNotFound,
                is DomainException.CategoryRuleNotFound,
                is DomainException.PortfolioNotFound,
                is DomainException.SignalNotFound,
                is DomainException.UserNotFound,
                is DomainException.PublishRuleNotFound,
                is DomainException.ContentJobNotFound,
                is DomainException.GeneratedContentNotFound,
                -> HttpStatus.NOT_FOUND

                is DomainException.ArticleAlreadyPublished,
                is DomainException.ChannelAlreadyExists,
                is DomainException.MessageAlreadyProcessed,
                is DomainException.NewsOutletAlreadyExists,
                is DomainException.StockAlreadyExists,
                is DomainException.ThemeAlreadyExists,
                is DomainException.ThemeSlugAlreadyExists,
                is DomainException.CategoryRuleAlreadyExists,
                is DomainException.CategoryRuleStillActive,
                is DomainException.WatchlistAlreadyExists,
                is DomainException.UserAlreadyExists,
                is DomainException.ContentJobAlreadyRunning,
                -> HttpStatus.CONFLICT

                is DomainException.WatchlistLimitExceeded,
                is DomainException.ContentSourcesEmpty,
                is DomainException.ContentSourcesTooMany,
                is DomainException.ContentJobRetryExceeded,
                -> HttpStatus.BAD_REQUEST

                is DomainException.InvalidChannelUrl,
                is DomainException.InvalidArticleTransition,
                is DomainException.InvalidRssUrl,
                is DomainException.ContentJobInvalidTransition,
                is DomainException.ContentInvalidTransition,
                -> HttpStatus.BAD_REQUEST

                is DomainException.SummarizationFailed -> HttpStatus.INTERNAL_SERVER_ERROR
                is DomainException.Unauthorized -> HttpStatus.UNAUTHORIZED
                is DomainException.AccessDenied -> HttpStatus.FORBIDDEN

                is DomainException.PromptTemplateNotFound -> HttpStatus.NOT_FOUND
                is DomainException.PromptVersionNotFound -> HttpStatus.NOT_FOUND
                is DomainException.PromptKeyAlreadyActive -> HttpStatus.CONFLICT
                is DomainException.DryRunLimitExceeded -> HttpStatus.TOO_MANY_REQUESTS
                is DomainException.ResourceNotFound -> HttpStatus.NOT_FOUND
            }

        log.warn("도메인 예외 발생: [${e.errorCode}] ${e.message}")

        return ResponseEntity
            .status(status)
            .body(ApiResponse.error(e.errorCode, e.message))
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgument(e: IllegalArgumentException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("잘못된 요청: ${e.message}")
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ApiResponse.error("BAD_REQUEST", e.message ?: "잘못된 요청입니다"))
    }

    @ExceptionHandler(Exception::class)
    fun handleGenericException(e: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.error("예상하지 못한 예외 발생", e)
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.error("INTERNAL_ERROR", "서버 내부 오류가 발생했습니다"))
    }
}
