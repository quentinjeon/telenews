-- V12: disclosure_details impact 컬럼 추가 + research_details 테이블 생성
-- H5: 공시 영향도/방향성 필드
-- H6: 증권사 리서치 상세 정보 테이블

-- ============================================================
-- 1. disclosure_details 테이블 확장 (impact_level, impact_direction)
-- ============================================================
CREATE PROCEDURE apply_v12_migration()
BEGIN
    -- 1-1. impact_level 컬럼 추가 (HIGH / MEDIUM / LOW)
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'disclosure_details' AND COLUMN_NAME = 'impact_level'
    ) THEN
        ALTER TABLE disclosure_details
            ADD COLUMN impact_level VARCHAR(20) NULL COMMENT '공시 영향도 (HIGH/MEDIUM/LOW)' AFTER stock_name;
    END IF;

    -- 1-2. impact_direction 컬럼 추가 (POSITIVE / NEGATIVE / NEUTRAL)
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'disclosure_details' AND COLUMN_NAME = 'impact_direction'
    ) THEN
        ALTER TABLE disclosure_details
            ADD COLUMN impact_direction VARCHAR(20) NULL COMMENT '공시 영향 방향성 (POSITIVE/NEGATIVE/NEUTRAL)' AFTER impact_level;
    END IF;

END;

-- ============================================================
-- 2. research_details 테이블 (증권사 리서치 상세 — articles 1:1)
-- ============================================================
CREATE TABLE IF NOT EXISTS research_details (
    article_id          BIGINT PRIMARY KEY COMMENT 'articles.id FK (1:1)',
    securities_firm     VARCHAR(100) NULL COMMENT '증권사명',
    analyst_name        VARCHAR(100) NULL COMMENT '애널리스트명',
    target_price        BIGINT NULL COMMENT '목표가 (원)',
    investment_opinion  VARCHAR(20) NULL COMMENT '투자의견 (BUY/SELL/HOLD/NEUTRAL)',
    report_date         DATE NULL COMMENT '리포트 발행일',
    stock_code          VARCHAR(20) NULL COMMENT '대상 종목코드',
    stock_name          VARCHAR(100) NULL COMMENT '대상 종목명',
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_research_details_article FOREIGN KEY (article_id)
        REFERENCES articles(id) ON DELETE CASCADE,
    INDEX idx_research_securities_firm (securities_firm),
    INDEX idx_research_stock_code (stock_code),
    INDEX idx_research_opinion (investment_opinion),
    INDEX idx_research_report_date (report_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 프로시저 실행 및 정리
-- ============================================================
CALL apply_v12_migration();
DROP PROCEDURE IF EXISTS apply_v12_migration;
