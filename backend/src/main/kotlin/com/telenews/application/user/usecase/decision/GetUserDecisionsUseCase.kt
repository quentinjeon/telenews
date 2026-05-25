package com.telenews.application.user.usecase.decision

import com.telenews.application.user.dto.DecisionDto
import com.telenews.domain.user.UserDecisionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetUserDecisionsUseCase(
    private val decisionRepository: UserDecisionRepository,
) {
    fun getByUserId(
        userId: Long,
        limit: Int = 50,
    ): List<DecisionDto> = decisionRepository.findByUserId(userId, limit).map { DecisionDto.from(it) }

    fun getByUserAndStock(
        userId: Long,
        stockCode: String,
    ): List<DecisionDto> = decisionRepository.findByUserIdAndStockCode(userId, stockCode.uppercase()).map { DecisionDto.from(it) }
}
