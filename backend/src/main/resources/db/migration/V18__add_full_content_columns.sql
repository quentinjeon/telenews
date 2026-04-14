-- V18: 뉴스 콘텐츠 전문 수집 고도화
-- articles 테이블에 RSS 원본 요약 / 전문 / 출처 구분 컬럼 추가
-- channel_scrape_configs 테이블 신설 (소스별 스크래핑 셀렉터 관리)

-- ─────────────────────────────────────────────────────────────────
-- 1. articles 테이블 컬럼 추가
-- ─────────────────────────────────────────────────────────────────

ALTER TABLE articles
    ADD COLUMN rss_description TEXT NULL COMMENT 'RSS 피드 원본 description/요약 (변경 불가 원본)'
        AFTER original_content,
    ADD COLUMN full_content LONGTEXT NULL COMMENT '전문 수집 결과 (content:encoded 또는 웹 스크래핑)'
        AFTER rss_description,
    ADD COLUMN content_source VARCHAR(30) NOT NULL DEFAULT 'LEGACY'
        COMMENT 'RSS_FEED|CONTENT_ENCODED|WEB_SCRAPED|PAYWALL|SCRAPE_FAILED|LEGACY'
        AFTER full_content,
    ADD COLUMN content_length INT NOT NULL DEFAULT 0
        COMMENT 'original_content 글자 수 (품질 모니터링 지표)'
        AFTER content_source;

-- 인덱스
CREATE INDEX idx_articles_content_source ON articles (content_source);
CREATE INDEX idx_articles_source_status ON articles (source_type, status);

-- 기존 데이터 마이그레이션: NEWS_OUTLET 기사는 rss_description에 original_content 복사
UPDATE articles
SET rss_description = original_content,
    content_source  = 'LEGACY',
    content_length  = CHAR_LENGTH(original_content)
WHERE source_type = 'NEWS_OUTLET';

-- ─────────────────────────────────────────────────────────────────
-- 2. channel_scrape_configs 테이블 신설
-- ─────────────────────────────────────────────────────────────────

CREATE TABLE channel_scrape_configs
(
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    channel_id          BIGINT         NOT NULL COMMENT 'channels.id FK',
    content_selector    VARCHAR(500)   NULL COMMENT '본문 추출 CSS 셀렉터 (예: article.article-body p)',
    exclude_selectors   VARCHAR(1000)  NULL COMMENT '제외 CSS 셀렉터 (콤마 구분: .ad,.sidebar)',
    requires_js         BOOLEAN        NOT NULL DEFAULT FALSE COMMENT 'JavaScript 렌더링 필요 여부',
    is_paywall          BOOLEAN        NOT NULL DEFAULT FALSE COMMENT '유료 구독 필요 여부',
    scrape_success_rate DECIMAL(5, 2)  NULL COMMENT '최근 30일 스크래핑 성공률 (자동 갱신)',
    last_tested_at      TIMESTAMP      NULL COMMENT '마지막 테스트 실행 시각',
    created_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_csc_channel FOREIGN KEY (channel_id) REFERENCES channels (id) ON DELETE CASCADE,
    CONSTRAINT uq_csc_channel UNIQUE (channel_id)
);

CREATE INDEX idx_csc_channel ON channel_scrape_configs (channel_id);

-- 알려진 paywall 소스 초기 데이터 (Bloomberg 계열)
INSERT INTO channel_scrape_configs (channel_id, is_paywall, scrape_success_rate)
SELECT id, TRUE, 0.00
FROM channels
WHERE rss_url LIKE '%bloomberg.com%'
   OR rss_url LIKE '%ft.com%'
   OR rss_url LIKE '%wsj.com%';
