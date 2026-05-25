package com.telenews.presentation.rest.user

import com.telenews.application.user.dto.CreateTelegramLinkResponse
import com.telenews.application.user.dto.TelegramLinkStatusResponse
import com.telenews.application.user.usecase.telegram.CreateTelegramLinkUseCase
import com.telenews.domain.user.UserTelegramLinkRepository
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Telegram bot 연결 API.
 *
 *   POST /api/v1/users/me/telegram/link   - 신규 deep link 발급
 *   GET  /api/v1/users/me/telegram/status - 현재 연결 상태
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3
 */
@Tag(name = "User Telegram Link", description = "Telegram 봇 연결 API")
@RestController
@RequestMapping("/api/v1/users/me/telegram")
class UserTelegramLinkController(
    private val createTelegramLinkUseCase: CreateTelegramLinkUseCase,
    private val repository: UserTelegramLinkRepository,
) {
    @Operation(summary = "Telegram bot deep link 발급 (TTL 15분)")
    @PostMapping("/link")
    fun createLink(
        @AuthenticationPrincipal principal: UserPrincipal,
    ): ResponseEntity<ApiResponse<CreateTelegramLinkResponse>> =
        ResponseEntity.ok(
            ApiResponse.success(
                createTelegramLinkUseCase.execute(principal.requireUserId()),
            ),
        )

    @Operation(summary = "현재 Telegram 연결 상태")
    @GetMapping("/status")
    fun status(
        @AuthenticationPrincipal principal: UserPrincipal,
    ): ResponseEntity<ApiResponse<TelegramLinkStatusResponse>> {
        val active = repository.findActiveByUserId(principal.requireUserId())
        return ResponseEntity.ok(ApiResponse.success(TelegramLinkStatusResponse.from(active)))
    }
}
