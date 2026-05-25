package com.telenews.infrastructure.security

import io.jsonwebtoken.Claims
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets
import java.util.Date
import javax.crypto.SecretKey

/**
 * JWT 토큰 생성 및 검증
 */
@Component
class JwtTokenProvider(
    private val jwtProperties: JwtProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val signingKey: SecretKey by lazy {
        val keyBytes = jwtProperties.secret.toByteArray(StandardCharsets.UTF_8)
        // HMAC-SHA256 최소 32바이트 필요 → 부족하면 패딩
        val paddedBytes =
            if (keyBytes.size < 32) {
                keyBytes.copyOf(32)
            } else {
                keyBytes
            }
        Keys.hmacShaKeyFor(paddedBytes)
    }

    /**
     * Access Token 생성
     *
     * @param userId DB user.id (env-admin 하위호환을 위해 null 허용)
     */
    fun generateAccessToken(
        username: String,
        role: String,
        userId: Long? = null,
    ): String {
        val now = Date()
        val expiry = Date(now.time + jwtProperties.accessTokenExpiryMs)

        val builder =
            Jwts
                .builder()
                .subject(username)
                .claim("role", role)
                .claim("type", "access")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)

        if (userId != null) {
            builder.claim("userId", userId)
        }

        return builder.compact()
    }

    /**
     * Refresh Token 생성
     */
    fun generateRefreshToken(username: String): String {
        val now = Date()
        val expiry = Date(now.time + jwtProperties.refreshTokenExpiryMs)

        return Jwts
            .builder()
            .subject(username)
            .claim("type", "refresh")
            .issuedAt(now)
            .expiration(expiry)
            .signWith(signingKey)
            .compact()
    }

    /**
     * 토큰에서 Claims 추출
     */
    fun getClaims(token: String): Claims? =
        try {
            Jwts
                .parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .payload
        } catch (e: ExpiredJwtException) {
            log.debug("JWT 토큰 만료: ${e.message}")
            null
        } catch (e: JwtException) {
            log.warn("JWT 토큰 검증 실패: ${e.message}")
            null
        }

    /**
     * 토큰에서 사용자명 추출
     */
    fun getUsername(token: String): String? = getClaims(token)?.subject

    /**
     * 토큰에서 역할 추출
     */
    fun getRole(token: String): String? = getClaims(token)?.get("role", String::class.java)

    /**
     * 토큰에서 userId 추출 (env-admin 하위호환 시 null)
     */
    fun getUserId(token: String): Long? {
        val raw = getClaims(token)?.get("userId") ?: return null
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.toLongOrNull()
            else -> null
        }
    }

    /**
     * 토큰 유효성 검증
     */
    fun isValid(token: String): Boolean = getClaims(token) != null

    /**
     * 토큰 타입 확인 (access / refresh)
     */
    fun getTokenType(token: String): String? = getClaims(token)?.get("type", String::class.java)
}
