package com.telenews.presentation.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.Executor

/**
 * 비동기 작업 설정
 * - RSS 수집, DART 공시 수집 등 장시간 작업을 백그라운드 스레드에서 실행
 * - 각 수집기별 독립 Executor로 서로 블로킹하지 않음
 */
@Configuration
@EnableAsync
class AsyncConfig {

    @Bean("rssCollectionExecutor")
    fun rssCollectionExecutor(): Executor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = 1
        executor.maxPoolSize = 1   // RSS 수집은 동시 1개만 실행
        executor.queueCapacity = 0  // 큐잉하지 않고 즉시 거부
        executor.setThreadNamePrefix("rss-collect-")
        executor.initialize()
        return executor
    }

    @Bean("dartCollectionExecutor")
    fun dartCollectionExecutor(): Executor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = 1
        executor.maxPoolSize = 1   // DART 수집은 동시 1개만 실행
        executor.queueCapacity = 1  // 스케줄러 재실행 시 1개까지 대기 허용
        executor.setThreadNamePrefix("dart-collect-")
        executor.initialize()
        return executor
    }
}
