package com.telenews.application.cluster.service

import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.embedding.VectorMath
import org.springframework.stereotype.Service

/**
 * Maximal Marginal Relevance (MMR) 재정렬
 *
 * 각 단계에서 다음 후보 c 를 선택:
 *   score(c) = λ × normalizedScore(c) - (1-λ) × max_sim(c, selected)
 *
 * - λ=1.0: 점수만(다양성 없음, 정렬 동일)
 * - λ=0.0: 다양성만
 *
 * normalizedScore: candidates의 advancedScore를 max로 나눠 [0, 1] 정규화
 */
@Service
class MmrReranker {
    fun rerank(
        candidates: List<ArticleCluster>,
        lambda: Double,
        k: Int,
    ): List<ArticleCluster> {
        if (candidates.isEmpty() || k <= 0) return emptyList()
        if (lambda >= 1.0 || candidates.size <= 1) return candidates.take(k)

        val lam = lambda.coerceIn(0.0, 1.0)
        val maxScore = candidates.maxOf { it.advancedScore }.coerceAtLeast(1e-9)
        val normalized = candidates.associateWith { it.advancedScore / maxScore }

        val selected = ArrayList<ArticleCluster>(k)
        val remaining = candidates.toMutableList()

        // 첫 번째는 가장 높은 점수
        val first = remaining.maxByOrNull { it.advancedScore } ?: return emptyList()
        selected.add(first)
        remaining.remove(first)

        while (selected.size < k && remaining.isNotEmpty()) {
            var bestCand: ArticleCluster? = null
            var bestMmr = Double.NEGATIVE_INFINITY
            for (c in remaining) {
                val rel = normalized[c] ?: 0.0
                val maxSim =
                    selected.maxOf { s ->
                        cosineSafe(c.centroid, s.centroid)
                    }
                val mmr = lam * rel - (1 - lam) * maxSim
                if (mmr > bestMmr) {
                    bestMmr = mmr
                    bestCand = c
                }
            }
            if (bestCand == null) break
            selected.add(bestCand)
            remaining.remove(bestCand)
        }
        return selected
    }

    private fun cosineSafe(
        a: FloatArray,
        b: FloatArray,
    ): Double {
        if (a.isEmpty() || b.isEmpty() || a.size != b.size) return 0.0
        return VectorMath.cosineSimilarity(a, b)
    }
}
