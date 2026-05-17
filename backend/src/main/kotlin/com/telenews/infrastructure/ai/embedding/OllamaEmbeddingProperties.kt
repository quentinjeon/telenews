package com.telenews.infrastructure.ai.embedding

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Ollama 임베딩 설정 (application.yml의 ollama.embedding 하위)
 */
@ConfigurationProperties(prefix = "ollama.embedding")
data class OllamaEmbeddingProperties(
    val baseUrl: String = "http://localhost:11434",
    val model: String = "bge-m3",
    val dimensions: Int = 1024,
    val timeoutMs: Long = 30_000,
    val maxRetries: Int = 2,
    val batchSize: Int = 10,
)
