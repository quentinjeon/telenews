-- V27: 데이터 정합성 강화 — content_hash / dart_rcept_no UNIQUE 승격
-- PRD/감사: Docs/prd/20260517-phase4-stabilization-prd.md §4.1, DB_CLEAN_ARCH_AUDIT.md §3.2, §4.1
-- 비고: 본 마이그레이션은 원래 V25 → V26 으로 직렬 이양되었으나, 같은 V26 으로 작성된
--      `V26__signal_accuracy_check_outcome.sql` (agent-golf, DEV-BE-INF-005) 와 파일명 충돌이 발생하여
--      Flyway 부팅 차단(`Found more than one migration with version 26`)을 해소하기 위해
--      `DEV-STAB-PHASE4-001` 에서 **V27 로 최종 이양**. golf 의 V26 은 시그널 적중률 인프라가
--      즉시 운영에 필요했고 먼저 LOCK 점유 + 작성 시각이 빨라 그대로 유지함.
--
-- 목표:
--   1) articles.content_hash : INDEX → UNIQUE (RSS/공시 동시성 중복 차단)
--   2) disclosure_details.dart_rcept_no : INDEX → UNIQUE
--
-- 안전 정책 (Non-Destructive):
--   - 본 마이그레이션은 **데이터를 절대 삭제하지 않는다**.
--   - 중복 행이 발견되면 UNIQUE 승격을 SKIP 하고 경고 메시지만 출력한다.
--   - 운영 적용 전 staging 에서 아래 검출 쿼리로 정리 → 재실행(V28 등) 권장:
--       SELECT content_hash, COUNT(*) c FROM articles
--         WHERE content_hash IS NOT NULL
--         GROUP BY content_hash HAVING c > 1;
--       SELECT dart_rcept_no, COUNT(*) c FROM disclosure_details
--         WHERE dart_rcept_no IS NOT NULL
--         GROUP BY dart_rcept_no HAVING c > 1;
--   - 멱등성(idempotent): 이미 UNIQUE 가 적용되어 있으면 SKIP.

CREATE PROCEDURE apply_v27_migration()
BEGIN
    DECLARE dup_articles INT DEFAULT 0;
    DECLARE dup_disclosures INT DEFAULT 0;
    DECLARE current_idx_articles VARCHAR(64);
    DECLARE current_idx_disclosures VARCHAR(64);

    -- ============================================================
    -- 1. articles.content_hash UNIQUE 승격
    -- ============================================================

    -- 1-1. 이미 UNIQUE 가 적용되어 있는지 확인 (멱등)
    SELECT IFNULL(MAX(INDEX_NAME), '') INTO current_idx_articles
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'articles'
      AND COLUMN_NAME = 'content_hash'
      AND NON_UNIQUE = 0;

    IF current_idx_articles = '' THEN
        -- 1-2. 중복 검출
        SELECT COUNT(*) INTO dup_articles FROM (
            SELECT content_hash
            FROM articles
            WHERE content_hash IS NOT NULL
            GROUP BY content_hash
            HAVING COUNT(*) > 1
        ) t;

        IF dup_articles = 0 THEN
            -- 1-3. 안전 — 기존 INDEX 제거 후 UNIQUE 추가
            IF EXISTS (
                SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND INDEX_NAME = 'idx_articles_content_hash'
            ) THEN
                ALTER TABLE articles DROP INDEX idx_articles_content_hash;
            END IF;

            ALTER TABLE articles ADD UNIQUE KEY uk_articles_content_hash (content_hash);
            SELECT '[V27] articles.content_hash → UNIQUE 적용 완료' AS info;
        ELSE
            -- 1-4. 위험 — UNIQUE 승격 SKIP, 경고만
            SELECT CONCAT(
                '[V27][SKIP] articles.content_hash 중복 ', dup_articles,
                '건 존재 — INDEX 유지. staging 에서 사전 정리 후 V28 등 후속 마이그레이션으로 재시도하세요.'
            ) AS warning;
        END IF;
    ELSE
        SELECT '[V27] articles.content_hash UNIQUE 이미 적용됨 — SKIP' AS info;
    END IF;

    -- ============================================================
    -- 2. disclosure_details.dart_rcept_no UNIQUE 승격
    -- ============================================================

    -- 2-1. 이미 UNIQUE 인지 확인
    SELECT IFNULL(MAX(INDEX_NAME), '') INTO current_idx_disclosures
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'disclosure_details'
      AND COLUMN_NAME = 'dart_rcept_no'
      AND NON_UNIQUE = 0;

    IF current_idx_disclosures = '' THEN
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
            SELECT '[V27] disclosure_details.dart_rcept_no → UNIQUE 적용 완료' AS info;
        ELSE
            SELECT CONCAT(
                '[V27][SKIP] disclosure_details.dart_rcept_no 중복 ', dup_disclosures,
                '건 존재 — INDEX 유지. staging 에서 사전 정리 후 V28 등 후속 마이그레이션으로 재시도하세요.'
            ) AS warning;
        END IF;
    ELSE
        SELECT '[V27] disclosure_details.dart_rcept_no UNIQUE 이미 적용됨 — SKIP' AS info;
    END IF;

END;

CALL apply_v27_migration();
DROP PROCEDURE IF EXISTS apply_v27_migration;
