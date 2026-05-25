package com.telenews.infrastructure.ai.content

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.cluster.port.ClusterHookGeneratorPort
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate

/**
 * OpenAI Fallback — 클러스터 헤드라인 훅 생성 (Layer 1.5)
 * - Primary: OllamaClusterHookAdapter
 * - API 키 미설정 시 null 반환 (UseCase 백오프)
 */
@Component("openAiClusterHookAdapter")
class OpenAiClusterHookAdapter(
    @Value("\${openai.api-key:}") private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}") private val model: String,
    private val restTemplate: RestTemplate,
    private val promptTemplateLoader: PromptTemplateLoader,
) : ClusterHookGeneratorPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    companion object {
        private const val API_URL = "https://api.openai.com/v1/chat/completions"
        private const val MAX_TOKENS = 120
    }

    override suspend fun generate(members: List<ClusterHookGeneratorPort.HookInput>): ClusterHookGeneratorPort.GenerationResult {
        if (members.isEmpty() || apiKey.isBlank()) {
            if (apiKey.isBlank() && members.isNotEmpty()) {
                log.error(
                    "[OPENAI_FALLBACK_ATTEMPTED] OpenAiClusterHookAdapter — 클러스터 훅 생성이 OpenAI로 폴백됨 (members={}). 키가 없어서 훅 없이 진행함.",
                    members.size,
                )
            }
            return ClusterHookGeneratorPort.GenerationResult(hook = null, model = model)
        }

        val systemPrompt = promptTemplateLoader.load(PromptTemplateKey.GENERATE_CLUSTER_HOOK)
        val userContent = buildUserContent(members)

        return try {
            val raw = callOpenAi(systemPrompt, userContent)
            ClusterHookGeneratorPort.GenerationResult(hook = parseHook(raw), model = model)
        } catch (e: Exception) {
            log.warn("OpenAI 훅 호출 실패: {}", e.message)
            ClusterHookGeneratorPort.GenerationResult(hook = null, model = model)
        }
    }

    private fun buildUserContent(members: List<ClusterHookGeneratorPort.HookInput>): String =
        buildString {
            appendLine("[클러스터 멤버 기사 ${members.size}건 — 중요도 내림차순]")
            members.forEachIndexed { i, m ->
                appendLine("${i + 1}. (importance ${"%.2f".format(m.importance)}) 제목: ${m.title}")
                val s = m.summary.take(200).trim()
                if (s.isNotBlank()) appendLine("   요약: $s")
            }
            appendLine()
            appendLine("위 묶음을 관통하는 1줄 임팩트 헤드라인을 시스템 프롬프트 규칙대로 생성하세요.")
        }

    private fun callOpenAi(
        systemPrompt: String,
        userContent: String,
    ): String {
        val headers =
            HttpHeaders().apply {
                set("Authorization", "Bearer $apiKey")
                contentType = MediaType.APPLICATION_JSON
            }
        val body =
            mapOf(
                "model" to model,
                "max_tokens" to MAX_TOKENS,
                "temperature" to 0.5,
                "response_format" to mapOf("type" to "json_object"),
                "messages" to
                    listOf(
                        mapOf("role" to "system", "content" to systemPrompt),
                        mapOf("role" to "user", "content" to userContent),
                    ),
            )
        val entity = HttpEntity(objectMapper.writeValueAsString(body), headers)
        val response = restTemplate.exchange(API_URL, HttpMethod.POST, entity, Map::class.java)

        @Suppress("UNCHECKED_CAST")
        val choices = response.body?.get("choices") as? List<Map<String, Any>>

        @Suppress("UNCHECKED_CAST")
        val message = choices?.firstOrNull()?.get("message") as? Map<String, Any>
        return message?.get("content")?.toString() ?: throw RuntimeException("OpenAI 응답 파싱 실패")
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseHook(raw: String): String? =
        try {
            val start = raw.indexOf('{')
            val end = raw.lastIndexOf('}')
            val json = if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any?>
            (map["hook"] as? String)?.trim()?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            log.warn("OpenAI 훅 응답 파싱 실패: {}", e.message)
            null
        }
}
