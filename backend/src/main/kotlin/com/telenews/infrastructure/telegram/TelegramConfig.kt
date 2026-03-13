package com.telenews.infrastructure.telegram

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestTemplate

/**
 * 텔레그램 관련 Bean 설정
 */
@Configuration
class TelegramConfig {

    @Bean
    fun restTemplate(): RestTemplate = RestTemplate()
}
