package com.telenews.presentation.rest.auth

import com.telenews.infrastructure.security.AdminProperties
import com.telenews.infrastructure.security.JwtTokenProvider
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 인증 REST API
 * - MVP 단계: 환경변수 기반 관리자 로그인
 * - Phase 2: DB User 엔티티 연동
 */
@Tag(name = "Auth", description = "인증 API")
@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val jwtTokenProvider: JwtTokenProvider,
    private val adminProperties: AdminProperties,
) {

    @Operation(summary = "관리자 로그인")
    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<ApiResponse<LoginResponse>> {
        // 관리자 인증
        if (request.username != adminProperties.username ||
            request.password != adminProperties.password
        ) {
            return ResponseEntity.status(401).body(
                ApiResponse.error("UNAUTHORIZED", "아이디 또는 비밀번호가 일치하지 않습니다.")
            )
        }

        val accessToken = jwtTokenProvider.generateAccessToken(request.username, "ADMIN")
        val refreshToken = jwtTokenProvider.generateRefreshToken(request.username)

        return ResponseEntity.ok(
            ApiResponse.success(
                LoginResponse(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    expiresIn = 900, // 15분 (초 단위)
                    username = request.username,
                    role = "ADMIN",
                ),
            ),
        )
    }

    @Operation(summary = "토큰 갱신")
    @PostMapping("/refresh")
    fun refresh(@RequestBody request: RefreshRequest): ResponseEntity<ApiResponse<LoginResponse>> {
        // Refresh Token 검증
        if (!jwtTokenProvider.isValid(request.refreshToken)) {
            return ResponseEntity.status(401).body(
                ApiResponse.error("INVALID_TOKEN", "유효하지 않은 리프레시 토큰입니다.")
            )
        }

        val tokenType = jwtTokenProvider.getTokenType(request.refreshToken)
        if (tokenType != "refresh") {
            return ResponseEntity.status(401).body(
                ApiResponse.error("INVALID_TOKEN_TYPE", "리프레시 토큰이 아닙니다.")
            )
        }

        val username = jwtTokenProvider.getUsername(request.refreshToken) ?: return ResponseEntity
            .status(401)
            .body(ApiResponse.error("INVALID_TOKEN", "토큰에서 사용자 정보를 추출할 수 없습니다."))

        val newAccessToken = jwtTokenProvider.generateAccessToken(username, "ADMIN")
        val newRefreshToken = jwtTokenProvider.generateRefreshToken(username)

        return ResponseEntity.ok(
            ApiResponse.success(
                LoginResponse(
                    accessToken = newAccessToken,
                    refreshToken = newRefreshToken,
                    expiresIn = 900,
                    username = username,
                    role = "ADMIN",
                ),
            ),
        )
    }
}

data class LoginRequest(
    val username: String,
    val password: String,
)

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val username: String,
    val role: String,
)

data class RefreshRequest(
    val refreshToken: String,
)
