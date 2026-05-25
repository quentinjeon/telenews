package com.telenews.infrastructure

import com.telenews.infrastructure.security.JwtProperties
import com.telenews.infrastructure.security.JwtTokenProvider
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty

/**
 * JwtTokenProvider 단위 테스트
 */
class JwtTokenProviderTest :
    DescribeSpec({

        val properties =
            JwtProperties(
                secret = "test-secret-key-for-unit-testing-purposes-only",
                accessTokenExpiryMs = 900_000,
                refreshTokenExpiryMs = 604_800_000,
            )
        val jwtTokenProvider = JwtTokenProvider(properties)

        describe("Access Token") {
            it("토큰을 생성하고 검증한다") {
                val token = jwtTokenProvider.generateAccessToken("admin", "ADMIN")

                token.shouldNotBeEmpty()
                jwtTokenProvider.isValid(token) shouldBe true
            }

            it("토큰에서 사용자명을 추출한다") {
                val token = jwtTokenProvider.generateAccessToken("admin", "ADMIN")

                jwtTokenProvider.getUsername(token) shouldBe "admin"
            }

            it("토큰에서 역할을 추출한다") {
                val token = jwtTokenProvider.generateAccessToken("admin", "ADMIN")

                jwtTokenProvider.getRole(token) shouldBe "ADMIN"
            }

            it("토큰 타입이 access이다") {
                val token = jwtTokenProvider.generateAccessToken("admin", "ADMIN")

                jwtTokenProvider.getTokenType(token) shouldBe "access"
            }
        }

        describe("Refresh Token") {
            it("리프레시 토큰을 생성한다") {
                val token = jwtTokenProvider.generateRefreshToken("admin")

                token.shouldNotBeEmpty()
                jwtTokenProvider.isValid(token) shouldBe true
            }

            it("토큰 타입이 refresh이다") {
                val token = jwtTokenProvider.generateRefreshToken("admin")

                jwtTokenProvider.getTokenType(token) shouldBe "refresh"
            }

            it("리프레시 토큰에서 사용자명을 추출한다") {
                val token = jwtTokenProvider.generateRefreshToken("admin")

                jwtTokenProvider.getUsername(token) shouldBe "admin"
            }
        }

        describe("토큰 검증 실패") {
            it("잘못된 토큰은 유효하지 않다") {
                jwtTokenProvider.isValid("invalid.token.here") shouldBe false
            }

            it("빈 문자열은 유효하지 않다") {
                // JJWT는 빈 문자열에 IllegalArgumentException을 던짐
                val result =
                    try {
                        jwtTokenProvider.isValid("")
                    } catch (e: IllegalArgumentException) {
                        false
                    }
                result shouldBe false
            }

            it("만료된 토큰은 유효하지 않다") {
                val expiredProperties =
                    JwtProperties(
                        secret = "test-secret-key-for-unit-testing-purposes-only",
                        accessTokenExpiryMs = 0, // 즉시 만료
                        refreshTokenExpiryMs = 0,
                    )
                val expiredProvider = JwtTokenProvider(expiredProperties)
                val token = expiredProvider.generateAccessToken("admin", "ADMIN")

                // 즉시 만료이므로 생성 직후에도 무효
                Thread.sleep(10)
                expiredProvider.isValid(token) shouldBe false
            }
        }

        describe("Claims 추출") {
            it("유효한 토큰에서 Claims을 추출한다") {
                val token = jwtTokenProvider.generateAccessToken("testuser", "USER")

                val claims = jwtTokenProvider.getClaims(token)

                claims.shouldNotBeNull()
                claims.subject shouldBe "testuser"
                claims["role"] shouldBe "USER"
                claims["type"] shouldBe "access"
            }

            it("잘못된 토큰에서 Claims은 null이다") {
                jwtTokenProvider.getClaims("bad.token") shouldBe null
            }
        }
    })
