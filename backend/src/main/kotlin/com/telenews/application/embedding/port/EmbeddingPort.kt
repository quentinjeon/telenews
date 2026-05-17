package com.telenews.application.embedding.port

/**
 * 임베딩 모델 어댑터 포트 (헥사고날)
 * - Ollama bge-m3 (Primary)
 * - Gemini Embedding API (Fallback, Phase 2)
 *
 * 위치 이동: domain/embedding → application/embedding/port (DB_CLEAN_ARCH_AUDIT.md §2.5)
 *  - 외부 시스템(LLM) 호출 추상화는 application 레이어의 outbound port 가 적절.
 *  - 다른 외부 포트들(`scraper/port`, `disclosure/port`, `content/port`, `stock/port`)과 일관성 회복.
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
