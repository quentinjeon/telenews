-- V38: 기존 클러스터의 has_trusted_source 백필
-- application.yml > clustering.trusted-sources 리스트 확장(영어 매체 추가)에 맞춰
-- 활성 클러스터의 hasTrustedSource를 멤버 기사가 속한 채널 이름으로 재계산한다.
--
-- 매칭 방식: 채널 이름이 신뢰 매체 키워드를 포함(LIKE %키워드%)하면 true.
-- 효과: PENDING_REVIEW에 갇혀있던 영어 매체 클러스터들이 다음 자동 발행 사이클(5분)에 통과한다.

UPDATE article_clusters c
SET c.has_trusted_source = TRUE
WHERE c.status IN ('PENDING_REVIEW', 'AUTO_PUBLISHED', 'PUBLISHED')
  AND c.has_trusted_source = FALSE
  AND EXISTS (
      SELECT 1
      FROM article_cluster_members m
      JOIN articles a ON a.id = m.article_id
      JOIN channels ch ON ch.id = a.channel_id
      WHERE m.cluster_id = c.id
        AND (
            ch.name LIKE '%한국경제%'
         OR ch.name LIKE '%매일경제%'
         OR ch.name LIKE '%연합뉴스%'
         OR ch.name LIKE '%서울경제%'
         OR ch.name LIKE '%이데일리%'
         OR ch.name LIKE '%전자신문%'
         OR ch.name LIKE '%조선일보%'
         OR ch.name LIKE '%동아일보%'
         OR ch.name LIKE '%중앙일보%'
         OR ch.name LIKE '%경향신문%'
         OR ch.name LIKE '%뉴시스%'
         OR ch.name LIKE '%MoneyToday%'
         OR ch.name LIKE '%BBC%'
         OR ch.name LIKE '%Reuters%'
         OR ch.name LIKE '%Bloomberg%'
         OR ch.name LIKE '%CNBC%'
         OR ch.name LIKE '%CNN%'
         OR ch.name LIKE '%NYT%'
         OR ch.name LIKE '%New York Times%'
         OR ch.name LIKE '%MarketWatch%'
         OR ch.name LIKE '%WSJ%'
         OR ch.name LIKE '%Wall Street Journal%'
         OR ch.name LIKE '%Financial Times%'
         OR ch.name LIKE '%TechCrunch%'
         OR ch.name LIKE '%The Verge%'
         OR ch.name LIKE '%Ars Technica%'
         OR ch.name LIKE '%Nikkei%'
         OR ch.name LIKE '%닛케이%'
        )
  );
