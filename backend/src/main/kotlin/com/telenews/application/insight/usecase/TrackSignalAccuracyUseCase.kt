package com.telenews.application.insight.usecase

import com.telenews.domain.agent.AgentSignal
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.agent.CheckType
import com.telenews.domain.agent.OutcomeType
import com.telenews.domain.agent.SignalAccuracyCheck
import com.telenews.domain.agent.SignalAccuracyCheckRepository
import com.telenews.domain.stock.StockPriceRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId

/**
 * 시그널 적중률 자동 추적 UseCase
 *
 * ## 목적 (ADR-030)
 * 발급된 [AgentSignal] 에 대해 1/3/7/30일 후 실제 주가와 비교하여 적중 여부를 자동 기록한다.
 *
 * ## 알고리즘
 * 1. 입력: evaluatedOn (기본값 = 오늘)
 * 2. 각 horizon (D1/D3/D7/D30) 별로 evaluatedOn - N일 시점의 시그널 조회 (중복 평가 제외)
 * 3. 시그널 발급 시점 주가(P0) 와 horizon 일 후 주가(P1) 조회
 * 4. 가격 변동률 계산 후 [OutcomeType] 결정 (HIT/MISS/NEUTRAL/INSUFFICIENT_DATA)
 * 5. [SignalAccuracyCheck] 저장
 * 6. 가장 긴 horizon(D30) 평가 완료 시 [AgentSignal.markAccuracyChecked] 호출
 *
 * ## 호출 컨텍스트
 * - 인프라 스케줄러(매일 1회 권장)에서 [trackForToday] 또는 [trackOn] 호출
 * - 인프라 구현/스케줄러 등록은 DEV-BE-INF 슬롯에서 처리
 */
