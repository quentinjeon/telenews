package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * 부팅 직후 Ollama chat 모델을 메모리에 미리 로드(워밍업)하여
 * 첫 실 호출(요약/콘텐츠 생성)이 5분씩 걸리는 cold-start 문제를 회피한다.
 *
 * - keep_alive: 30m 지정으로 30분 동안 메모리 유지
 * - prompt: 가장 짧은 토큰만 생성하여 적재 비용 최소화
 */
@Component
class OllamaWarmupRunner(
    @Value("\${ollama.chat.enabled:true}") private val enabled: Boolean,
    @Value("\${ollama.chat.base-url:http://localhost:11434}") private val baseUrl: String,
    @Value("\${ollama.chat.model:qwen2.5:3b}") private val model: String,
    @Value("\${ollama.chat.warmup-enabled:true}") private val warmupEnabled: Boolean,
    private val restTemplate: RestTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    @EventListener(ApplicationReadyEvent::class)
    @Async
    fun warmup() {
        if (!enabled || !warmupEnabled) {
            log.info("Ollama warmup skipped (enabled={}, warmupEnabled={})", enabled, warmupEnabled)
            return
        }
        try {
            log.info("Ollama chat 모델 워밍업 시작 model={}", model)
            val start = System.currentTimeMillis()

            val body =
                mapOf(
                    "model" to model,
                    "stream" to false,
                    "keep_alive" to "30m",
                    "messages" to
                        listOf(
                            mapOf("role" to "user", "content" to "ok"),
                        ),
                    "options" to mapOf("num_predict" to 1),
                )

            val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
            val entity = HttpEntity(objectMapper.writeValueAsString(body), headers)
            restTemplate.exchange("$baseUrl/api/chat", HttpMethod.POST, entity, Map::class.java)

            val elapsed = System.currentTimeMillis() - start
            log.info("Ollama chat 모델 워밍업 완료 model={} elapsed={}ms", model, elapsed)
        } catch (e: Exception) {
            log.warn("Ollama 워밍업 실패 model={}: {}", model, e.message)
        }
    }
}
