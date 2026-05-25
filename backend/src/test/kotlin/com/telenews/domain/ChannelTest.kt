package com.telenews.domain

import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelStatus
import com.telenews.domain.common.DomainException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Instant

/**
 * Channel 도메인 엔티티 단위 테스트
 */
class ChannelTest :
    DescribeSpec({

        describe("Channel") {

            context("createFromUrl 팩토리 메서드") {
                it("유효한 텔레그램 URL로 채널을 생성한다") {
                    val channel = Channel.createFromUrl("https://t.me/test_channel", "테스트 채널")

                    channel.telegramId shouldBe "test_channel"
                    channel.name shouldBe "테스트 채널"
                    channel.username shouldBe "test_channel"
                    channel.status shouldBe ChannelStatus.ACTIVE
                    channel.scrapeIntervalSeconds shouldBe 300
                }

                it("유효하지 않은 URL이면 DomainException을 던진다") {
                    shouldThrow<DomainException.InvalidChannelUrl> {
                        Channel.createFromUrl("https://google.com/not_telegram", "잘못된 채널")
                    }
                }

                it("t.me 형식의 URL을 파싱한다") {
                    val channel = Channel.createFromUrl("https://t.me/crypto_news_kr", "암호화폐 뉴스")
                    channel.telegramId shouldBe "crypto_news_kr"
                }
            }

            context("activate / deactivate") {
                it("비활성 채널을 활성화한다") {
                    val channel =
                        Channel(
                            id = 1,
                            telegramId = "test",
                            name = "테스트",
                            username = "test",
                            description = null,
                            status = ChannelStatus.INACTIVE,
                        )

                    val activated = channel.activate()

                    activated.status shouldBe ChannelStatus.ACTIVE
                    activated.updatedAt shouldNotBe channel.updatedAt
                }

                it("활성 채널을 비활성화한다") {
                    val channel =
                        Channel(
                            id = 1,
                            telegramId = "test",
                            name = "테스트",
                            username = "test",
                            description = null,
                            status = ChannelStatus.ACTIVE,
                        )

                    val deactivated = channel.deactivate()

                    deactivated.status shouldBe ChannelStatus.INACTIVE
                }
            }

            context("needsScraping") {
                it("INACTIVE 채널은 스크래핑이 필요하지 않다") {
                    val channel =
                        Channel(
                            id = 1,
                            telegramId = "test",
                            name = "테스트",
                            username = "test",
                            description = null,
                            status = ChannelStatus.INACTIVE,
                        )

                    channel.needsScraping() shouldBe false
                }

                it("lastScrapedAt이 null이면 스크래핑이 필요하다") {
                    val channel =
                        Channel(
                            id = 1,
                            telegramId = "test",
                            name = "테스트",
                            username = "test",
                            description = null,
                            status = ChannelStatus.ACTIVE,
                            lastScrapedAt = null,
                        )

                    channel.needsScraping() shouldBe true
                }

                it("스크래핑 주기가 지나면 스크래핑이 필요하다") {
                    val channel =
                        Channel(
                            id = 1,
                            telegramId = "test",
                            name = "테스트",
                            username = "test",
                            description = null,
                            status = ChannelStatus.ACTIVE,
                            scrapeIntervalSeconds = 300,
                            lastScrapedAt = Instant.now().minusSeconds(600), // 10분 전
                        )

                    channel.needsScraping() shouldBe true
                }

                it("스크래핑 주기가 지나지 않으면 스크래핑이 필요하지 않다") {
                    val channel =
                        Channel(
                            id = 1,
                            telegramId = "test",
                            name = "테스트",
                            username = "test",
                            description = null,
                            status = ChannelStatus.ACTIVE,
                            scrapeIntervalSeconds = 300,
                            lastScrapedAt = Instant.now().minusSeconds(100), // 100초 전
                        )

                    channel.needsScraping() shouldBe false
                }
            }
        }
    })
