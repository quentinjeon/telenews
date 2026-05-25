package com.telenews.application.instrument.service

import com.telenews.domain.stock.Market
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import kotlin.math.max

/**
 * Instrument 코드 검증 + 마스터 조회 + auto-create
 * - PRD §7.2 Lane B / §8.2 confidence multiplier
 *
 * 검증 결과별 multiplier:
 *  - 기존 종목 + 이름 유사도 >= 0.9 → 1.0
 *  - 기존 종목 + 이름 유사도 <  0.9 → 0.85 (이름 mismatch)
 *  - auto-created                     → 0.75
 *  - 정규화 실패 / aiName 부재         → Skipped
 */
@Service
class InstrumentValidator(
    private val stockRepository: StockRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun validate(
        rawCode: String,
        aiName: String?,
    ): ValidationResult {
        val normalized =
            normalize(rawCode)
                ?: return ValidationResult.Skipped("invalid code format: '$rawCode'")

        val existing = stockRepository.findByCode(normalized.value)
        if (existing != null) {
            val multiplier = nameMatchMultiplier(existing.name, aiName)
            return ValidationResult.Resolved(
                stock = existing,
                validationMultiplier = multiplier,
                autoCreated = false,
            )
        }

        val name = aiName?.trim().orEmpty()
        if (name.isEmpty()) {
            return ValidationResult.Skipped("name required for auto-create: code='${normalized.value}'")
        }

        val created = autoCreate(normalized, name)
        log.info(
            "auto-created stock [code={}, name={}, market={}]",
            created.code,
            created.name,
            created.market,
        )
        return ValidationResult.Resolved(
            stock = created,
            validationMultiplier = AUTO_CREATED_MULTIPLIER,
            autoCreated = true,
        )
    }

    private fun normalize(raw: String): NormalizedCode? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (KR_CODE_REGEX.matches(trimmed)) {
            return NormalizedCode(trimmed, Market.KOSPI)
        }
        val upper = trimmed.uppercase()
        if (US_SYMBOL_REGEX.matches(upper)) {
            return NormalizedCode(upper, Market.NASDAQ)
        }
        return null
    }

    private fun nameMatchMultiplier(
        masterName: String,
        aiName: String?,
    ): Double {
        if (aiName.isNullOrBlank()) return 1.0
        val sim = levenshteinSimilarity(masterName.trim(), aiName.trim())
        return if (sim >= NAME_MATCH_THRESHOLD) 1.0 else NAME_MISMATCH_MULTIPLIER
    }

    private fun autoCreate(
        code: NormalizedCode,
        name: String,
    ): Stock {
        val candidate =
            Stock.create(
                code = code.value,
                name = name,
                market = code.assumedMarket,
            )
        return stockRepository.save(candidate)
    }

    /**
     * Levenshtein 거리를 0~1 유사도로 변환.
     * sim = 1 - (distance / maxLen). 동일 문자열이면 1.0.
     */
    internal fun levenshteinSimilarity(
        a: String,
        b: String,
    ): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshteinDistance(a, b)
        return 1.0 - dist.toDouble() / maxLen.toDouble()
    }

    private fun levenshteinDistance(
        a: String,
        b: String,
    ): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] =
                    minOf(
                        curr[j - 1] + 1,
                        prev[j] + 1,
                        prev[j - 1] + cost,
                    )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    companion object {
        private val KR_CODE_REGEX = Regex("""\d{6}""")
        private val US_SYMBOL_REGEX = Regex("""[A-Z]{1,5}""")
        private const val NAME_MATCH_THRESHOLD = 0.9
        private const val NAME_MISMATCH_MULTIPLIER = 0.85
        private const val AUTO_CREATED_MULTIPLIER = 0.75
    }
}

sealed class ValidationResult {
    data class Resolved(
        val stock: Stock,
        val validationMultiplier: Double,
        val autoCreated: Boolean,
    ) : ValidationResult()

    data class Skipped(
        val reason: String,
    ) : ValidationResult()
}

internal data class NormalizedCode(
    val value: String,
    val assumedMarket: Market,
)
