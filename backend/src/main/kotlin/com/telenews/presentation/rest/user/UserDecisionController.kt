package com.telenews.presentation.rest.user

import com.telenews.application.user.dto.DecisionDto
import com.telenews.application.user.dto.RecordDecisionRequest
import com.telenews.application.user.usecase.decision.GetUserDecisionsUseCase
import com.telenews.application.user.usecase.decision.RecordDecisionUseCase
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "User Decision", description = "사용자 매매 의사결정 API")
@RestController
@RequestMapping("/api/v1/users/me/decisions")
class UserDecisionController(
    private val getUserDecisionsUseCase: GetUserDecisionsUseCase,
    private val recordDecisionUseCase: RecordDecisionUseCase,
) {

    @Operation(summary = "내 의사결정 이력 조회")
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestParam(defaultValue = "50") limit: Int,
    ): ResponseEntity<ApiResponse<List<DecisionDto>>> =
        ResponseEntity.ok(
            ApiResponse.success(getUserDecisionsUseCase.getByUserId(principal.requireUserId(), limit)),
        )

    @Operation(summary = "종목별 의사결정 이력 조회")
    @GetMapping("/stock/{stockCode}")
    fun listByStock(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable stockCode: String,
    ): ResponseEntity<ApiResponse<List<DecisionDto>>> =
        ResponseEntity.ok(
            ApiResponse.success(getUserDecisionsUseCase.getByUserAndStock(principal.requireUserId(), stockCode)),
        )

    @Operation(summary = "의사결정 기록 (BUY/SELL/HOLD)")
    @PostMapping
    fun record(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestBody request: RecordDecisionRequest,
    ): ResponseEntity<ApiResponse<DecisionDto>> {
        val dto = recordDecisionUseCase.execute(principal.requireUserId(), request)
        return ResponseEntity.ok(ApiResponse.success(dto))
    }
}
