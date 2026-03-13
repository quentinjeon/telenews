-- V1__init_schema.sql
-- TeleNews 초기 스키마 생성

-- 1. 채널 테이블
CREATE TABLE channels (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    telegram_id  VARCHAR(100) NOT NULL UNIQUE,
    name         VARCHAR(255) NOT NULL,
    username     VARCHAR(100),
    description  TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    scrape_interval_seconds INT NOT NULL DEFAULT 300,
    last_scraped_at TIMESTAMP NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_channels_status (status),
    INDEX idx_channels_telegram_id (telegram_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. 원본 메시지 테이블
CREATE TABLE raw_messages (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    channel_id           BIGINT NOT NULL,
    telegram_message_id  BIGINT NOT NULL,
    content              LONGTEXT NOT NULL,
    media_url            VARCHAR(500),
    sent_at              TIMESTAMP NOT NULL,
    processed            BOOLEAN NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_raw_messages_channel FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE,
    UNIQUE KEY uk_channel_message (channel_id, telegram_message_id),
    INDEX idx_raw_messages_processed (processed),
    INDEX idx_raw_messages_channel_id (channel_id),
    INDEX idx_raw_messages_sent_at (sent_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. 뉴스 아티클 테이블
CREATE TABLE articles (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    raw_message_id    BIGINT NOT NULL,
    channel_id        BIGINT NOT NULL,
    title             VARCHAR(500) NOT NULL,
    summary           TEXT NOT NULL,
    original_content  LONGTEXT NOT NULL,
    keywords          JSON,
    category          VARCHAR(30) NOT NULL DEFAULT 'OTHERS',
    importance_score  DOUBLE NOT NULL DEFAULT 0.0,
    sentiment         VARCHAR(20) NOT NULL DEFAULT 'NEUTRAL',
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    published_at      TIMESTAMP NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_articles_raw_message FOREIGN KEY (raw_message_id) REFERENCES raw_messages(id),
    CONSTRAINT fk_articles_channel FOREIGN KEY (channel_id) REFERENCES channels(id),
    UNIQUE KEY uk_articles_raw_message (raw_message_id),
    INDEX idx_articles_status (status),
    INDEX idx_articles_category (category),
    INDEX idx_articles_published_at (published_at),
    INDEX idx_articles_importance (importance_score),
    INDEX idx_articles_channel_id (channel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
