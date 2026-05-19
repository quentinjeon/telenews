package com.telenews.presentation.rest.user

import com.telenews.application.user.dto.AddWatchlistRequest
import com.telenews.application.user.dto.UpdateWatchlistRequest
import com.telenews.application.user.dto.WatchlistItemDto
import com.telenews.application.user.usecase.watchlist.AddWatchlistUseCase
import com.telenews.application.user.usecase.watchlist.GetWatchlistUseCase
import com.telenews.application.user.usecase.watchlist.RemoveWatchlistUseCase
import com.telenews.application.user.usecase.watchlist.UpdateWatchlistUseCase
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "User Watchlist", description = "관심종목 API")
@RestController
@RequestMapping("/api/v1/users/me/watchlist")
class UserWatchlistController(
    private val getWatchlistUseCase: GetWatchlistUseCase,
    private val addWatchlistUseCase: AddWatchlistUseCase,
    private val removeWatchlistUseCase: RemoveWatchlistUseCase,
    private val updateWatchlistUseCase: UpdateWatchlistUseCase,
) {

    @Operation(summary = "관심종목 목록 조회")
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: UserPrincipal,
    ): ResponseEntity<ApiResponse<List<WatchlistItemDto>>> =
        ResponseEntity.ok(ApiResponse.success(getWatchlistUseCase.getByUserId(principal.requireUserId())))

    @Operation(summary = "관심종목 추가")
    @PostMapping
    fun add(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestBody request: AddWatchlistRequest,
    ): ResponseEntity<ApiResponse<WatchlistItemDto>> {
        val item = addWatchlistUseCase.execute(principal.requireUserId(), request)
        return ResponseEntity.ok(ApiResponse.success(item))
    }

    @Operation(summary = "관심종목 수정 (알림/메모/정렬)")
    @PatchMapping("/{stockCode}")
    fun update(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable stockCode: String,
        @RequestBody request: UpdateWatchlistRequest,
    ): ResponseEntity<ApiResponse<WatchlistItemDto>> {
        val item = updateWatchlistUseCase.execute(principal.requireUserId(), stockCode, request)
        return ResponseEntity.ok(ApiResponse.success(item))
    }

    @Operation(summary = "관심종목 삭제")
    @DeleteMapping("/{stockCode}")
    fun remove(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable stockCode: String,
    ): ResponseEntity<ApiResponse<Unit>> {
        removeWatchlistUseCase.execute(principal.requireUserId(), stockCode)
        return ResponseEntity.ok(ApiResponse.success(Unit))
    }
}
