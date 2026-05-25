-- ============================================================
-- V48: 기사별 저작권 처리 감사 로그
-- ============================================================
-- 어떤 기사가 어떤 정책으로 처리됐는지 1:1로 기록한다.
-- 사후에 법무·큐레이터가 "이 기사 본문이 왜 마스킹됐는가" /
-- "왜 AI 입력이 차단됐는가"를 추적할 수 있다.
-- ============================================================

CREATE TABLE article_copyright_audit (
    id                       BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    article_id               BIGINT      NOT NULL,
    channel_id               BIGINT      NOT NULL,

    -- 수집 시점의 정책 스냅샷
    policy_tier              VARCHAR(20) NOT NULL,
    allow_ai_input           BOOLEAN     NOT NULL,
    max_quote_chars          INT         NOT NULL,

    -- 결정 결과
    content_storage_decision VARCHAR(20) NOT NULL,  -- FULL / QUOTE / HEADLINE / NONE
    image_storage_decision   VARCHAR(20) NOT NULL,  -- STORED / SKIPPED / BLOCKED_BY_MARKER
    downgraded_from          VARCHAR(20) NULL,      -- 마커 감지로 강등됐다면 원래 tier
    downgrade_reason         TEXT        NULL,

    -- 보존
    retention_expires_at     TIMESTAMP   NULL,

    created_at               TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uq_audit_article (article_id),
    CONSTRAINT fk_audit_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    CONSTRAINT fk_audit_channel FOREIGN KEY (channel_id) REFERENCES channels(id)
);

CREATE INDEX idx_audit_channel ON article_copyright_audit (channel_id);
CREATE INDEX idx_audit_tier ON article_copyright_audit (policy_tier);
CREATE INDEX idx_audit_retention ON article_copyright_audit (retention_expires_at);
