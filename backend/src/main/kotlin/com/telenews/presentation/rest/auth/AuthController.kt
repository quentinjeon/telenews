package com.telenews.presentation.rest.auth

import com.telenews.application.user.usecase.RegisterUserUseCase
import com.telenews.domain.user.UserRepository
import com.telenews.infrastructure.security.AdminProperties
import com.telenews.infrastructure.security.JwtTokenProvider
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 인증 REST API
 * - 일반 사용자: DB users 테이블 + BCrypt 검증
 * - 관리자 (하위호환): 환경변수 ADMIN_USERNAME/PASSWORD 비교
 */
@Tag(name = "Auth", description = "인증 API")
@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val jwtTokenProvider: JwtTokenProvider,
    private val adminProperties: AdminProperties,
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val registerUserUseCase: RegisterUserUseCase,
) {
    @Operation(summary = "로그인 (사용자 + 관리자 통합)")
    @PostMapping("/login")
    fun login(
        @RequestBody request: LoginRequest,
    ): ResponseEntity<ApiResponse<LoginResponse>> {
        // 1) DB 사용자 우선
        val dbUser = userRepository.findByUsername(request.username)
        if (dbUser != null && dbUser.isActive && passwordEncoder.matches(request.password, dbUser.passwordHash)) {
            userRepository.save(dbUser.updateLastLogin())
            val accessToken =
                jwtTokenProvider.generateAccessToken(
                    username = dbUser.username,
                    role = dbUser.role.name,
                    userId = dbUser.id,
                )
            val refreshToken = jwtTokenProvider.generateRefreshToken(dbUser.username)
            return ResponseEntity.ok(
                ApiResponse.success(
                    LoginResponse(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        expiresIn = 900,
                        username = dbUser.username,
                        role = dbUser.role.name,
                        userId = dbUser.id,
                    ),
                ),
            )
        }

        // 2) env 기반 관리자 (하위호환)
        if (request.username == adminProperties.username &&
            request.password == adminProperties.password
        ) {
            val accessToken = jwtTokenProvider.generateAccessToken(request.username, "ADMIN")
            val refreshToken = jwtTokenProvider.generateRefreshToken(request.username)
            return ResponseEntity.ok(
                ApiResponse.success(
                    LoginResponse(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        expiresIn = 900,
                        username = request.username,
                        role = "ADMIN",
                        userId = null,
                    ),
                ),
            )
        }

        return ResponseEntity.status(401).body(
            ApiResponse.error("UNAUTHORIZED", "아이디 또는 비밀번호가 일치하지 않습니다."),
        )
    }

    @Operation(summary = "회원가입 (일반 사용자)")
    @PostMapping("/register")
    fun register(
        @RequestBody request: RegisterRequest,
    ): ResponseEntity<ApiResponse<LoginResponse>> {
        try {
            val user =
                registerUserUseCase.register(
                    username = request.username,
                    password = request.password,
                    email = request.email,
                    displayName = request.displayName,
                )
            val accessToken =
                jwtTokenProvider.generateAccessToken(
                    username = user.username,
                    role = user.role.name,
                    userId = user.id,
                )
            val refreshToken = jwtTokenProvider.generateRefreshToken(user.username)
            return ResponseEntity.ok(
                ApiResponse.success(
                    LoginResponse(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        expiresIn = 900,
                        username = user.username,
                        role = user.role.name,
                        userId = user.id,
                    ),
                ),
            )
        } catch (e: IllegalArgumentException) {
            return ResponseEntity.status(400).body(
                ApiResponse.error("REGISTER_FAILED", e.message ?: "회원가입에 실패했습니다."),
            )
        }
    }

    @Operation(summary = "현재 로그인 사용자 정보")
    @GetMapping("/me")
    fun me(
        @AuthenticationPrincipal principal: UserPrincipal?,
    ): ResponseEntity<ApiResponse<MeResponse>> {
        if (principal == null) {
            return ResponseEntity.status(401).body(
                ApiResponse.error("UNAUTHORIZED", "인증이 필요합니다."),
            )
        }
        return ResponseEntity.ok(
            ApiResponse.success(
                MeResponse(
                    userId = principal.userId,
                    username = principal.username,
                    role = principal.role,
                ),
            ),
        )
    }

    @Operation(summary = "토큰 갱신")
    @PostMapping("/refresh")
    fun refresh(
        @RequestBody request: RefreshRequest,
    ): ResponseEntity<ApiResponse<LoginResponse>> {
        if (!jwtTokenProvider.isValid(request.refreshToken)) {
            return ResponseEntity.status(401).body(
                ApiResponse.error("INVALID_TOKEN", "유효하지 않은 리프레시 토큰입니다."),
            )
        }

        val tokenType = jwtTokenProvider.getTokenType(request.refreshToken)
        if (tokenType != "refresh") {
            return ResponseEntity.status(401).body(
                ApiResponse.error("INVALID_TOKEN_TYPE", "리프레시 토큰이 아닙니다."),
            )
        }

        val username =
            jwtTokenProvider.getUsername(request.refreshToken) ?: return ResponseEntity
                .status(401)
                .body(ApiResponse.error("INVALID_TOKEN", "토큰에서 사용자 정보를 추출할 수 없습니다."))

        // DB 사용자가 있으면 정확한 role + userId 로 재발급
        val dbUser = userRepository.findByUsername(username)
        val role = dbUser?.role?.name ?: "ADMIN"
        val userId = dbUser?.id

        val newAccessToken = jwtTokenProvider.generateAccessToken(username, role, userId)
        val newRefreshToken = jwtTokenProvider.generateRefreshToken(username)

        return ResponseEntity.ok(
            ApiResponse.success(
                LoginResponse(
                    accessToken = newAccessToken,
                    refreshToken = newRefreshToken,
                    expiresIn = 900,
                    username = username,
                    role = role,
                    userId = userId,
                ),
            ),
        )
    }
}

data class LoginRequest(
    val username: String,
    val password: String,
)

data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String? = null,
    val displayName: String? = null,
)

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val username: String,
    val role: String,
    val userId: Long? = null,
)

data class RefreshRequest(
    val refreshToken: String,
)

data class MeResponse(
    val userId: Long?,
    val username: String,
    val role: String,
)
