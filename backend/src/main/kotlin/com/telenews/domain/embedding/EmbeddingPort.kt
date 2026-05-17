package com.telenews.domain.embedding

/**
 * 임베딩 모델 어댑터 포트 (헥사고날)
 * - Ollama bge-m3 (Primary)
 * - Gemini Embedding API (Fallback, Phase 2)
 */
interface EmbeddingPort {
    /**
     * 단일 텍스트 임베딩
     */
    suspend fun embed(text: String): FloatArray

    /**
     * 배치 임베딩 (성능 최적화)
     */
    suspend fun embedBatch(texts: List<String>): List<FloatArray>

    /**
     * 모델명 (article_embeddings.model 컬럼에 저장)
     */
    val modelName: String

    /**
     * 임베딩 차원 수
     */
    val dimensions: Int

    /**
     * 모델 가용성 확인 (헬스체크)
     */
    suspend fun isAvailable(): Boolean
}
