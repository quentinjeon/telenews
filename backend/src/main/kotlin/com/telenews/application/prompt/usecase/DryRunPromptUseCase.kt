package com.telenews.application.prompt.usecase

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.prompt.dto.DryRunRequest
import com.telenews.application.prompt.dto.DryRunResponse
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.prompt.PromptDryRunLog
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.*
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate

private const val MAX_DAILY_DRY_RUNS = 20

@Service
class DryRunPromptUseCase(
    private val promptTemplateRepository: PromptTemplateRepository,
    private val articleRepository: ArticleRepository,
    private val restTemplate: RestTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${openai.api-key:}") private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}") private val model: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun dryRun(key: String, request: DryRunRequest, createdBy: String): DryRunResponse {
        val templateKey = PromptTemplateKey.fromString(key)

        val todayCount = promptTemplateRepository.countTodayDryRunsByUser(createdBy)
        if (todayCount >= MAX_DAILY_DRY_RUNS) {
            throw DomainException.DryRunLimitExceeded(createdBy)
        }

        val activeTemplate = promptTemplateRepository.findActiveByKey(templateKey)
            ?: throw DomainException.PromptTemplateNotFound(key)

        val systemPrompt = request.promptOverride ?: activeTemplate.systemPrompt
        val (userContent, inputSummary) = buildUserContent(request, templateKey)

        val startMs = System.currentTimeMillis()
        val (outputResult, promptTokens, completionTokens, isSuccess, errorMessage) =
            callOpenAi(systemPrompt, userContent)
        val durationMs = (System.currentTimeMillis() - startMs).toInt()

        val log = promptTemplateRepository.saveDryRunLog(
            PromptDryRunLog(
                templateId = activeTemplate.id,
                templateKey = templateKey,
                inputSummary = inputSummary,
                outputResult = outputResult,
                isSuccess = isSuccess,
                errorMessage = errorMessage,
                durationMs = durationMs,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                createdBy = createdBy,
            )
        )

        return DryRunResponse(
            dryRunLogId = log.id!!,
            templateKey = key,
            isSuccess = isSuccess,
            outputResult = outputResult,
            durationMs = durationMs,
            promptTokens = promptTokens,
            completionTokens = completionTokens,
            errorMessage = errorMessage,
        )
    }

    private fun buildUserContent(request: DryRunRequest, key: PromptTemplateKey): Pair<String, String> {
        if (request.refinedContextOverride != null) {
            val json = objectMapper.writeValueAsString(request.refinedContextOverride)
            return json to "refinedContext 직접 입력 (${json.take(100)}...)"
        }

        if (!request.testArticleIds.isNullOrEmpty()) {
            val articles = articleRepository.findByIds(request.testArticleIds)
            val content = articles.joinToString("\n\n") { article ->
                "[기사] 제목: ${article.title}\n요약: ${article.summary}\n중요도: ${article.importanceScore}"
            }
            val summary = articles.joinToString(", ") { it.title.take(30) }
            return content to "기사 ${articles.size}개: $summary"
        }

        val defaultContent = "핵심 메시지: 주요 경제 지표 분석\n시장 영향: 단기 긍정적 신호"
        return defaultContent to "샘플 입력"
    }

    private data class OpenAiResult(
        val outputResult: String?,
        val promptTokens: Int?,
        val completionTokens: Int?,
        val isSuccess: Boolean,
        val errorMessage: String?,
    )

    @Suppress("UNCHECKED_CAST")
    private fun callOpenAi(systemPrompt: String, userContent: String): OpenAiResult {
        if (apiKey.isBlank()) {
            return OpenAiResult(
                outputResult = "{\"message\": \"API 키 미설정 — 드라이런 목업 응답\"}",
                promptTokens = 0,
                completionTokens = 0,
                isSuccess = true,
                errorMessage = null,
            )
        }

        return try {
            val headers = HttpHeaders().apply {
                set("Authorization", "Bearer $apiKey")
                contentType = MediaType.APPLICATION_JSON
            }
            val body = mapOf(
                "model" to model,
                "max_tokens" to 1500,
                "messages" to listOf(
                    mapOf("role" to "system", "content" to systemPrompt),
                    mapOf("role" to "user", "content" to userContent),
                ),
            )
            val response = restTemplate.exchange(
                "https://api.openai.com/v1/chat/completions",
                HttpMethod.POST,
                HttpEntity(objectMapper.writeValueAsString(body), headers),
                Map::class.java,
            )
            val choices = response.body?.get("choices") as? List<Map<String, Any>>
            val message = choices?.firstOrNull()?.get("message") as? Map<String, Any>
            val content = message?.get("content")?.toString()
            val usage = response.body?.get("usage") as? Map<String, Any>

            OpenAiResult(
                outputResult = content,
                promptTokens = (usage?.get("prompt_tokens") as? Int),
                completionTokens = (usage?.get("completion_tokens") as? Int),
                isSuccess = content != null,
                errorMessage = if (content == null) "OpenAI 응답 파싱 실패" else null,
            )
        } catch (e: Exception) {
            log.error("드라이런 OpenAI 호출 실패: ${e.message}", e)
            OpenAiResult(null, null, null, false, e.message)
        }
    }
}
