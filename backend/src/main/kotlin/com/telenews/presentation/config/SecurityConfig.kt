package com.telenews.presentation.config

import com.telenews.infrastructure.security.JwtAuthenticationFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

/**
 * Spring Security 설정
 * - JWT 기반 Stateless 인증
 * - 공개 API / 관리자 API 분리
 */
@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
) {

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // Swagger/OpenAPI 허용
                    .requestMatchers(
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**",
                        "/actuator/**",
                    ).permitAll()
                    // 인증 API — 공개
                    .requestMatchers("/api/v1/auth/**").permitAll()
                    // 공개 API — 뉴스 조회
                    .requestMatchers("/api/v1/articles/**").permitAll()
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
                    .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                    .anyRequest().authenticated()
            }
            .cors {}
            // JWT 필터 추가
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }
}
