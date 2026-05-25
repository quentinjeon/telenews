package com.telenews.infrastructure.ai.ollama

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.cluster.port.ClusterHookGeneratorPort
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

/**
 * Ollama 기반 클러스터 헤드라인 훅 생성기 (Layer 1.5, 무료/Primary)
 *
 * - GENERATE_CLUSTER_HOOK 프롬프트 로드 → {"hook": "..."} JSON 응답 파싱
 * - 실패/공백/파싱 에러는 모두 null hook 반환 (UseCase에서 백오프 처리)
 */
@Component
@Primary
class OllamaClusterHookAdapter(
    private val ollama: OllamaChatClient,
    private val promptTemplateLoader: PromptTemplateLoader,
) : ClusterHookGeneratorPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val objectMapper = ObjectMapper()

    override suspend fun generate(members: List<ClusterHookGeneratorPort.HookInput>): ClusterHookGeneratorPort.GenerationResult {
        if (members.isEmpty()) {
            return ClusterHookGeneratorPort.GenerationResult(hook = null, model = ollama.model)
        }
        if (!ollama.isEnabled) {
            log.debug("Ollama 비활성화 — 훅 생성 스킵")
            return ClusterHookGeneratorPort.GenerationResult(hook = null, model = ollama.model)
        }

        val systemPrompt = promptTemplateLoader.load(PromptTemplateKey.GENERATE_CLUSTER_HOOK)
        val userContent = buildUserContent(members)

        val raw =
            try {
                ollama.chat(
                    systemPrompt = systemPrompt,
                    userContent = userContent,
                    jsonMode = true,
                    maxTokens = 120,
                    temperature = 0.5,
                )
            } catch (e: Exception) {
                log.warn("Ollama 훅 호출 실패: {}", e.message)
                null
            }

        if (raw.isNullOrBlank()) {
            return ClusterHookGeneratorPort.GenerationResult(hook = null, model = ollama.model)
        }

        val hook = parseHook(raw)
        return ClusterHookGeneratorPort.GenerationResult(hook = hook, model = ollama.model)
    }

    private fun buildUserContent(members: List<ClusterHookGeneratorPort.HookInput>): String =
        buildString {
            appendLine("[클러스터 멤버 기사 ${members.size}건 — 중요도 내림차순]")
            members.forEachIndexed { i, m ->
                appendLine("${i + 1}. (importance ${"%.2f".format(m.importance)}) 제목: ${m.title}")
                val summarySnippet = m.summary.take(200).trim()
                if (summarySnippet.isNotBlank()) {
                    appendLine("   요약: $summarySnippet")
                }
            }
            appendLine()
            appendLine("위 묶음을 관통하는 1줄 임팩트 헤드라인을 시스템 프롬프트 규칙대로 생성하세요.")
        }

    private fun parseHook(raw: String): String? =
        try {
            val json = extractJson(raw)

            @Suppress("UNCHECKED_CAST")
            val map = objectMapper.readValue(json, Map::class.java) as Map<String, Any?>
            (map["hook"] as? String)?.trim()?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            log.warn("Ollama 훅 응답 파싱 실패: {} (raw={})", e.message, raw.take(120))
            null
        }

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }
}
