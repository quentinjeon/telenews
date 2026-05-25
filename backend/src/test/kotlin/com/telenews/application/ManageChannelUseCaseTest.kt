package com.telenews.application

import com.telenews.application.channel.dto.CreateChannelCommand
import com.telenews.application.channel.dto.UpdateChannelCommand
import com.telenews.application.channel.usecase.ManageChannelUseCase
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.ChannelStatus
import com.telenews.domain.common.DomainException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

/**
 * ManageChannelUseCase 단위 테스트 (MockK)
 */
class ManageChannelUseCaseTest :
    DescribeSpec({

        val channelRepository = mockk<ChannelRepository>(relaxed = true)
        val useCase = ManageChannelUseCase(channelRepository)

        describe("getAllChannels") {
            it("전체 채널 목록을 반환한다") {
                val channels =
                    listOf(
                        testChannel(id = 1, name = "채널1"),
                        testChannel(id = 2, name = "채널2"),
                    )
                every { channelRepository.findAll() } returns channels

                val result = useCase.getAllChannels()

                result.size shouldBe 2
                result[0].name shouldBe "채널1"
                result[1].name shouldBe "채널2"
            }
        }

        describe("getChannelById") {
            it("존재하는 채널을 반환한다") {
                val channel = testChannel(id = 1, name = "테스트 채널")
                every { channelRepository.findById(1) } returns channel

                val result = useCase.getChannelById(1)

                result.name shouldBe "테스트 채널"
                result.id shouldBe 1
            }

            it("존재하지 않으면 ChannelNotFound 예외를 던진다") {
                every { channelRepository.findById(999) } returns null

                shouldThrow<DomainException.ChannelNotFound> {
                    useCase.getChannelById(999)
                }
            }
        }

        describe("createChannel") {
            it("새 채널을 등록한다") {
                val command =
                    CreateChannelCommand(
                        name = "새 채널",
                        telegramUrl = "https://t.me/new_channel",
                    )
                every { channelRepository.existsByTelegramId("new_channel") } returns false
                every { channelRepository.save(any()) } answers {
                    firstArg<Channel>().copy(id = 10)
                }

                val result = useCase.createChannel(command)

                result.name shouldBe "새 채널"
                result.telegramId shouldBe "new_channel"
                verify { channelRepository.save(any()) }
            }

            it("이미 존재하는 채널이면 예외를 던진다") {
                val command =
                    CreateChannelCommand(
                        name = "중복 채널",
                        telegramUrl = "https://t.me/duplicate",
                    )
                every { channelRepository.existsByTelegramId("duplicate") } returns true

                shouldThrow<DomainException.ChannelAlreadyExists> {
                    useCase.createChannel(command)
                }
            }
        }

        describe("updateChannel") {
            it("채널 이름을 수정한다") {
                val existing = testChannel(id = 1, name = "원래 이름")
                every { channelRepository.findById(1) } returns existing
                every { channelRepository.save(any()) } answers { firstArg() }

                val result = useCase.updateChannel(1, UpdateChannelCommand(name = "새 이름"))

                result.name shouldBe "새 이름"
            }

            it("존재하지 않는 채널이면 예외를 던진다") {
                every { channelRepository.findById(999) } returns null

                shouldThrow<DomainException.ChannelNotFound> {
                    useCase.updateChannel(999, UpdateChannelCommand(name = "아무거나"))
                }
            }
        }

        describe("activateChannel") {
            it("비활성 채널을 활성화한다") {
                val inactive = testChannel(id = 1, status = ChannelStatus.INACTIVE)
                every { channelRepository.findById(1) } returns inactive
                every { channelRepository.save(any()) } answers { firstArg() }

                val result = useCase.activateChannel(1)

                result.status shouldBe "ACTIVE"
            }
        }

        describe("deactivateChannel") {
            it("활성 채널을 비활성화한다") {
                val active = testChannel(id = 1, status = ChannelStatus.ACTIVE)
                every { channelRepository.findById(1) } returns active
                every { channelRepository.save(any()) } answers { firstArg() }

                val result = useCase.deactivateChannel(1)

                result.status shouldBe "INACTIVE"
            }
        }

        describe("deleteChannel") {
            it("존재하는 채널을 삭제한다") {
                val channel = testChannel(id = 1)
                every { channelRepository.findById(1) } returns channel

                useCase.deleteChannel(1)

                verify { channelRepository.deleteById(1) }
            }

            it("존재하지 않는 채널이면 예외를 던진다") {
                every { channelRepository.findById(999) } returns null

                shouldThrow<DomainException.ChannelNotFound> {
                    useCase.deleteChannel(999)
                }
            }
        }
    })

/** 테스트용 Channel 생성 헬퍼 */
private fun testChannel(
    id: Long = 1,
    name: String = "테스트 채널",
    telegramId: String = "test_channel",
    status: ChannelStatus = ChannelStatus.ACTIVE,
) = Channel(
    id = id,
    telegramId = telegramId,
    name = name,
    username = telegramId,
    description = null,
    status = status,
)
