-- V28: 피드 메타데이터 백필 + V27 SKIP된 UNIQUE 승격 재시도
-- 작성: 2026-05-18 (MCP 6관점 진단 결과 P0-1~4 조치)
-- 관련:
--   * MCP MySQL 진단 — feed_score NULL 100%, published_at NULL 98.7%, content_hash NULL 91%
--   * V21 (자동 발행 + view_count + feed_score 컬럼 추가)
--   * V27 (UNIQUE 승격 — 중복 존재 시 SKIP)
--   * Article.computeFeedScore() — domain/article/Article.kt
--
-- 목적:
--   1) published_at 백필 (NULL → reviewed_at OR created_at)
--   2) content_hash 백필 (NULL → SHA2(original_url|title)) — 중복 발생 행은 NULL 유지
--   3) feed_score 백필 (importance*0.4 + recency*0.3 + view*0.2 + reliability*0.1)
--   4) V27 SKIP 되었을 가능성이 있는 UNIQUE 인덱스 재시도 (idempotent)
--
-- 안전 정책 (Non-Destructive):
--   - 본 마이그레이션은 데이터를 절대 삭제하지 않는다.
--   - 대량 UPDATE 는 한 트랜잭션으로 처리 (lock 시간 ~30초~3분 예상, 58k rows × 425MB).
--   - 멱등성: 이미 채워진 값은 덮어쓰지 않는다 (WHERE NULL/0 조건).
--   - content_hash 중복 발생 시 첫 ROW(MIN(id))만 채운다 → V27 UNIQUE 재시도 안전.
--
-- 운영 적용 전 staging 점검:
--   SELECT COUNT(*) FROM articles WHERE feed_score = 0 OR feed_score IS NULL;
--   SELECT COUNT(*) FROM articles WHERE published_at IS NULL;
--   SELECT COUNT(*) FROM articles WHERE content_hash IS NULL;

-- ============================================================
-- 1. published_at 백필
-- ============================================================
-- 우선순위: reviewed_at(검토 완료된 기사) → created_at(수집 시점)
UPDATE articles
SET published_at = COALESCE(reviewed_at, created_at)
WHERE published_at IS NULL;

SELECT CONCAT('[V28] published_at 백필 완료: ', ROW_COUNT(), ' 건') AS info;

-- ============================================================
-- 2. content_hash 백필 — 중복 회피 모드
-- ============================================================
-- 2-1. 중복 가능성이 없는 행만 채운다 (각 url+title 조합당 가장 작은 id 한 건만).
--      이렇게 하면 V27 UNIQUE 승격 재시도 시 충돌이 없다.
UPDATE articles a
JOIN (
    SELECT MIN(id) AS keep_id
    FROM articles
    WHERE content_hash IS NULL
      AND original_url IS NOT NULL
      AND title IS NOT NULL
      AND title <> ''
    GROUP BY SHA2(CONCAT(IFNULL(original_url, ''), '|', IFNULL(title, '')), 256)
) g ON a.id = g.keep_id
SET a.content_hash = SHA2(CONCAT(IFNULL(a.original_url, ''), '|', IFNULL(a.title, '')), 256)
WHERE a.content_hash IS NULL;

SELECT CONCAT('[V28] content_hash 백필 (중복 회피): ', ROW_COUNT(), ' 건') AS info;

-- 2-2. 백필 후 남은 NULL 분포 확인 (운영자가 모니터링용으로 사용)
SELECT
    SUM(CASE WHEN content_hash IS NULL THEN 1 ELSE 0 END) AS still_null,
    COUNT(*) AS total
FROM articles;

-- ============================================================
-- 3. feed_score 백필 (Article.computeFeedScore 와 동등한 공식)
-- ============================================================
-- recency:
--   ageHours <= 24 → 1.0
--   ageHours <= 48 → 0.5
--   else           → 0.2
-- view_score: log(view_count+1) / log(max_view_count+1)
-- reliability: COALESCE(channels.reliability_score, 0.5)
--
-- view_count 대부분 0 이므로 max_view_count 가 0 또는 1 일 가능성 → view_score = 0 으로 안전 처리.

SET @max_view := (SELECT GREATEST(IFNULL(MAX(view_count), 0), 1) FROM articles);

