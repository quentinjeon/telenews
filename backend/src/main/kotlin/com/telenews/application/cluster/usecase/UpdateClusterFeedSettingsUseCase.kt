package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.service.ClusterRankingWeightsProvider
import com.telenews.domain.cluster.ClusterFeedSetting
import com.telenews.domain.cluster.ClusterFeedSettingRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 어드민 가중치/설정 upsert + 캐시 무효화
 */
@Service
class UpdateClusterFeedSettingsUseCase(
    private val repo: ClusterFeedSettingRepository,
    private val provider: ClusterRankingWeightsProvider,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun update(settings: Map<String, String>): Map<String, String> {
        if (settings.isEmpty()) return emptyMap()
        val updated =
            repo.upsertAll(
                settings.map { (k, v) -> ClusterFeedSetting(key = k, value = v) },
            )
        provider.invalidate()
        log.info("cluster_feed_settings 갱신: {}건 (invalidate 완료)", updated.size)
        return updated.associate { it.key to it.value }
    }

    @Transactional(readOnly = true)
    fun getAll(): Map<String, String> = repo.findAll().associate { it.key to it.value }
}
