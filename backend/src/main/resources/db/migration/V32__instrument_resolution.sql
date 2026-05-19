-- V31__instrument_resolution.sql
-- Instrument Resolution Phase IR-1: article_stock_tags 확장 + cluster_instrument_links + resolution logs
-- PRD: Docs/prd/20260519-instrument-resolution-prd.md

-- =============================================================================
-- 1. article_stock_tags 확장 — match_method, confidence, updated_at
-- =============================================================================

ALTER TABLE article_stock_tags
    ADD COLUMN match_method VARCHAR(30) NOT NULL DEFAULT 'AI_EXTRACT'
        COMMENT 'DART_CODE | DART_CORP_NAME | AI_EXTRACT | KEYWORD | ADMIN_MANUAL'
        AFTER tagged_by,
    ADD COLUMN confidence DOUBLE NOT NULL DEFAULT 0.5
        COMMENT '매칭 신뢰도 0.0~1.0'
        AFTER match_method,
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP
        AFTER created_at;

-- 기존 DART 태그 백필 — relevance=1.0, confidence=1.0, match_method=DART_CODE
UPDATE article_stock_tags ast
INNER JOIN articles a ON a.id = ast.article_id
SET ast.match_method = 'DART_CODE',
    ast.confidence = 1.0,
    ast.relevance = 1.0
WHERE a.content_type = 'DISCLOSURE' AND a.source_type = 'DART';

CREATE INDEX idx_ast_stock_confidence ON article_stock_tags (stock_id, confidence);
CREATE INDEX idx_ast_article ON article_stock_tags (article_id);


-- =============================================================================
-- 2. cluster_instrument_links — 클러스터-종목 집계 링크
-- =============================================================================

CREATE TABLE cluster_instrument_links (
    cluster_id          BIGINT      NOT NULL,
    stock_id            BIGINT      NOT NULL,
    relevance_score     DOUBLE      NOT NULL COMMENT '0~1 normalized',
    raw_score           DOUBLE      NOT NULL COMMENT '집계 전 점수',
    article_count       INT         NOT NULL DEFAULT 0 COMMENT '기여 기사 수',
    top_similarity      DOUBLE      NULL     COMMENT '최고 멤버 유사도',
    match_method        VARCHAR(30) NOT NULL DEFAULT 'CLUSTER_AGGREGATE',
    computed_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (cluster_id, stock_id),
    CONSTRAINT fk_cil_cluster FOREIGN KEY (cluster_id) REFERENCES article_clusters(id) ON DELETE CASCADE,
    CONSTRAINT fk_cil_stock   FOREIGN KEY (stock_id)   REFERENCES stocks(id)           ON DELETE CASCADE,
    INDEX idx_cil_stock_score   (stock_id,   relevance_score DESC),
    INDEX idx_cil_cluster_score (cluster_id, relevance_score DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='클러스터-종목 집계 링크 (IR Lane D)';


-- =============================================================================
-- 3. instrument_resolution_logs — 디버그·품질 추적 (append-only)
-- =============================================================================

CREATE TABLE instrument_resolution_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id      BIGINT       NULL,
    cluster_id      BIGINT       NULL,
    stock_code      VARCHAR(20)  NULL,
    lane            VARCHAR(20)  NOT NULL COMMENT 'DART | NEWS | TELEGRAM | CLUSTER',
    outcome         VARCHAR(20)  NOT NULL COMMENT 'SUCCESS | SKIPPED | FAILED',
    match_method    VARCHAR(30)  NULL,
    confidence      DOUBLE       NULL,
    message         VARCHAR(500) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_irl_article (article_id),
    INDEX idx_irl_cluster (cluster_id),
    INDEX idx_irl_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Instrument Resolution 처리 로그 (IR-F20 대시보드용)';
