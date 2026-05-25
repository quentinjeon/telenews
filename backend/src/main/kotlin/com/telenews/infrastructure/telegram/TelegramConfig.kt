package com.telenews.infrastructure.telegram

import org.springframework.boot.web.client.RestTemplateBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestTemplate
import java.time.Duration

/**
 * 공용 RestTemplate Bean 설정
 *
 * - Ollama LLM 호출이 CPU 환경에서 길어질 수 있으므로 read timeout 6분
 * - 무한 대기로 인한 스케줄러 hang을 방지
 */
@Configuration
class TelegramConfig {
    @Bean
    fun restTemplate(builder: RestTemplateBuilder): RestTemplate =
        builder
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(360))
            .build()
}
