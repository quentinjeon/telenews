package com.telenews.infrastructure.security

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * JWT 설정 프로퍼티
 */
@ConfigurationProperties(prefix = "telenews.jwt")
data class JwtProperties(
    val secret: String = "telenews-default-secret-key-for-development-only-change-in-production",
    val accessTokenExpiryMs: Long = 900_000,      // 15분
    val refreshTokenExpiryMs: Long = 604_800_000,  // 7일
)
