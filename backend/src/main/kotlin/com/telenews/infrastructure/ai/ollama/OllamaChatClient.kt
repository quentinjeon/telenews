package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.time.Duration

/**
 * Ollama Chat API 공통 클라이언트 (로컬 LLM, 무료)
 *
 * - POST {baseUrl}/api/chat
 * - {"model": "qwen2.5:3b", "messages": [...], "stream": false, "format": "json", "options": {...}}
 * - 응답: {"message": {"role": "assistant", "content": "{...}"}, ...}
 */
@Component
class OllamaChatClient(
    @Value("\${ollama.chat.base-url:http://localhost:11434}")
    private val baseUrl: String,
    @Value("\${ollama.chat.model:qwen2.5:3b}")
    private val defaultModel: String,
    @Value("\${ollama.chat.timeout-seconds:60}")
    private val timeoutSeconds: Long,
    @Value("\${ollama.chat.enabled:true}")
    private val enabled: Boolean,
    private val restTemplate: RestTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    /** 현재 활성화된 chat 모델명 */
    val model: String get() = defaultModel

    /** Ollama 사용 가능 여부 (백엔드 부팅 시 1회 체크) */
    val isEnabled: Boolean get() = enabled

    /**
     * Ollama Chat 호출 → JSON 모드 응답 문자열 반환
     *
     * @param systemPrompt 시스템 프롬프트
     * @param userContent 사용자 메시지
     * @param jsonMode true면 format=json 강제, false면 자유 텍스트
     * @param maxTokens 응답 최대 토큰 (Ollama options.num_predict)
     * @param temperature 창의성 (낮을수록 일관성)
     * @return 모델 응답 문자열 (null 시 호출 실패)
     */
    fun chat(
        systemPrompt: String,
        userContent: String,
        jsonMode: Boolean = true,
        maxTokens: Int = 800,
        temperature: Double = 0.3,
    ): String? {
        if (!enabled) {
            log.debug("Ollama chat disabled")
            return null
        }
        return try {
            val body = mutableMapOf<String, Any>(
                "model" to defaultModel,
                "stream" to false,
                // 모델을 메모리에 상주시켜 첫 응답 후 빠른 응답 확보
                "keep_alive" to "30m",
                "messages" to listOf(
                    mapOf("role" to "system", "content" to systemPrompt),
                    mapOf("role" to "user", "content" to userContent),
                ),
                "options" to mapOf(
                    "temperature" to temperature,
                    "num_predict" to maxTokens,
                    "num_ctx" to 4096,
                ),
            )
            if (jsonMode) {
                body["format"] = "json"
            }

            val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
            val entity = HttpEntity(objectMapper.writeValueAsString(body), headers)

            val start = System.currentTimeMillis()
            log.info("Ollama chat 호출 시작 model={} userLen={} maxTokens={} json={}",
                defaultModel, userContent.length, maxTokens, jsonMode)
            val response = restTemplate.exchange(
                "$baseUrl/api/chat",
                HttpMethod.POST,
                entity,
                Map::class.java,
            )
            val elapsed = System.currentTimeMillis() - start

            @Suppress("UNCHECKED_CAST")
            val message = response.body?.get("message") as? Map<String, Any>
            val content = message?.get("content")?.toString()
            log.info("Ollama chat 응답 model={} elapsed={}ms tokens~{} json={}",
                defaultModel, elapsed, content?.length ?: 0, jsonMode)
            content
        } catch (e: Exception) {
            log.warn("Ollama chat 호출 실패 model={}: {}", defaultModel, e.message)
            null
        }
    }

    /** Ollama 서버 헬스체크 */
    fun isHealthy(): Boolean = try {
        if (!enabled) false
        else restTemplate.getForObject("$baseUrl/api/tags", Map::class.java) != null
    } catch (e: Exception) {
        false
    }
}
