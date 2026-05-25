package com.telenews.domain.embedding

import kotlin.math.sqrt

/**
 * 벡터 수학 유틸리티
 * - 코사인 유사도, L2 정규화, 평균 등 클러스터링에 필요한 연산
 */
object VectorMath {
    /**
     * 코사인 유사도 (-1.0 ~ 1.0, 보통 임베딩은 0.0~1.0)
     *
     * cosine(a, b) = (a · b) / (||a|| * ||b||)
     */
    fun cosineSimilarity(
        a: FloatArray,
        b: FloatArray,
    ): Double {
        require(a.size == b.size) { "Vector dimensions mismatch: ${a.size} vs ${b.size}" }
        if (a.isEmpty()) return 0.0

        var dotProduct = 0.0
        var normA = 0.0
        var normB = 0.0

        for (i in a.indices) {
            val ai = a[i].toDouble()
            val bi = b[i].toDouble()
            dotProduct += ai * bi
            normA += ai * ai
            normB += bi * bi
        }

        val denom = sqrt(normA) * sqrt(normB)
        if (denom == 0.0) return 0.0
        return (dotProduct / denom).coerceIn(-1.0, 1.0)
    }

    /**
     * 가장 유사한 벡터 인덱스와 유사도 점수 반환
     * @param query 쿼리 벡터
     * @param candidates 후보 벡터 리스트
     * @return Pair(인덱스, 유사도) or null (candidates가 비어있으면)
     */
    fun findMostSimilar(
        query: FloatArray,
        candidates: List<FloatArray>,
    ): Pair<Int, Double>? {
        if (candidates.isEmpty()) return null
        var bestIdx = 0
        var bestSim = -1.0
        for (i in candidates.indices) {
            val sim = cosineSimilarity(query, candidates[i])
            if (sim > bestSim) {
                bestSim = sim
                bestIdx = i
            }
        }
        return bestIdx to bestSim
    }

    /**
     * L2 정규화 (단위 벡터로 변환)
     */
    fun normalize(v: FloatArray): FloatArray {
        var norm = 0.0
        for (x in v) norm += (x * x).toDouble()
        norm = sqrt(norm)
        if (norm == 0.0) return v.copyOf()
        return FloatArray(v.size) { (v[it] / norm).toFloat() }
    }

    /**
     * 가중 평균 (centroid 갱신용)
     * (oldCentroid * oldCount + newVector) / (oldCount + 1)
     */
    fun updateCentroid(
        oldCentroid: FloatArray,
        oldCount: Int,
        newVector: FloatArray,
    ): FloatArray {
        require(oldCentroid.size == newVector.size) {
            "Vector dimensions mismatch: ${oldCentroid.size} vs ${newVector.size}"
        }
        val total = oldCount + 1
        return FloatArray(oldCentroid.size) { i ->
            (oldCentroid[i] * oldCount + newVector[i]) / total
        }
    }
}
