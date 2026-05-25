package com.telenews.application.user

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.telenews.application.user.dto.RecordDecisionRequest
import com.telenews.application.user.usecase.decision.RecordDecisionUseCase
import com.telenews.domain.agent.AgentSignal
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.agent.AgentType
import com.telenews.domain.user.UserDecision
import com.telenews.domain.user.UserDecisionRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal

class RecordDecisionUseCaseTest :
    DescribeSpec({

        val mapper = ObjectMapper().registerModule(JavaTimeModule())

        describe("RecordDecisionUseCase.execute") {

            it("signalId 가 있으면 signalSnapshot 이 JSON 으로 직렬화돼 저장된다") {
                val decisionRepo = mockk<UserDecisionRepository>()
                val signalRepo = mockk<AgentSignalRepository>()

                val signal =
                    AgentSignal
                        .create(
                            stockCode = "005930",
                            agentType = AgentType.AGGREGATED,
                            score = BigDecimal("75.0"),
                            confidence = BigDecimal("0.85"),
                            rationale = "test",
                        ).copy(id = 999L)

                every { signalRepo.findByIdWithFactors(999L) } returns signal
                every { decisionRepo.save(any()) } answers { firstArg<UserDecision>().copy(id = 7L) }

                val useCase = RecordDecisionUseCase(decisionRepo, signalRepo, mapper)
                val dto =
                    useCase.execute(
                        userId = 1L,
                        request =
                            RecordDecisionRequest(
                                stockCode = "005930",
                                decisionType = "BUY",
                                quantity = 10,
                                price = 70_000L,
                                signalId = 999L,
                            ),
                    )

                dto.id shouldBe 7L
                dto.decisionType shouldBe "BUY"
                dto.signalSnapshot shouldNotBe null
                dto.signalSnapshot!! shouldContain "005930"
                dto.signalSnapshot!! shouldContain "AGGREGATED"
            }

            it("signalId 가 없으면 signalSnapshot 은 null") {
                val decisionRepo = mockk<UserDecisionRepository>()
                val signalRepo = mockk<AgentSignalRepository>()
                every { decisionRepo.save(any()) } answers { firstArg<UserDecision>().copy(id = 8L) }

                val useCase = RecordDecisionUseCase(decisionRepo, signalRepo, mapper)
                val dto =
                    useCase.execute(
                        userId = 1L,
                        request = RecordDecisionRequest(stockCode = "005930", decisionType = "HOLD"),
                    )

                dto.signalSnapshot shouldBe null
                dto.decisionType shouldBe "HOLD"
            }

            it("signalType 이 invalid 한 경우 HOLD 로 fallback") {
                val decisionRepo = mockk<UserDecisionRepository>()
                val signalRepo = mockk<AgentSignalRepository>()
                every { decisionRepo.save(any()) } answers { firstArg<UserDecision>().copy(id = 9L) }

                val useCase = RecordDecisionUseCase(decisionRepo, signalRepo, mapper)
                val dto =
                    useCase.execute(
                        userId = 1L,
                        request = RecordDecisionRequest(stockCode = "005930", decisionType = "BANANA"),
                    )

                dto.decisionType shouldBe "HOLD"
            }
        }
    })
