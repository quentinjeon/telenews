-- V2__extend_schema_for_curation.sql
-- 큐레이션 워크플로우 + 멀티소스 + 종목 태깅 스키마 확장

-- ============================================================
-- 1. channels 테이블 확장 (멀티소스 지원)
-- ============================================================
ALTER TABLE channels
    ADD COLUMN source_type VARCHAR(20) NOT NULL DEFAULT 'TELEGRAM' AFTER status,
    ADD COLUMN rss_url VARCHAR(500) NULL AFTER source_type,
    ADD COLUMN website_url VARCHAR(500) NULL AFTER rss_url,
    ADD COLUMN logo_url VARCHAR(500) NULL AFTER website_url,
    ADD COLUMN reliability_score DOUBLE NOT NULL DEFAULT 0.5 AFTER logo_url;

-- telegram_id를 nullable로 변경 (신문사 소스는 telegram_id 없음)
ALTER TABLE channels MODIFY telegram_id VARCHAR(100) NULL;

-- 소스 타입 인덱스 추가
ALTER TABLE channels ADD INDEX idx_channels_source_type (source_type);

-- ============================================================
-- 2. raw_messages 테이블 확장 (멀티소스 지원)
-- ============================================================
ALTER TABLE raw_messages
    ADD COLUMN source_type VARCHAR(20) NOT NULL DEFAULT 'TELEGRAM' AFTER channel_id,
    ADD COLUMN original_url VARCHAR(500) NULL AFTER media_url,
    ADD COLUMN original_title VARCHAR(500) NULL AFTER original_url,
    ADD COLUMN author VARCHAR(200) NULL AFTER original_title,
    ADD COLUMN thumbnail_url VARCHAR(500) NULL AFTER author,
    ADD COLUMN content_hash VARCHAR(64) NULL AFTER thumbnail_url;

-- telegram_message_id를 nullable로 변경 (RSS 소스는 telegram_message_id 없음)
ALTER TABLE raw_messages MODIFY telegram_message_id BIGINT NULL;

-- content_hash 인덱스 (RSS 중복 체크용)
ALTER TABLE raw_messages ADD INDEX idx_raw_messages_content_hash (content_hash);

-- ============================================================
-- 3. articles 테이블 확장 (큐레이션 워크플로우)
-- ============================================================
ALTER TABLE articles
    ADD COLUMN source_type VARCHAR(20) NOT NULL DEFAULT 'TELEGRAM' AFTER channel_id,
    ADD COLUMN original_url VARCHAR(500) NULL AFTER original_content,
    ADD COLUMN author VARCHAR(200) NULL AFTER original_url,
    ADD COLUMN thumbnail_url VARCHAR(500) NULL AFTER author,
    ADD COLUMN reviewed_by VARCHAR(100) NULL AFTER status,
    ADD COLUMN reviewed_at TIMESTAMP NULL AFTER reviewed_by,
    ADD COLUMN reject_reason TEXT NULL AFTER reviewed_at,
    ADD COLUMN editor_note TEXT NULL AFTER reject_reason;

-- raw_message_id를 nullable로 변경 (RSS 직접 수집 아티클은 raw_message 없을 수 있음)
ALTER TABLE articles MODIFY raw_message_id BIGINT NULL;

-- FK 제약 조건 재생성 (nullable 허용)
ALTER TABLE articles DROP FOREIGN KEY fk_articles_raw_message;
ALTER TABLE articles DROP INDEX uk_articles_raw_message;
ALTER TABLE articles ADD UNIQUE KEY uk_articles_raw_message (raw_message_id);

-- 큐레이션 관련 인덱스
ALTER TABLE articles ADD INDEX idx_articles_source_type (source_type);
ALTER TABLE articles ADD INDEX idx_articles_reviewed_at (reviewed_at);

-- ============================================================
-- 4. stocks 테이블 (종목 마스터)
-- ============================================================
CREATE TABLE stocks (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(20) NOT NULL UNIQUE COMMENT '종목코드 (예: 005930)',
    name          VARCHAR(100) NOT NULL COMMENT '종목명 (예: 삼성전자)',
    market        VARCHAR(20) NOT NULL DEFAULT 'KOSPI' COMMENT 'KOSPI, KOSDAQ, NYSE, NASDAQ',
    sector        VARCHAR(100) NULL COMMENT '업종',
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_stocks_name (name),
    INDEX idx_stocks_market (market),
    INDEX idx_stocks_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 5. article_stock_tags 테이블 (아티클-종목 매핑)
-- ============================================================
CREATE TABLE article_stock_tags (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id    BIGINT NOT NULL,
    stock_id      BIGINT NOT NULL,
    relevance     DOUBLE NOT NULL DEFAULT 0.5 COMMENT '관련도 (0.0~1.0)',
    tagged_by     VARCHAR(20) NOT NULL DEFAULT 'AI' COMMENT 'AI 또는 ADMIN',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_stock_tags_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    CONSTRAINT fk_stock_tags_stock FOREIGN KEY (stock_id) REFERENCES stocks(id) ON DELETE CASCADE,
    UNIQUE KEY uk_article_stock (article_id, stock_id),
    INDEX idx_stock_tags_stock_id (stock_id),
    INDEX idx_stock_tags_relevance (relevance)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
