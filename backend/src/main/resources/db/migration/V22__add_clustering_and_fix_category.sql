-- V22: 뉴스/공시 클러스터링 시스템 + article.category 백필 + 신규 분류 카테고리
-- PRD: 20260517-news-clustering-curation-prd.md v1.0.0

-- ============================================================
-- 1. article_embeddings 테이블 — 기사별 임베딩 벡터 저장
-- ============================================================
CREATE TABLE article_embeddings (
    article_id    BIGINT PRIMARY KEY,
    embedding     LONGTEXT NOT NULL COMMENT 'JSON array float[dimensions]',
    model         VARCHAR(50) NOT NULL COMMENT 'bge-m3, text-embedding-3-small 등',
    dimensions    INT NOT NULL COMMENT '벡터 차원 (1024)',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_emb_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    INDEX idx_emb_model (model),
    INDEX idx_emb_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='기사 임베딩 벡터 저장 (Ollama bge-m3 1024차원)';

-- ============================================================
-- 2. article_clusters 테이블 — 클러스터 마스터
-- ============================================================
CREATE TABLE article_clusters (
    id                        BIGINT AUTO_INCREMENT PRIMARY KEY,
    representative_article_id BIGINT NOT NULL COMMENT '대표 기사 ID',
    content_type              VARCHAR(20) NOT NULL COMMENT 'NEWS | DISCLOSURE',
    category                  VARCHAR(30) NOT NULL DEFAULT 'OTHERS',
    label                     VARCHAR(500) NULL COMMENT '클러스터 대표 제목',
    centroid                  LONGTEXT NOT NULL COMMENT 'JSON array float[dimensions]',
    dimensions                INT NOT NULL DEFAULT 1024,
    member_count              INT NOT NULL DEFAULT 1,
    source_count              INT NOT NULL DEFAULT 1 COMMENT '유니크 매체 수',
    avg_importance            DOUBLE NOT NULL DEFAULT 0.0,
    has_trusted_source        BOOLEAN NOT NULL DEFAULT FALSE,
    status                    VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW'
                              COMMENT 'PENDING_REVIEW | AUTO_PUBLISHED | PUBLISHED | REJECTED | ARCHIVED',
    review_note               TEXT NULL,
    reviewed_by               VARCHAR(100) NULL,
    reviewed_at               TIMESTAMP NULL,
    first_seen_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_updated_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    published_at              TIMESTAMP NULL,

    CONSTRAINT fk_cluster_rep FOREIGN KEY (representative_article_id) REFERENCES articles(id),
    INDEX idx_cluster_status (status),
    INDEX idx_cluster_category (category),
    INDEX idx_cluster_first_seen (first_seen_at),
    INDEX idx_cluster_content_type (content_type),
    INDEX idx_cluster_last_updated (last_updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='뉴스/공시 클러스터 마스터';

-- ============================================================
-- 3. article_cluster_members 테이블 — 클러스터-기사 매핑
-- ============================================================
CREATE TABLE article_cluster_members (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    cluster_id        BIGINT NOT NULL,
    article_id        BIGINT NOT NULL,
    similarity        DOUBLE NOT NULL COMMENT 'centroid와의 코사인 유사도 (0.0~1.0)',
    is_representative BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_member_cluster FOREIGN KEY (cluster_id) REFERENCES article_clusters(id) ON DELETE CASCADE,
    CONSTRAINT fk_member_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    UNIQUE KEY uk_cluster_article (cluster_id, article_id),
    INDEX idx_member_article (article_id),
    INDEX idx_member_similarity (similarity),
    INDEX idx_member_joined_at (joined_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='클러스터-기사 멤버십';

-- ============================================================
-- 4. disclosure_summaries 테이블 — 공시 1줄 요약 (클러스터링용)
-- ============================================================
CREATE TABLE disclosure_summaries (
    article_id    BIGINT PRIMARY KEY,
    one_line      VARCHAR(500) NOT NULL COMMENT 'GPT-4o-mini 1문장 요약',
    model         VARCHAR(50) NOT NULL DEFAULT 'gpt-4o-mini',
    generated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_disc_sum_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='공시 원문 1줄 요약 (클러스터링용)';

-- ============================================================
-- 5. articles 테이블 확장 — cluster_id + embedding_status
-- ============================================================
ALTER TABLE articles
    ADD COLUMN cluster_id BIGINT NULL COMMENT '소속 클러스터 ID' AFTER feed_score,
    ADD COLUMN embedding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        COMMENT 'PENDING | COMPLETED | FAILED' AFTER cluster_id;

ALTER TABLE articles
    ADD INDEX idx_articles_cluster (cluster_id),
    ADD INDEX idx_articles_embedding_status (embedding_status);

ALTER TABLE articles
    ADD CONSTRAINT fk_articles_cluster FOREIGN KEY (cluster_id) REFERENCES article_clusters(id) ON DELETE SET NULL;

-- ============================================================
-- 6. 신규 테마 추가 (스포츠 / 연예 / 사회)
-- ============================================================
INSERT INTO themes (name, slug, description, color, icon, display_order, is_active) VALUES
    ('스포츠', 'sports', '야구·축구·올림픽 등 스포츠 뉴스', '#0EA5E9', 'Trophy', 13, TRUE),
    ('연예', 'entertainment', '배우·가수·방송 등 연예 뉴스', '#F97316', 'Music', 14, TRUE),
    ('사회', 'society', '사건·사고·지역 등 사회 뉴스', '#64748B', 'Users', 15, TRUE);

-- ============================================================
-- 7. 신규 분류 규칙 시드 (SPORTS / ENTERTAINMENT / SOCIETY)
-- ============================================================

-- 스포츠 키워드 규칙 (제목 우선, priority 6)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '스포츠 제목 키워드 분류',
       '제목에 스포츠 관련 키워드가 포함된 기사를 스포츠 테마로 분류 (자동 발행 화이트리스트 제외)',
       'KEYWORD', t.id, 6,
       '{"keywords":["KBO","MLB","NBA","올림픽","월드컵","[포토]","[사진]","감독","우승","메달","홈런","골인","승리","패배","경기","스포츠","구단","리그","축구","야구","농구","배구","골프","테니스","마라톤"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'sports';

-- 스포츠 본문 키워드 규칙 (priority 25)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '스포츠 본문 키워드 분류',
       '본문에 스포츠 용어가 포함된 기사를 스포츠 테마로 보조 분류',
       'KEYWORD', t.id, 25,
       '{"keywords":["선수","감독","구단","리그","경기","우승","점수","골","홈런","득점","올스타","챔피언","코치","훈련"],"matchField":"CONTENT_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'sports';

-- 연예 키워드 규칙 (제목 우선)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '연예 제목 키워드 분류',
       '제목에 연예/엔터테인먼트 키워드가 포함된 기사를 연예 테마로 분류',
       'KEYWORD', t.id, 6,
       '{"keywords":["배우","가수","아이돌","드라마","영화","방송","예능","콘서트","데뷔","OST","K-POP","열애","결혼","이혼","뮤직비디오","앨범","팬미팅","컴백","활동중단","소속사"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'entertainment';

-- 사회 키워드 규칙 (priority 9, 다른 카테고리 매칭 우선)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '사회 제목 키워드 분류',
       '제목에 사회/사건사고 키워드가 포함된 기사를 사회 테마로 분류',
       'KEYWORD', t.id, 9,
       '{"keywords":["사고","실종","화재","살인","범죄","검찰","경찰","구속","폭행","음주운전","마약","도주","체포","피해","사망자","부상자","수사","압수수색","현장","제보","수배","목격","폭염","한파","폭우","태풍","장마"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'society';

-- ============================================================
-- 8. 외환(FOREX) 분류 규칙 강화
--   - 기존: FOREX 키워드 규칙 없음 (article.category에만 정의되어 사용 불가)
--   - 신규: 경제 테마 하위에 외환 키워드 규칙 추가 (priority 7)
-- ============================================================
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '외환 키워드 분류',
       '환율·달러·엔화 등 외환 관련 키워드를 경제 테마로 분류 (FOREX 카테고리)',
       'KEYWORD', t.id, 7,
       '{"keywords":["환율","원달러","원/달러","원엔","엔화","위안화","유로화","파운드","외환시장","외환보유액","FX","환차익","환차손"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'economy';

-- ============================================================
-- 9. 분류 규칙 강화 — 정치 키워드를 더 명확히
--    기존 priority 20 → 18로 조정 + AND 모드 추가 규칙
-- ============================================================
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '정치 제목 키워드 분류',
       '제목에 정치 핵심 용어가 포함된 기사를 정치 테마로 분류',
       'KEYWORD', t.id, 13,
       '{"keywords":["대통령","국회","총리","법안","장관","청문회","여당","야당","민주당","국민의힘","선거","공천","개각","청와대","대선","총선"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'politics';

-- ============================================================
-- 10. articles.category 백필 — article_themes 기반 재계산
--     - 매칭 테마 중 최저 priority(가장 우선)의 규칙이 적용된 테마 slug 사용
--     - 기존 OTHERS 상태인 기사만 대상으로 안전하게 업데이트
-- ============================================================
UPDATE articles a
INNER JOIN (
    SELECT
        at.article_id,
        t.slug AS theme_slug,
        ROW_NUMBER() OVER (
            PARTITION BY at.article_id
            ORDER BY COALESCE(cr.priority, 999) ASC, t.display_order ASC, t.id ASC
        ) AS rn
    FROM article_themes at
    INNER JOIN themes t ON t.id = at.theme_id
    LEFT JOIN category_rules cr ON cr.id = at.rule_id
) ranked ON ranked.article_id = a.id AND ranked.rn = 1
SET a.category = CASE ranked.theme_slug
    WHEN 'economy'        THEN 'ECONOMY'
    WHEN 'stock'          THEN 'STOCK'
    WHEN 'crypto'         THEN 'CRYPTO'
    WHEN 'real-estate'    THEN 'REAL_ESTATE'
    WHEN 'tech'           THEN 'TECH'
    WHEN 'semiconductor'  THEN 'TECH'
    WHEN 'ai'             THEN 'TECH'
    WHEN 'startup'        THEN 'STARTUP'
    WHEN 'politics'       THEN 'POLITICS'
    WHEN 'global'         THEN 'GLOBAL'
    WHEN 'sports'         THEN 'SPORTS'
    WHEN 'entertainment'  THEN 'ENTERTAINMENT'
    WHEN 'society'        THEN 'SOCIETY'
    WHEN 'energy'         THEN 'OTHERS'
    WHEN 'bio-health'     THEN 'OTHERS'
    ELSE a.category
END
WHERE a.category = 'OTHERS';
