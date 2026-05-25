package com.telenews.application.user.usecase.decision

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.user.dto.DecisionDto
import com.telenews.application.user.dto.RecordDecisionRequest
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.user.UserDecision
import com.telenews.domain.user.UserDecisionRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class RecordDecisionUseCase(
    private val decisionRepository: UserDecisionRepository,
    private val agentSignalRepository: AgentSignalRepository,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun execute(
        userId: Long,
        request: RecordDecisionRequest,
    ): DecisionDto {
        require(request.stockCode.isNotBlank()) { "종목 코드는 비어있을 수 없습니다." }

        // 시그널 스냅샷 (있으면 JSON 직렬화)
        val snapshot: String? =
            request.signalId?.let { signalId ->
                val signal = agentSignalRepository.findByIdWithFactors(signalId)
                if (signal != null) {
                    runCatching { objectMapper.writeValueAsString(signal) }
                        .onFailure { log.warn("signalSnapshot 직렬화 실패: signalId={}, err={}", signalId, it.message) }
                        .getOrNull()
                } else {
                    log.warn("기록 요청한 signalId={} 가 존재하지 않습니다.", signalId)
                    null
                }
            }

        val decision =
            UserDecision(
                userId = userId,
                stockCode = request.stockCode.uppercase(),
                decisionType = request.parsedDecisionType(),
                quantity = request.quantity,
                price = request.price,
                signalId = request.signalId,
                signalSnapshot = snapshot,
                memo = request.memo,
            )
        return DecisionDto.from(decisionRepository.save(decision))
    }
}
