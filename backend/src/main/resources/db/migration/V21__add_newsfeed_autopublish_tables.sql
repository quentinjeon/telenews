-- V21: 뉴스피드 자동 발행 + 열람 히스토리 시스템
-- PRD: newsfeed-auto-publish-prd.md v1.1.0

-- 1. articles 테이블 확장
ALTER TABLE articles
    ADD COLUMN view_count INT NOT NULL DEFAULT 0 COMMENT '총 조회수',
    ADD COLUMN published_by VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT 'AUTO, SEMI_AUTO, MANUAL',
    ADD COLUMN feed_score DOUBLE NOT NULL DEFAULT 0.0 COMMENT '피드 노출 점수 (랭킹용)';

ALTER TABLE articles ADD INDEX idx_articles_view_count (view_count);
ALTER TABLE articles ADD INDEX idx_articles_feed_score (feed_score);
ALTER TABLE articles ADD INDEX idx_articles_published_by (published_by);

-- 2. 열람 히스토리 테이블
CREATE TABLE IF NOT EXISTS article_view_history (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id      BIGINT NOT NULL,
    viewer_id       VARCHAR(100) NOT NULL COMMENT '사용자 식별자 (로그인: userId, 비로그인: sessionId)',
    viewer_type     VARCHAR(20) NOT NULL DEFAULT 'ANONYMOUS' COMMENT 'ADMIN, USER, ANONYMOUS',
    view_count      INT NOT NULL DEFAULT 1 COMMENT '동일 사용자 열람 횟수',
    first_viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_viewed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    referrer        VARCHAR(50) NULL COMMENT '유입 경로: FEED, SEARCH, DIRECT, THEME',

    CONSTRAINT fk_view_history_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    UNIQUE KEY uk_article_viewer (article_id, viewer_id),
    INDEX idx_view_history_article (article_id),
    INDEX idx_view_history_viewer (viewer_id),
    INDEX idx_view_history_viewed_at (last_viewed_at)
) COMMENT='기사 열람 히스토리';

-- 3. 자동 발행 규칙 테이블
CREATE TABLE IF NOT EXISTS publish_rules (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL COMMENT '규칙명',
    description     TEXT COMMENT '규칙 설명',
    rule_type       VARCHAR(50) NOT NULL COMMENT 'SOURCE_RELIABILITY, IMPORTANCE_SCORE, SOURCE_TYPE, TITLE_CHECK',
    condition_json  JSON NOT NULL COMMENT '조건 JSON (예: {"operator":">=","value":0.7})',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    priority        INT NOT NULL DEFAULT 0 COMMENT '우선순위 (낮을수록 먼저 평가)',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_publish_rules_active (is_active),
    INDEX idx_publish_rules_priority (priority)
) COMMENT='자동 발행 규칙';

-- 4. 피드 설정 테이블
CREATE TABLE IF NOT EXISTS feed_settings (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key     VARCHAR(100) NOT NULL UNIQUE COMMENT '설정 키',
    setting_value   VARCHAR(500) NOT NULL COMMENT '설정 값',
    description     TEXT COMMENT '설명',
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='피드 설정';

-- 5. 기본 발행 규칙 시드 데이터
INSERT INTO publish_rules (name, description, rule_type, condition_json, is_active, priority) VALUES
    ('소스 신뢰도 기준', '소스 신뢰도 점수가 0.7 이상인 뉴스 자동 발행', 'SOURCE_RELIABILITY', '{"operator":">=","value":0.7}', TRUE, 1),
    ('중요도 기준', 'AI 중요도 점수가 0.4 이상인 뉴스 자동 발행', 'IMPORTANCE_SCORE', '{"operator":">=","value":0.4}', TRUE, 2),
    ('RSS 소스 타입', 'RSS 언론사 뉴스는 이미 편집된 콘텐츠이므로 자동 발행', 'SOURCE_TYPE', '{"sourceType":"NEWS_OUTLET"}', TRUE, 3),
    ('제목 길이 기준', '제목이 10자 이상인 뉴스만 발행', 'TITLE_CHECK', '{"operator":">=","minLength":10}', TRUE, 4);

-- 6. 기본 피드 설정 시드 데이터
INSERT INTO feed_settings (setting_key, setting_value, description) VALUES
    ('AUTO_PUBLISH_ENABLED', 'true', '자동 발행 기능 활성화 여부'),
    ('AUTO_PUBLISH_MODE', 'AUTO', '발행 모드: AUTO, SEMI_AUTO, MANUAL'),
    ('AUTO_PUBLISH_MIN_IMPORTANCE', '0.0', '자동 발행 최소 중요도 점수 (NEWS_OUTLET는 무시)'),
    ('AUTO_PUBLISH_BATCH_SIZE', '50', '한 번에 자동 발행할 최대 건수'),
    ('FEED_RANK_IMPORTANCE_WEIGHT', '0.4', '랭킹 점수 — 중요도 가중치'),
    ('FEED_RANK_RECENCY_WEIGHT', '0.3', '랭킹 점수 — 최신성 가중치'),
    ('FEED_RANK_VIEW_WEIGHT', '0.2', '랭킹 점수 — 조회수 가중치'),
    ('FEED_RANK_SOURCE_WEIGHT', '0.1', '랭킹 점수 — 소스 신뢰도 가중치'),
    ('VIEW_HISTORY_RETENTION_DAYS', '90', '열람 히스토리 보존 기간 (일)');
