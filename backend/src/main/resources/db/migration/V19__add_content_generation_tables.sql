-- V19: AI 콘텐츠 생성 시스템 테이블 추가
-- content_generation_jobs, content_job_sources, generated_contents

CREATE TABLE content_generation_jobs (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,

    title               VARCHAR(200) NOT NULL COMMENT '작업 제목 (관리자 식별용)',
    output_format       VARCHAR(30)  NOT NULL COMMENT 'TWITTER / BLOG / NEWSLETTER / REPORT',
    selection_mode      VARCHAR(30)  NOT NULL COMMENT 'MANUAL / LATEST_N / CLUSTERED',

    filter_content_type VARCHAR(20)  NULL     COMMENT 'NEWS / DISCLOSURE / RESEARCH / null(ALL)',
    filter_category     VARCHAR(30)  NULL     COMMENT '카테고리 필터 (null=전체)',
    filter_min_score    DECIMAL(3,2) NULL     DEFAULT 0.50 COMMENT '최소 중요도 점수',
    filter_hours_ago    INT          NULL     DEFAULT 24   COMMENT '최근 N시간 이내',
    filter_n            INT          NULL     DEFAULT 5    COMMENT '선택 개수 (LATEST_N 모드)',

    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                        COMMENT 'PENDING / REFINING / GENERATING / COMPLETED / FAILED',

    refined_context     JSON         NULL     COMMENT '정제된 핵심 인사이트 (Layer 1 출력)',

    error_message       TEXT         NULL     COMMENT '실패 시 오류 메시지',
    retry_count         INT          NOT NULL DEFAULT 0,

    created_by          BIGINT       NOT NULL COMMENT 'users.id FK',

    deleted_at          DATETIME     NULL     COMMENT 'Soft delete 타임스탬프 (null=유효)',

    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_cgj_users FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_cgj_status        (status),
    INDEX idx_cgj_output_format (output_format),
    INDEX idx_cgj_created_by    (created_by),
    INDEX idx_cgj_created_at    (created_at),
    INDEX idx_cgj_deleted_at    (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE content_job_sources (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id      BIGINT NOT NULL COMMENT 'content_generation_jobs.id FK',
    article_id  BIGINT NOT NULL COMMENT 'articles.id FK',

    article_title        VARCHAR(500) NOT NULL COMMENT '선택 당시 기사 제목',
    article_summary      TEXT         NOT NULL COMMENT '선택 당시 AI 요약',
    article_content_type VARCHAR(20)  NOT NULL COMMENT '선택 당시 content_type',
    article_category     VARCHAR(30)  NOT NULL COMMENT '선택 당시 category',
    article_importance   DECIMAL(3,2) NOT NULL COMMENT '선택 당시 중요도 점수',
    article_sentiment    VARCHAR(20)  NOT NULL COMMENT '선택 당시 sentiment',
    article_published_at DATETIME     NULL     COMMENT '선택 당시 발행일',

    priority_rank        INT          NOT NULL DEFAULT 1 COMMENT '소스 우선순위 (1=가장 중요)',
    cluster_id           VARCHAR(36)  NULL     COMMENT '클러스터 ID (CLUSTERED 모드)',

    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_cjs_job     FOREIGN KEY (job_id)     REFERENCES content_generation_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_cjs_article FOREIGN KEY (article_id) REFERENCES articles(id),
    UNIQUE KEY uk_cjs_job_article (job_id, article_id),
    INDEX idx_cjs_job_id   (job_id),
    INDEX idx_cjs_article_id (article_id),
    INDEX idx_cjs_priority (job_id, priority_rank)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE generated_contents (
    id              BIGINT      AUTO_INCREMENT PRIMARY KEY,
    job_id          BIGINT      NOT NULL COMMENT 'content_generation_jobs.id FK',

    output_format   VARCHAR(30) NOT NULL COMMENT 'TWITTER / BLOG / NEWSLETTER / REPORT',

    content_body    LONGTEXT    NOT NULL COMMENT '생성된 콘텐츠 본문',
    content_meta    JSON        NULL     COMMENT '포맷별 메타 (트위터: tweet_count 등, 블로그: seo_keywords 등)',

    quality_score   DECIMAL(3,2) NULL    COMMENT '품질 점수 (0.0~1.0, AI 자체 평가)',

    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                    COMMENT 'DRAFT / APPROVED / PUBLISHED / REJECTED',
    approved_by     BIGINT      NULL     COMMENT '승인자 users.id',
    approved_at     DATETIME    NULL,
    rejection_reason TEXT       NULL     COMMENT '반려 사유',

    edited_body     LONGTEXT    NULL     COMMENT '관리자 수정 본문 (null이면 content_body 사용)',
    is_edited       BOOLEAN     NOT NULL DEFAULT FALSE,

    deleted_at      DATETIME    NULL     COMMENT 'Soft delete 타임스탬프 (null=유효)',

    created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_gc_job         FOREIGN KEY (job_id)      REFERENCES content_generation_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_gc_approved_by FOREIGN KEY (approved_by) REFERENCES users(id),
    INDEX idx_gc_job_id      (job_id),
    INDEX idx_gc_status      (status),
    INDEX idx_gc_output_format (output_format),
    INDEX idx_gc_created_at  (created_at),
    INDEX idx_gc_deleted_at  (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
