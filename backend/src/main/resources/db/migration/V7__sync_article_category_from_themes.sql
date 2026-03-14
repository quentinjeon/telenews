-- ============================================================
-- V7: 분류 규칙 기반 Article.category 동기화
-- ============================================================
-- article_themes 테이블의 매핑 정보를 기반으로
-- 기존 기사의 category 컬럼을 업데이트한다.
-- 가장 높은 우선순위(lowest priority value) 매칭 규칙의 테마 slug로 결정.
-- ============================================================

-- 1단계: 분류 규칙에 의해 매핑된 기사의 category를 테마 slug 기반으로 업데이트
-- article_themes에서 가장 우선순위 높은 규칙으로 매핑된 테마를 기준으로 category 결정
UPDATE articles a
INNER JOIN (
    -- 각 기사별로 가장 우선순위가 높은 규칙(최소 priority)의 테마 slug를 조회
    SELECT
        at2.article_id,
        t.slug AS theme_slug,
        cr.priority
    FROM article_themes at2
    INNER JOIN themes t ON at2.theme_id = t.id
    INNER JOIN category_rules cr ON at2.rule_id = cr.id
    WHERE at2.tagged_by = 'RULE'
      AND at2.rule_id IS NOT NULL
    ORDER BY at2.article_id, cr.priority ASC
) ranked ON a.id = ranked.article_id
SET a.category = CASE ranked.theme_slug
    WHEN 'economy'       THEN 'ECONOMY'
    WHEN 'stock'         THEN 'STOCK'
    WHEN 'crypto'        THEN 'CRYPTO'
    WHEN 'real-estate'   THEN 'REAL_ESTATE'
    WHEN 'tech'          THEN 'TECH'
    WHEN 'semiconductor' THEN 'TECH'
    WHEN 'ai'            THEN 'TECH'
    WHEN 'startup'       THEN 'STARTUP'
    WHEN 'energy'        THEN 'OTHERS'
    WHEN 'bio-health'    THEN 'OTHERS'
    WHEN 'politics'      THEN 'POLITICS'
    WHEN 'global'        THEN 'GLOBAL'
    ELSE 'OTHERS'
END,
    a.updated_at = NOW()
WHERE a.category = 'OTHERS';

-- 주의: 위 쿼리는 MySQL의 UPDATE ... JOIN ... ORDER BY 제한으로
-- 실제로는 각 article_id마다 가장 낮은 priority의 theme_slug를 하나만 가져와야 함.
-- MySQL에서 서브쿼리 내 ORDER BY + LIMIT가 JOIN에서 보장되지 않으므로
-- 더 정확한 방식으로 재작성:

-- 2단계: 정확한 최고 우선순위 규칙 기반 업데이트 (1단계 결과 보정)
UPDATE articles a
INNER JOIN (
    SELECT sub.article_id, sub.theme_slug
    FROM (
        SELECT
            at2.article_id,
            t.slug AS theme_slug,
            ROW_NUMBER() OVER (PARTITION BY at2.article_id ORDER BY cr.priority ASC) AS rn
        FROM article_themes at2
        INNER JOIN themes t ON at2.theme_id = t.id
        INNER JOIN category_rules cr ON at2.rule_id = cr.id
        WHERE at2.tagged_by = 'RULE'
          AND at2.rule_id IS NOT NULL
    ) sub
    WHERE sub.rn = 1
) best ON a.id = best.article_id
SET a.category = CASE best.theme_slug
    WHEN 'economy'       THEN 'ECONOMY'
    WHEN 'stock'         THEN 'STOCK'
    WHEN 'crypto'        THEN 'CRYPTO'
    WHEN 'real-estate'   THEN 'REAL_ESTATE'
    WHEN 'tech'          THEN 'TECH'
    WHEN 'semiconductor' THEN 'TECH'
    WHEN 'ai'            THEN 'TECH'
    WHEN 'startup'       THEN 'STARTUP'
    WHEN 'energy'        THEN 'OTHERS'
    WHEN 'bio-health'    THEN 'OTHERS'
    WHEN 'politics'      THEN 'POLITICS'
    WHEN 'global'        THEN 'GLOBAL'
    ELSE 'OTHERS'
END,
    a.updated_at = NOW();
