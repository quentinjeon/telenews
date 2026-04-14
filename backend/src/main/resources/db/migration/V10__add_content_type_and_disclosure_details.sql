-- V10__add_content_type_and_disclosure_details.sql
-- Phase 3: 통합 콘텐츠 모델 (content_type) + 공시 상세 테이블 + 종목 확장
-- NOTE: 이 마이그레이션은 멱등성(idempotent)을 보장합니다.

-- ============================================================
-- 멱등 DDL을 위한 저장 프로시저
-- ============================================================
CREATE PROCEDURE apply_v10_migration()
BEGIN

    -- ============================================================
    -- 1. articles 테이블 확장 (통합 콘텐츠 모델)
    -- ============================================================

    -- 1-1. content_type 컬럼 추가 (NEWS / DISCLOSURE / RESEARCH)
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND COLUMN_NAME = 'content_type'
    ) THEN
        ALTER TABLE articles ADD COLUMN content_type VARCHAR(20) NOT NULL DEFAULT 'NEWS' AFTER source_type;
    END IF;

    -- 1-2. content_hash 컬럼 추가 (SHA-256 중복 방지)
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND COLUMN_NAME = 'content_hash'
    ) THEN
        ALTER TABLE articles ADD COLUMN content_hash VARCHAR(64) NULL AFTER content_type;
    END IF;

    -- 1-3. 인덱스 추가
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND INDEX_NAME = 'idx_articles_content_type'
    ) THEN
        ALTER TABLE articles ADD INDEX idx_articles_content_type (content_type);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND INDEX_NAME = 'idx_articles_content_hash'
    ) THEN
        ALTER TABLE articles ADD INDEX idx_articles_content_hash (content_hash);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND INDEX_NAME = 'idx_articles_content_type_status'
    ) THEN
        ALTER TABLE articles ADD INDEX idx_articles_content_type_status (content_type, status);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'articles' AND INDEX_NAME = 'idx_articles_content_type_category'
    ) THEN
        ALTER TABLE articles ADD INDEX idx_articles_content_type_category (content_type, category);
    END IF;

    -- ============================================================
    -- 4. stocks 테이블 확장 (DART 연동용)
    -- ============================================================
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'stocks' AND COLUMN_NAME = 'dart_corp_code'
    ) THEN
        ALTER TABLE stocks ADD COLUMN dart_corp_code VARCHAR(8) NULL COMMENT 'DART 고유번호' AFTER code;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'stocks' AND INDEX_NAME = 'idx_stocks_dart_corp_code'
    ) THEN
        ALTER TABLE stocks ADD INDEX idx_stocks_dart_corp_code (dart_corp_code);
    END IF;

    -- ============================================================
    -- 5. category_rules 테이블 확장 (content_type 필터)
    -- ============================================================
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'category_rules' AND COLUMN_NAME = 'content_type'
    ) THEN
        ALTER TABLE category_rules
            ADD COLUMN content_type VARCHAR(20) NOT NULL DEFAULT 'ALL'
            COMMENT '적용 대상 콘텐츠 유형 (ALL / NEWS / DISCLOSURE / RESEARCH)'
            AFTER is_active;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'category_rules' AND INDEX_NAME = 'idx_category_rules_content_type'
    ) THEN
        ALTER TABLE category_rules ADD INDEX idx_category_rules_content_type (content_type);
    END IF;

END;

-- ============================================================
-- 3. disclosure_details 테이블 (공시 상세 — articles 1:1)
-- ============================================================
CREATE TABLE IF NOT EXISTS disclosure_details (
    article_id        BIGINT PRIMARY KEY COMMENT 'articles.id FK (1:1)',
    dart_rcept_no     VARCHAR(20) NULL COMMENT 'DART 접수번호',
    dart_corp_code    VARCHAR(8) NULL COMMENT 'DART 고유번호',
    disclosure_type   VARCHAR(50) NULL COMMENT '공시 유형 (유상증자, 합병 등)',
    filing_date       DATE NULL COMMENT '공시 접수일',
    reporter_name     VARCHAR(100) NULL COMMENT '공시 제출인',
    stock_code        VARCHAR(20) NULL COMMENT '종목코드',
    stock_name        VARCHAR(100) NULL COMMENT '종목명',
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_disclosure_details_article FOREIGN KEY (article_id)
        REFERENCES articles(id) ON DELETE CASCADE,
    INDEX idx_disclosure_dart_rcept_no (dart_rcept_no),
    INDEX idx_disclosure_stock_code (stock_code),
    INDEX idx_disclosure_filing_date (filing_date),
    INDEX idx_disclosure_type (disclosure_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 프로시저 실행 및 정리
-- ============================================================
CALL apply_v10_migration();
DROP PROCEDURE IF EXISTS apply_v10_migration;
