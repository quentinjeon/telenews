package com.telenews.infrastructure.ai.embedding

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.embedding.port.EmbeddingPort
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * Ollama 임베딩 어댑터 — bge-m3 1024차원
 * - POST {baseUrl}/api/embed
 * - 요청: {"model": "bge-m3", "input": "..."}
 * - 응답: {"embeddings": [[0.01, -0.02, ...]]}
 */
@Component
class OllamaEmbeddingAdapter(
    private val properties: OllamaEmbeddingProperties,
    private val restTemplate: RestTemplate,
) : EmbeddingPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val mapper = ObjectMapper()

    override val modelName: String get() = properties.model
    override val dimensions: Int get() = properties.dimensions

    override suspend fun embed(text: String): FloatArray {
        require(text.isNotBlank()) { "Empty text for embedding" }
        return embedInternal(listOf(text)).first()
    }

    override suspend fun embedBatch(texts: List<String>): List<FloatArray> {
        if (texts.isEmpty()) return emptyList()
        // Ollama bge-m3는 단일/배치 모두 input 배열로 받음
        val nonEmpty = texts.map { if (it.isBlank()) "(empty)" else it }
        return embedInternal(nonEmpty)
    }

    override suspend fun isAvailable(): Boolean =
        try {
            val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
            val resp =
                restTemplate.exchange(
                    "${properties.baseUrl}/api/tags",
                    HttpMethod.GET,
                    HttpEntity<Any>(headers),
                    Map::class.java,
                )
            resp.statusCode.is2xxSuccessful
        } catch (e: Exception) {
            log.warn("Ollama 가용성 체크 실패: {}", e.message)
            false
        }

    private fun embedInternal(inputs: List<String>): List<FloatArray> {
        val body =
            mapOf(
                "model" to properties.model,
                "input" to inputs,
            )
        val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
        val url = "${properties.baseUrl}/api/embed"

        var lastError: Exception? = null
        repeat(properties.maxRetries + 1) { attempt ->
            try {
                val resp =
                    restTemplate.exchange(
                        url,
                        HttpMethod.POST,
                        HttpEntity(body, headers),
                        Map::class.java,
                    )
                val responseBody = resp.body ?: error("Empty Ollama response")

                @Suppress("UNCHECKED_CAST")
                val embeddings =
                    responseBody["embeddings"] as? List<List<Number>>
                        ?: error("Missing 'embeddings' in Ollama response: $responseBody")

                return embeddings.map { vec ->
                    FloatArray(vec.size) { i -> vec[i].toFloat() }
                }
            } catch (e: Exception) {
                lastError = e
                log.warn(
                    "Ollama 임베딩 호출 실패 (attempt={}, model={}): {}",
                    attempt + 1,
                    properties.model,
                    e.message,
                )
                if (attempt < properties.maxRetries) Thread.sleep(500L * (attempt + 1))
            }
        }
        throw IllegalStateException("Ollama 임베딩 호출 실패 (재시도 ${properties.maxRetries}회 초과)", lastError)
    }
}
