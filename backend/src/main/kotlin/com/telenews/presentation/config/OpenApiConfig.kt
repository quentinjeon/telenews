package com.telenews.presentation.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.servers.Server
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * OpenAPI (Swagger) 문서 설정
 */
@Configuration
class OpenApiConfig {
    @Bean
    fun openAPI(): OpenAPI =
        OpenAPI()
            .info(
                Info()
                    .title("TeleNews API")
                    .description("텔레그램 금융 뉴스 모니터링 + AI 요약 플랫폼 API")
                    .version("1.0.0")
                    .contact(
                        Contact()
                            .name("TeleNews Team")
                            .email("team@telenews.dev"),
                    ),
            ).servers(
                listOf(
                    Server().url("http://localhost:8080").description("Local"),
                ),
            )
}
