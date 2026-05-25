package com.telenews.presentation.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.infrastructure.security.JwtAuthenticationFilter
import com.telenews.presentation.common.ApiResponse
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.AuthenticationException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.stereotype.Component

/**
 * Spring Security 설정
 * - JWT 기반 Stateless 인증
 * - 공개 API / 관리자 API 분리
 */
@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
    private val jwtAuthenticationEntryPoint: JwtAuthenticationEntryPoint,
    private val jwtAccessDeniedHandler: JwtAccessDeniedHandler,
) {
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .exceptionHandling { exceptions ->
                // 인증되지 않은 요청 → 401 Unauthorized
                exceptions.authenticationEntryPoint(jwtAuthenticationEntryPoint)
                // 인증은 되었지만 권한 부족 → 403 Forbidden
                exceptions.accessDeniedHandler(jwtAccessDeniedHandler)
            }.authorizeHttpRequests { auth ->
                auth
                    // CORS preflight — 모든 OPTIONS 요청 허용 (브라우저 preflight)
                    .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**")
                    .permitAll()
                    // Swagger/OpenAPI 허용
                    .requestMatchers(
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**",
                        "/actuator/**",
                    ).permitAll()
                    // 인증 API — 공개
                    .requestMatchers("/api/v1/auth/**")
                    .permitAll()
                    // 공개 API — 뉴스 조회
                    .requestMatchers("/api/v1/articles/**")
                    .permitAll()
                    // 공개 API — 트렌딩 클러스터 조회
                    .requestMatchers(
                        org.springframework.http.HttpMethod.GET,
                        "/api/v1/clusters/**",
                    ).permitAll()
                    // 공개 API — 종목 조회 (GET만 공개)
                    .requestMatchers(
                        org.springframework.http.HttpMethod.GET,
                        "/api/v1/stocks/**",
                    ).permitAll()
                    // 종목 시그널 생성 — 인증 필요
                    .requestMatchers(
                        org.springframework.http.HttpMethod.POST,
                        "/api/v1/stocks/*/signals/**",
                    ).authenticated()
                    // 채널 조회 — 공개 (GET만)
                    .requestMatchers(
                        org.springframework.http.HttpMethod.GET,
                        "/api/v1/channels/**",
                    ).permitAll()
                    // 채널 변경 — 관리자 인증 필요
                    .requestMatchers(
                        org.springframework.http.HttpMethod.POST,
                        "/api/v1/channels/**",
                    ).hasRole("ADMIN")
                    .requestMatchers(
                        org.springframework.http.HttpMethod.PUT,
                        "/api/v1/channels/**",
                    ).hasRole("ADMIN")
                    .requestMatchers(
                        org.springframework.http.HttpMethod.PATCH,
                        "/api/v1/channels/**",
                    ).hasRole("ADMIN")
                    .requestMatchers(
                        org.springframework.http.HttpMethod.DELETE,
                        "/api/v1/channels/**",
                    ).hasRole("ADMIN")
                    // 관리자 API — 인증 필요
                    .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMIN")
                    // 사용자 개인화 API — 인증된 사용자 (USER 이상)
                    .requestMatchers("/api/v1/users/me/**")
                    .authenticated()
                    .anyRequest()
                    .authenticated()
            }.cors {}
            // JWT 필터 추가
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }
}

/**
 * 인증되지 않은 요청에 대해 401 Unauthorized를 반환
 * - 기본 Spring Security는 403을 반환하여 프론트엔드 토큰 갱신이 작동하지 않음
 * - 401을 반환하면 프론트엔드 인터셉터가 토큰 갱신 또는 /login 리다이렉트 수행
 */
@Component
class JwtAuthenticationEntryPoint(
    private val objectMapper: ObjectMapper,
) : AuthenticationEntryPoint {
    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException,
    ) {
        response.status = HttpServletResponse.SC_UNAUTHORIZED
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = "UTF-8"
        val body = ApiResponse.error<Unit>("UNAUTHORIZED", "인증이 필요합니다. 로그인해주세요.")
        response.writer.write(objectMapper.writeValueAsString(body))
    }
}

/**
 * 인증은 되었지만 권한이 부족한 경우 403 Forbidden 반환
 */
@Component
class JwtAccessDeniedHandler(
    private val objectMapper: ObjectMapper,
) : AccessDeniedHandler {
    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: org.springframework.security.access.AccessDeniedException,
    ) {
        response.status = HttpServletResponse.SC_FORBIDDEN
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = "UTF-8"
        val body = ApiResponse.error<Unit>("ACCESS_DENIED", "접근 권한이 없습니다.")
        response.writer.write(objectMapper.writeValueAsString(body))
    }
}
