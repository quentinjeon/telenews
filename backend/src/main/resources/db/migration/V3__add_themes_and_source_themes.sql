-- V3__add_themes_and_source_themes.sql
-- 테마(카테고리) 관리 + 소스-테마 매핑 + 아티클-테마 매핑

-- ============================================================
-- 1. themes 테이블 (관리자가 커스텀 생성 가능한 테마/카테고리)
-- ============================================================
CREATE TABLE themes (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL UNIQUE COMMENT '테마명 (예: 반도체, AI/인공지능)',
    slug          VARCHAR(100) NOT NULL UNIQUE COMMENT 'URL용 슬러그 (예: semiconductor, ai)',
    description   TEXT COMMENT '테마 설명',
    color         VARCHAR(7) NOT NULL DEFAULT '#6B7280' COMMENT '테마 컬러 코드 (Hex)',
    icon          VARCHAR(50) COMMENT '테마 아이콘 (Lucide 아이콘명)',
    display_order INT NOT NULL DEFAULT 0 COMMENT '표시 순서 (낮을수록 우선)',
    is_active     BOOLEAN NOT NULL DEFAULT TRUE COMMENT '활성 여부',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_themes_active (is_active),
    INDEX idx_themes_order (display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. source_themes 테이블 (소스-테마 매핑, 다대다)
-- ============================================================
CREATE TABLE source_themes (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_id     BIGINT NOT NULL,
    theme_id      BIGINT NOT NULL,
    is_primary    BOOLEAN NOT NULL DEFAULT FALSE COMMENT '주요 테마 여부',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_source_themes_source FOREIGN KEY (source_id) REFERENCES channels(id) ON DELETE CASCADE,
    CONSTRAINT fk_source_themes_theme FOREIGN KEY (theme_id) REFERENCES themes(id) ON DELETE CASCADE,
    UNIQUE KEY uk_source_theme (source_id, theme_id),
    INDEX idx_source_themes_theme (theme_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. article_themes 테이블 (아티클-테마 매핑, 다대다)
-- ============================================================
CREATE TABLE article_themes (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id    BIGINT NOT NULL,
    theme_id      BIGINT NOT NULL,
    tagged_by     VARCHAR(20) NOT NULL DEFAULT 'AI' COMMENT 'AI 자동 또는 ADMIN 수동',
    confidence    DOUBLE NOT NULL DEFAULT 0.5 COMMENT 'AI 태깅 시 신뢰도 (0.0~1.0)',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_article_themes_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    CONSTRAINT fk_article_themes_theme FOREIGN KEY (theme_id) REFERENCES themes(id) ON DELETE CASCADE,
    UNIQUE KEY uk_article_theme (article_id, theme_id),
    INDEX idx_article_themes_theme (theme_id),
    INDEX idx_article_themes_article (article_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 4. 기본 테마 데이터 삽입
-- ============================================================
INSERT INTO themes (name, slug, description, color, icon, display_order) VALUES
    ('경제', 'economy', '거시경제, 금리, 환율, 물가 관련 뉴스', '#2563EB', 'TrendingUp', 1),
    ('주식/증권', 'stock', '국내외 주식 시장, 종목 분석, IPO', '#16A34A', 'BarChart3', 2),
    ('암호화폐', 'crypto', '비트코인, 이더리움, 블록체인 관련 뉴스', '#F59E0B', 'Bitcoin', 3),
    ('부동산', 'real-estate', '부동산 시장, 정책, 분양 정보', '#DC2626', 'Building2', 4),
    ('IT/기술', 'tech', 'AI, 반도체, 소프트웨어, 빅테크 기업', '#7C3AED', 'Cpu', 5),
    ('스타트업', 'startup', '스타트업 투자, VC, 유니콘 기업', '#EC4899', 'Rocket', 6),
    ('정치', 'politics', '경제 정책, 규제, 세제 관련 정치 뉴스', '#6B7280', 'Landmark', 7),
    ('글로벌', 'global', '해외 시장, 국제 경제, 무역', '#0891B2', 'Globe', 8),
    ('반도체', 'semiconductor', '반도체 산업, 파운드리, 메모리', '#8B5CF6', 'Microchip', 9),
    ('AI/인공지능', 'ai', 'AI 기술, LLM, 자율주행, 로보틱스', '#6366F1', 'Brain', 10),
    ('에너지', 'energy', '신재생에너지, 원유, 배터리', '#059669', 'Zap', 11),
    ('바이오/헬스', 'bio-health', '제약, 바이오텍, 헬스케어', '#E11D48', 'Heart', 12);
