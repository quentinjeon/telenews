package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.web.client.RestTemplateBuilder
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.http.client.ClientHttpRequestFactory
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.net.http.HttpClient
import java.time.Duration
import java.util.function.Supplier

/**
 * Ollama Chat API 공통 클라이언트 (로컬 LLM, 무료)
 *
 * - POST {baseUrl}/api/chat
 * - {"model": "qwen2.5:3b", "messages": [...], "stream": false, "format": "json", "options": {...}}
 * - 응답: {"message": {"role": "assistant", "content": "{...}"}, ...}
 *
 * PRD 20260518-content-make-stabilization-prd.md F4:
 *   - `ollama.chat.timeout-seconds` (기본 120s) 가 실제 HTTP 호출에 적용되도록
 *     공용 RestTemplate 이 아닌 전용 RestTemplate 을 직접 생성한다.
 *   - 공용 RestTemplate(360s) 의 영향과 분리되어 Ollama 응답이 비정상적으로
 *     늘어지는 경우 빠르게 끊고 FAILED 로 전환 가능.
 */
@Component
class OllamaChatClient(
    @Value("\${ollama.chat.base-url:http://localhost:11434}")
    private val baseUrl: String,
    @Value("\${ollama.chat.model:qwen2.5:3b}")
    private val defaultModel: String,
    @Value("\${ollama.chat.timeout-seconds:120}")
    private val timeoutSeconds: Long,
    @Value("\${ollama.chat.enabled:true}")
    private val enabled: Boolean,
    builder: RestTemplateBuilder,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    /**
     * 전용 RestTemplate — JDK HttpClient 기반으로 readTimeout 강제 적용
     *
     * ⚠️ Spring Boot 3.x + reactor-netty 클래스패스가 있으면 `RestTemplateBuilder.readTimeout()` 이
     * `ReactorClientHttpRequestFactory` 에 전달되지만, Reactor Netty 는 response timeout 별도 설정 필요로
     * **readTimeout 이 실제로 적용되지 않아 무한 hang 가능** (4시간+ hang 사례 발견 2026-05-18).
     *
     * → `JdkClientHttpRequestFactory` 를 직접 주입하여 JDK `HttpClient` 의 connectTimeout +
     *    factory 의 readTimeout 으로 안전하게 끊는다.
     */
    private val restTemplate: RestTemplate =
        run {
            val httpClient =
                HttpClient
                    .newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build()
            val factory: ClientHttpRequestFactory =
                JdkClientHttpRequestFactory(httpClient).apply {
                    setReadTimeout(Duration.ofSeconds(timeoutSeconds))
                }
            builder.requestFactory(Supplier<ClientHttpRequestFactory> { factory }).build()
        }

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
            val body =
                mutableMapOf<String, Any>(
                    "model" to defaultModel,
                    "stream" to false,
                    // 모델을 메모리에 상주시켜 첫 응답 후 빠른 응답 확보
                    "keep_alive" to "30m",
                    "messages" to
                        listOf(
                            mapOf("role" to "system", "content" to systemPrompt),
                            mapOf("role" to "user", "content" to userContent),
                        ),
                    "options" to
                        mapOf(
                            "temperature" to temperature,
                            "num_predict" to maxTokens,
                            "num_ctx" to 8192,
                        ),
                )
            if (jsonMode) {
                body["format"] = "json"
            }

            val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
            val entity = HttpEntity(objectMapper.writeValueAsString(body), headers)

            val start = System.currentTimeMillis()
            log.info(
                "Ollama chat 호출 시작 model={} userLen={} maxTokens={} json={}",
                defaultModel,
                userContent.length,
                maxTokens,
                jsonMode,
            )
            val response =
                restTemplate.exchange(
                    "$baseUrl/api/chat",
                    HttpMethod.POST,
                    entity,
                    Map::class.java,
                )
            val elapsed = System.currentTimeMillis() - start

            @Suppress("UNCHECKED_CAST")
            val message = response.body?.get("message") as? Map<String, Any>
            val content = message?.get("content")?.toString()
            log.info(
                "Ollama chat 응답 model={} elapsed={}ms tokens~{} json={}",
                defaultModel,
                elapsed,
                content?.length ?: 0,
                jsonMode,
            )
            content
        } catch (e: Exception) {
            log.warn("Ollama chat 호출 실패 model={}: {}", defaultModel, e.message)
            null
        }
    }

    /** Ollama 서버 헬스체크 */
    fun isHealthy(): Boolean =
        try {
            if (!enabled) {
                false
            } else {
                restTemplate.getForObject("$baseUrl/api/tags", Map::class.java) != null
            }
        } catch (e: Exception) {
            false
        }
}