UPDATE articles a
LEFT JOIN channels c ON c.id = a.channel_id
SET a.feed_score = LEAST(
    1.0,
    GREATEST(
        0.0,
        (IFNULL(a.importance_score, 0.0) * 0.4)
        + (CASE
              WHEN TIMESTAMPDIFF(HOUR, COALESCE(a.published_at, a.created_at), NOW()) <= 24 THEN 1.0
              WHEN TIMESTAMPDIFF(HOUR, COALESCE(a.published_at, a.created_at), NOW()) <= 48 THEN 0.5
              ELSE 0.2
           END * 0.3)
        + (CASE
              WHEN @max_view <= 1 THEN 0.0
              ELSE LOG(a.view_count + 1) / LOG(@max_view + 1)
           END * 0.2)
        + (IFNULL(c.reliability_score, 0.5) * 0.1)
    )
)
WHERE a.feed_score = 0 OR a.feed_score IS NULL;

SELECT CONCAT('[V28] feed_score 백필 완료: ', ROW_COUNT(), ' 건') AS info;

-- ============================================================
-- 4. V27 SKIP 되었을 가능성이 있는 UNIQUE 인덱스 재시도 (idempotent)
-- ============================================================
DROP PROCEDURE IF EXISTS apply_v28_uniqueness_retry;

CREATE PROCEDURE apply_v28_uniqueness_retry()
BEGIN
    DECLARE dup_articles INT DEFAULT 0;
    DECLARE dup_disclosures INT DEFAULT 0;
    DECLARE has_unique_articles INT DEFAULT 0;
    DECLARE has_unique_disclosures INT DEFAULT 0;

    -- ---------- articles.content_hash ----------
    SELECT COUNT(*) INTO has_unique_articles
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'articles'
      AND COLUMN_NAME = 'content_hash'
      AND NON_UNIQUE = 0;

    IF has_unique_articles = 0 THEN
        SELECT COUNT(*) INTO dup_articles FROM (
            SELECT content_hash
            FROM articles
            WHERE content_hash IS NOT NULL
            GROUP BY content_hash
            HAVING COUNT(*) > 1
        ) t;

        IF dup_articles = 0 THEN
            IF EXISTS (
                SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND INDEX_NAME = 'idx_articles_content_hash'
            ) THEN
                ALTER TABLE articles DROP INDEX idx_articles_content_hash;
            END IF;
            ALTER TABLE articles ADD UNIQUE KEY uk_articles_content_hash (content_hash);
            SELECT '[V28] articles.content_hash → UNIQUE 적용 완료' AS info;
        ELSE
            SELECT CONCAT(
                '[V28][SKIP] articles.content_hash 중복 ', dup_articles,
                '건 — INDEX 유지. staging 정리 후 V29 등 후속 마이그레이션으로 재시도하세요.'
            ) AS warning;
        END IF;
    ELSE
        SELECT '[V28] articles.content_hash UNIQUE 이미 적용됨 — SKIP' AS info;
    END IF;

    -- ---------- disclosure_details.dart_rcept_no ----------
    SELECT COUNT(*) INTO has_unique_disclosures
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'disclosure_details'
      AND COLUMN_NAME = 'dart_rcept_no'
      AND NON_UNIQUE = 0;

    IF has_unique_disclosures = 0 THEN
        SELECT COUNT(*) INTO dup_disclosures FROM (
            SELECT dart_rcept_no
            FROM disclosure_details
            WHERE dart_rcept_no IS NOT NULL
            GROUP BY dart_rcept_no
            HAVING COUNT(*) > 1
        ) t;

        IF dup_disclosures = 0 THEN
            IF EXISTS (
                SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'disclosure_details' AND INDEX_NAME = 'idx_disclosure_dart_rcept_no'
            ) THEN
                ALTER TABLE disclosure_details DROP INDEX idx_disclosure_dart_rcept_no;
            END IF;
            ALTER TABLE disclosure_details ADD UNIQUE KEY uk_disclosure_dart_rcept_no (dart_rcept_no);
            SELECT '[V28] disclosure_details.dart_rcept_no → UNIQUE 적용 완료' AS info;
        ELSE
            SELECT CONCAT(
                '[V28][SKIP] disclosure_details.dart_rcept_no 중복 ', dup_disclosures,
                '건 — INDEX 유지. staging 정리 후 V29 등 후속 마이그레이션으로 재시도하세요.'
            ) AS warning;
        END IF;
    ELSE
        SELECT '[V28] disclosure_details.dart_rcept_no UNIQUE 이미 적용됨 — SKIP' AS info;
    END IF;
END;

CALL apply_v28_uniqueness_retry();
DROP PROCEDURE IF EXISTS apply_v28_uniqueness_retry;
