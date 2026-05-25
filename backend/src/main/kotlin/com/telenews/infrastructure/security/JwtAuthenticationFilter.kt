package com.telenews.infrastructure.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * JWT 인증 필터
 * - Authorization: Bearer {token} 헤더에서 토큰 추출
 * - 유효한 토큰이면 SecurityContext에 인증 정보 설정
 */
@Component
class JwtAuthenticationFilter(
    private val jwtTokenProvider: JwtTokenProvider,
) : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val token = extractToken(request)

        if (token != null && jwtTokenProvider.isValid(token)) {
            val tokenType = jwtTokenProvider.getTokenType(token)

            // Access Token만 인증에 사용
            if (tokenType == "access") {
                val username = jwtTokenProvider.getUsername(token)
                val role = jwtTokenProvider.getRole(token)
                val userId = jwtTokenProvider.getUserId(token)

                if (username != null && role != null) {
                    val principal =
                        UserPrincipal(
                            userId = userId,
                            _username = username,
                            role = role,
                        )
                    val authentication =
                        UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            principal.authorities,
                        )
                    SecurityContextHolder.getContext().authentication = authentication
                    log.debug("JWT 인증 성공: user={}, role={}, userId={}", username, role, userId)
                }
            }
        }

        filterChain.doFilter(request, response)
    }

    /**
     * Authorization 헤더에서 Bearer 토큰 추출
     */
    private fun extractToken(request: HttpServletRequest): String? {
        val header = request.getHeader("Authorization")
        return if (header != null && header.startsWith("Bearer ")) {
            header.substring(7)
        } else {
            null
        }
    }
}