@Service
@Transactional
class TrackSignalAccuracyUseCase(
    private val agentSignalRepository: AgentSignalRepository,
    private val accuracyCheckRepository: SignalAccuracyCheckRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 오늘 날짜 기준 적중률 추적 실행
     */
    fun trackForToday(): SignalAccuracyTrackingResult = trackOn(LocalDate.now(KOREA_ZONE))

    /**
     * 지정 날짜 기준 적중률 추적 실행 (테스트 / 백필 용도)
     */
    fun trackOn(evaluatedOn: LocalDate): SignalAccuracyTrackingResult {
        log.info("시그널 적중률 추적 시작: evaluatedOn={}", evaluatedOn)

        val perHorizon =
            CheckType.entries.map { horizon ->
                evaluateHorizon(horizon, evaluatedOn)
            }

        val result =
            SignalAccuracyTrackingResult(
                evaluatedOn = evaluatedOn,
                perHorizon = perHorizon,
            )

        log.info(
            "시그널 적중률 추적 종료: evaluatedOn={}, totalSignals={}, hits={}, misses={}, neutrals={}, insufficient={}",
            evaluatedOn,
            result.totalSignals,
            result.totalHits,
            result.totalMisses,
            result.totalNeutrals,
            result.totalInsufficient,
        )
        return result
    }

    /**
     * 단일 horizon 평가 — 도메인 행위로 위임하고 결과만 집계
     */
    private fun evaluateHorizon(
        horizon: CheckType,
        evaluatedOn: LocalDate,
    ): HorizonEvaluationStat {
        val generatedDate = evaluatedOn.minusDays(horizon.days.toLong())
        val candidates = agentSignalRepository.findSignalsForAccuracyCheck(generatedDate, horizon)

        if (candidates.isEmpty()) {
            log.debug("평가 대상 시그널 없음: horizon={}, generatedDate={}", horizon, generatedDate)
            return HorizonEvaluationStat.empty(horizon)
        }

        val targets =
            candidates.filterNot { signal ->
                signal.id?.let { accuracyCheckRepository.existsBySignalIdAndHorizon(it, horizon) } ?: true
            }

        val stat = HorizonEvaluationStat.empty(horizon).toMutable()
        targets.forEach { signal ->
            val check = evaluateSignal(signal, horizon, generatedDate, evaluatedOn)
            accuracyCheckRepository.save(check)
            stat.record(check.outcome ?: OutcomeType.INSUFFICIENT_DATA)
            maybeMarkSignalChecked(signal, horizon, check.outcome)
        }

        log.info(
            "horizon 평가 완료: horizon={}, evaluated={}, hits={}, misses={}, neutrals={}, insufficient={}",
            horizon,
            stat.evaluated,
            stat.hits,
            stat.misses,
            stat.neutrals,
            stat.insufficient,
        )
        return stat.toImmutable()
    }

    /**
     * 시그널 한 건 평가 — 주가 조회 → 도메인 팩토리 호출
     */
    private fun evaluateSignal(
        signal: AgentSignal,
        horizon: CheckType,
        generatedDate: LocalDate,
        evaluatedOn: LocalDate,
    ): SignalAccuracyCheck {
        val signalId =
            signal.id
                ?: error("AgentSignal.id 가 null 인 시그널은 적중률 평가 대상이 될 수 없습니다")
        val p0 = stockPriceRepository.findByCodeAndDate(signal.stockCode, generatedDate)
        val p1 = stockPriceRepository.findByCodeAndDate(signal.stockCode, evaluatedOn)

        if (p0 == null || p1 == null) {
            log.debug(
                "주가 데이터 누락 — INSUFFICIENT_DATA 기록: signalId={}, code={}, P0={}, P1={}",
                signalId,
                signal.stockCode,
                p0?.closePrice,
                p1?.closePrice,
            )
            return SignalAccuracyCheck.insufficientData(
                signalId = signalId,
                horizon = horizon,
                signalPrice = p0?.closePrice ?: 0L,
                evaluatedOn = evaluatedOn,
            )
        }

        return SignalAccuracyCheck.evaluate(
            signalId = signalId,
            horizon = horizon,
            signalType = signal.signalType,
            signalPrice = p0.closePrice,
            currentPrice = p1.closePrice,
            evaluatedOn = evaluatedOn,
        )
    }

    /**
     * 가장 긴 horizon (D30) 평가가 정상 완료되면 시그널을 적중률 검증 완료로 마킹
     */
    private fun maybeMarkSignalChecked(
        signal: AgentSignal,
        horizon: CheckType,
        outcome: OutcomeType?,
    ) {
        if (horizon != CheckType.DAY_30 || outcome == null || outcome == OutcomeType.INSUFFICIENT_DATA) return
        if (signal.isAccuracyChecked) return
        agentSignalRepository.save(signal.markAccuracyChecked())
    }

    companion object {
        private val KOREA_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}

// === 결과 DTO ===

data class SignalAccuracyTrackingResult(
    val evaluatedOn: LocalDate,
    val perHorizon: List<HorizonEvaluationStat>,
) {
    val totalSignals: Int get() = perHorizon.sumOf { it.evaluated }
    val totalHits: Int get() = perHorizon.sumOf { it.hits }
    val totalMisses: Int get() = perHorizon.sumOf { it.misses }
    val totalNeutrals: Int get() = perHorizon.sumOf { it.neutrals }
    val totalInsufficient: Int get() = perHorizon.sumOf { it.insufficient }
}

data class HorizonEvaluationStat(
    val horizon: CheckType,
    val evaluated: Int,
    val hits: Int,
    val misses: Int,
    val neutrals: Int,
    val insufficient: Int,
) {
    fun toMutable(): MutableHorizonStat = MutableHorizonStat(horizon)

    companion object {
        fun empty(horizon: CheckType): HorizonEvaluationStat = HorizonEvaluationStat(horizon, 0, 0, 0, 0, 0)
    }
}

/**
 * 누적 카운터 — 호출부에서 임시로 사용하는 가변 상태 컨테이너
 */
class MutableHorizonStat(
    private val horizon: CheckType,
) {
    var evaluated: Int = 0
        private set
    var hits: Int = 0
        private set
    var misses: Int = 0
        private set
    var neutrals: Int = 0
        private set
    var insufficient: Int = 0
        private set

    fun record(outcome: OutcomeType) {
        evaluated++
        when (outcome) {
            OutcomeType.HIT -> hits++
            OutcomeType.MISS -> misses++
            OutcomeType.NEUTRAL -> neutrals++
            OutcomeType.INSUFFICIENT_DATA -> insufficient++
        }
    }

    fun toImmutable(): HorizonEvaluationStat =
        HorizonEvaluationStat(
            horizon = horizon,
            evaluated = evaluated,
            hits = hits,
            misses = misses,
            neutrals = neutrals,
            insufficient = insufficient,
        )
}
