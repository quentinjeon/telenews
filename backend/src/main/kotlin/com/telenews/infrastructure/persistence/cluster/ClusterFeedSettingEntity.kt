package com.telenews.infrastructure.persistence.cluster

import com.telenews.domain.cluster.ClusterFeedSetting
import com.telenews.domain.cluster.ClusterFeedSettingRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository
import java.time.Instant

@Entity
@Table(name = "cluster_feed_settings")
class ClusterFeedSettingEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "setting_key", nullable = false, length = 100, unique = true)
    var settingKey: String,
    @Column(name = "setting_value", nullable = false, length = 500)
    var settingValue: String,
    @Column(name = "description", columnDefinition = "TEXT")
    var description: String? = null,
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): ClusterFeedSetting =
        ClusterFeedSetting(
            key = settingKey,
            value = settingValue,
            description = description,
        )
}

@Repository
interface ClusterFeedSettingJpaRepository : JpaRepository<ClusterFeedSettingEntity, Long> {
    fun findBySettingKey(key: String): ClusterFeedSettingEntity?
}

@Component
class ClusterFeedSettingRepositoryImpl(
    private val jpa: ClusterFeedSettingJpaRepository,
) : ClusterFeedSettingRepository {
    override fun findAll(): List<ClusterFeedSetting> = jpa.findAll().map { it.toDomain() }

    override fun findByKey(key: String): ClusterFeedSetting? = jpa.findBySettingKey(key)?.toDomain()

    override fun upsert(setting: ClusterFeedSetting): ClusterFeedSetting {
        val existing = jpa.findBySettingKey(setting.key)
        val entity =
            if (existing != null) {
                existing.apply {
                    settingValue = setting.value
                    if (setting.description != null) description = setting.description
                    updatedAt = Instant.now()
                }
            } else {
                ClusterFeedSettingEntity(
                    settingKey = setting.key,
                    settingValue = setting.value,
                    description = setting.description,
                    updatedAt = Instant.now(),
                )
            }
        return jpa.save(entity).toDomain()
    }

    override fun upsertAll(settings: List<ClusterFeedSetting>): List<ClusterFeedSetting> = settings.map { upsert(it) }
}
