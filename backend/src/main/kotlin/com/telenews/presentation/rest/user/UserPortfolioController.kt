package com.telenews.presentation.rest.user

import com.telenews.application.user.dto.AddPositionRequest
import com.telenews.application.user.dto.PortfolioItemDto
import com.telenews.application.user.dto.ReducePositionRequest
import com.telenews.application.user.usecase.portfolio.AddPositionUseCase
import com.telenews.application.user.usecase.portfolio.GetPortfolioUseCase
import com.telenews.application.user.usecase.portfolio.ReducePositionUseCase
import com.telenews.application.user.usecase.portfolio.RemovePortfolioUseCase
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "User Portfolio", description = "포트폴리오 API")
@RestController
@RequestMapping("/api/v1/users/me/portfolio")
class UserPortfolioController(
    private val getPortfolioUseCase: GetPortfolioUseCase,
    private val addPositionUseCase: AddPositionUseCase,
    private val reducePositionUseCase: ReducePositionUseCase,
    private val removePortfolioUseCase: RemovePortfolioUseCase,
) {

    @Operation(summary = "포트폴리오 보유 종목 조회")
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: UserPrincipal,
    ): ResponseEntity<ApiResponse<List<PortfolioItemDto>>> =
        ResponseEntity.ok(ApiResponse.success(getPortfolioUseCase.getByUserId(principal.requireUserId())))

    @Operation(summary = "매수 (신규/추가 매수)")
    @PostMapping
    fun addPosition(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestBody request: AddPositionRequest,
    ): ResponseEntity<ApiResponse<PortfolioItemDto>> {
        val item = addPositionUseCase.execute(principal.requireUserId(), request)
        return ResponseEntity.ok(ApiResponse.success(item))
    }

    @Operation(summary = "매도 (수량 감소; 전량 매도 시 종목 삭제)")
    @PostMapping("/{stockCode}/reduce")
    fun reducePosition(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable stockCode: String,
        @RequestBody request: ReducePositionRequest,
    ): ResponseEntity<ApiResponse<PortfolioItemDto?>> {
        val item = reducePositionUseCase.execute(principal.requireUserId(), stockCode, request)
        return ResponseEntity.ok(ApiResponse.success(item))
    }

    @Operation(summary = "포트폴리오 종목 삭제 (강제)")
    @DeleteMapping("/{stockCode}")
    fun remove(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable stockCode: String,
    ): ResponseEntity<ApiResponse<Unit>> {
        removePortfolioUseCase.execute(principal.requireUserId(), stockCode)
        return ResponseEntity.ok(ApiResponse.success(Unit))
    }
}
