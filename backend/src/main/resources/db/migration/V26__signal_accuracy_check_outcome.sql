-- V26: signal_accuracy_checks 확장 — outcome / evaluated_on 컬럼 추가
-- PRD/ADR: agent-based-trading-system-prd.md (ADR-030)
-- 후속 작업: DEV-BE-DOM-001 (agent-charlie) → DEV-BE-INF-005 (agent-golf)
--
-- 변경 사항:
--   1) outcome VARCHAR(30) NULL — HIT / MISS / NEUTRAL / INSUFFICIENT_DATA
--   2) evaluated_on DATE NULL — 평가 기준 날짜 (KST)
--   3) 인덱스 2개 추가 (outcome, evaluated_on)
--   4) 기존 is_accurate 값 → outcome 백필
--
-- 안전 정책 (Non-Destructive + Idempotent):
--   - 컬럼/인덱스가 이미 존재하면 SKIP (정보스키마 체크)
--   - is_accurate 컬럼은 유지 (하위 호환). outcome 은 신규 필드로 추가만 함.
--   - 백필은 outcome IS NULL 인 행에만 수행 → 멱등 보장

CREATE PROCEDURE apply_v26_migration()
BEGIN
    DECLARE has_outcome_col INT DEFAULT 0;
    DECLARE has_evaluated_on_col INT DEFAULT 0;
    DECLARE has_outcome_idx INT DEFAULT 0;
    DECLARE has_evaluated_on_idx INT DEFAULT 0;

    -- ============================================================
    -- 1. outcome 컬럼 추가
    -- ============================================================
    SELECT COUNT(*) INTO has_outcome_col
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'signal_accuracy_checks'
      AND COLUMN_NAME = 'outcome';

    IF has_outcome_col = 0 THEN
        ALTER TABLE signal_accuracy_checks
            ADD COLUMN outcome VARCHAR(30) NULL
            COMMENT 'HIT | MISS | NEUTRAL | INSUFFICIENT_DATA (ADR-030)';
        SELECT '[V26] outcome 컬럼 추가 완료' AS info;
    ELSE
        SELECT '[V26] outcome 컬럼 이미 존재 — SKIP' AS info;
    END IF;

    -- ============================================================
    -- 2. evaluated_on 컬럼 추가
    -- ============================================================
    SELECT COUNT(*) INTO has_evaluated_on_col
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'signal_accuracy_checks'
      AND COLUMN_NAME = 'evaluated_on';

    IF has_evaluated_on_col = 0 THEN
        ALTER TABLE signal_accuracy_checks
            ADD COLUMN evaluated_on DATE NULL
            COMMENT '평가 기준 날짜 (KST). signal.generated_at + horizon 일';
        SELECT '[V26] evaluated_on 컬럼 추가 완료' AS info;
    ELSE
        SELECT '[V26] evaluated_on 컬럼 이미 존재 — SKIP' AS info;
    END IF;

    -- ============================================================
    -- 3. 인덱스 추가
    -- ============================================================
    SELECT COUNT(*) INTO has_outcome_idx
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'signal_accuracy_checks'
      AND INDEX_NAME = 'idx_signal_accuracy_outcome';

    IF has_outcome_idx = 0 THEN
        ALTER TABLE signal_accuracy_checks
            ADD INDEX idx_signal_accuracy_outcome (outcome);
        SELECT '[V26] idx_signal_accuracy_outcome 인덱스 추가 완료' AS info;
    END IF;

    SELECT COUNT(*) INTO has_evaluated_on_idx
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'signal_accuracy_checks'
      AND INDEX_NAME = 'idx_signal_accuracy_evaluated_on';

    IF has_evaluated_on_idx = 0 THEN
        ALTER TABLE signal_accuracy_checks
            ADD INDEX idx_signal_accuracy_evaluated_on (evaluated_on);
        SELECT '[V26] idx_signal_accuracy_evaluated_on 인덱스 추가 완료' AS info;
    END IF;

    -- ============================================================
    -- 4. is_accurate → outcome 백필 (outcome IS NULL 행에만)
    --    HIT: is_accurate = TRUE
    --    MISS: is_accurate = FALSE
    --    NEUTRAL: 명시 분류 불가 — is_accurate NULL 인 행은 INSUFFICIENT_DATA 로 간주
    -- ============================================================
    UPDATE signal_accuracy_checks
    SET outcome = CASE
        WHEN is_accurate = TRUE  THEN 'HIT'
        WHEN is_accurate = FALSE THEN 'MISS'
        ELSE 'INSUFFICIENT_DATA'
    END
    WHERE outcome IS NULL;

END;

CALL apply_v26_migration();
DROP PROCEDURE IF EXISTS apply_v26_migration;
