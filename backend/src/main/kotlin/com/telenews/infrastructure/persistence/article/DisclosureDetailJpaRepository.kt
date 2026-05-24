package com.telenews.infrastructure.persistence.article

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA 리포지토리: 공시 상세
 */
@Repository
interface DisclosureDetailJpaRepository : JpaRepository<DisclosureDetailEntity, Long> {

    fun findByDartRceptNo(dartRceptNo: String): DisclosureDetailEntity?

    fun existsByDartRceptNo(dartRceptNo: String): Boolean

    fun deleteByArticleId(articleId: Long)

    fun findByArticleIdIn(articleIds: Collection<Long>): List<DisclosureDetailEntity>

    fun findByStockCodeAndFilingDateBetween(
        stockCode: String,
        from: java.time.LocalDate,
        to: java.time.LocalDate,
    ): List<DisclosureDetailEntity>

    /**
     * 종목 오염 감지: 한 DISCLOSURE 클러스터 안에 stock_code 가 서로 다른 멤버 2개 이상이 있는 케이스.
     * 결과: [cluster_id, distinct_stocks, stock_codes_csv, stock_names_csv, member_count]
     * MySQL GROUP_CONCAT 사용 — 다른 DB 포팅 시 주의.
     */
    @Query(
        value = """
            SELECT
                ac.id AS clusterId,
                COUNT(DISTINCT dd.stock_code) AS distinctStocks,
                GROUP_CONCAT(DISTINCT dd.stock_code ORDER BY dd.stock_code) AS stockCodes,
                GROUP_CONCAT(DISTINCT dd.stock_name ORDER BY dd.stock_name) AS stockNames,
                COUNT(*) AS memberCount
            FROM article_clusters ac
            JOIN cluster_members cm ON cm.cluster_id = ac.id
            JOIN disclosure_details dd ON dd.article_id = cm.article_id
            WHERE ac.content_type = 'DISCLOSURE'
              AND ac.last_updated_at >= :since
              AND dd.stock_code IS NOT NULL
              AND dd.stock_code <> ''
            GROUP BY ac.id
            HAVING COUNT(DISTINCT dd.stock_code) >= 2
            ORDER BY distinctStocks DESC, memberCount DESC
            LIMIT :maxResults
        """,
        nativeQuery = true,
    )
    fun findContaminatedClusters(
        @Param("since") since: java.time.Instant,
        @Param("maxResults") maxResults: Int,
    ): List<Array<Any>>
}
