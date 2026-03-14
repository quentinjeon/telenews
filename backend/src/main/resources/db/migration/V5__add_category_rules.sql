-- V5__add_category_rules.sql
-- 카테고리 분류 규칙 테이블 + article_themes 확장 + 기본 규칙 시드 데이터

-- ============================================================
-- 1. category_rules 테이블 (분류 규칙 정의)
-- ============================================================
CREATE TABLE category_rules (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(200) NOT NULL COMMENT '규칙명',
    description   TEXT COMMENT '규칙 설명',
    rule_type     VARCHAR(20) NOT NULL COMMENT 'KEYWORD, SOURCE_BASED, AI_PROMPT',
    theme_id      BIGINT NOT NULL COMMENT '분류 대상 테마',
    priority      INT NOT NULL DEFAULT 100 COMMENT '우선순위 (낮을수록 우선)',
    is_active     BOOLEAN NOT NULL DEFAULT TRUE COMMENT '활성 여부',
    config        JSON NOT NULL COMMENT '규칙 설정 (타입별 JSON)',
    match_count   BIGINT NOT NULL DEFAULT 0 COMMENT '누적 매칭 횟수',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_category_rules_theme FOREIGN KEY (theme_id) REFERENCES themes(id) ON DELETE CASCADE,
    INDEX idx_category_rules_theme (theme_id),
    INDEX idx_category_rules_type (rule_type),
    INDEX idx_category_rules_active (is_active),
    INDEX idx_category_rules_priority (priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. article_themes 테이블에 rule_id 컬럼 추가
-- ============================================================
ALTER TABLE article_themes
    ADD COLUMN rule_id BIGINT NULL COMMENT '분류에 사용된 규칙 ID' AFTER confidence;

ALTER TABLE article_themes
    ADD CONSTRAINT fk_article_themes_rule FOREIGN KEY (rule_id) REFERENCES category_rules(id) ON DELETE SET NULL;

ALTER TABLE article_themes
    ADD INDEX idx_article_themes_tagged_by (tagged_by);

-- ============================================================
-- 3. 기본 키워드 분류 규칙 시드 데이터
-- ============================================================

-- 경제 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '경제 키워드 분류', '거시경제 관련 키워드가 포함된 기사를 경제 테마로 분류', 'KEYWORD', t.id, 10,
    '{"keywords":["GDP","금리","환율","물가","인플레이션","기준금리","한국은행","경기침체","통화정책","기획재정부","경제성장률"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'economy';

-- 주식/증권 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '주식/증권 키워드 분류', '주식 시장 관련 키워드가 포함된 기사를 주식 테마로 분류', 'KEYWORD', t.id, 10,
    '{"keywords":["코스피","코스닥","KOSPI","KOSDAQ","주가","시가총액","IPO","상장","배당","공매도","증시","주식시장"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'stock';

-- 암호화폐 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '암호화폐 키워드 분류', '암호화폐 관련 키워드가 포함된 기사를 암호화폐 테마로 분류', 'KEYWORD', t.id, 10,
    '{"keywords":["비트코인","이더리움","암호화폐","블록체인","코인","가상자산","NFT","디파이","Web3","토큰","크립토"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'crypto';

-- 부동산 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '부동산 키워드 분류', '부동산 관련 키워드가 포함된 기사를 부동산 테마로 분류', 'KEYWORD', t.id, 10,
    '{"keywords":["아파트","분양","전세","부동산","재건축","매매가","청약","주택","임대차","공시가격","재개발"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'real-estate';

-- IT/기술 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT 'IT/기술 키워드 분류', 'IT 기술 관련 키워드가 포함된 기사를 IT/기술 테마로 분류', 'KEYWORD', t.id, 20,
    '{"keywords":["소프트웨어","클라우드","데이터센터","사이버보안","빅데이터","IoT","5G","6G","메타버스"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'tech';

-- 반도체 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '반도체 키워드 분류', '반도체 관련 키워드가 포함된 기사를 반도체 테마로 분류', 'KEYWORD', t.id, 5,
    '{"keywords":["반도체","파운드리","DRAM","NAND","HBM","삼성전자","SK하이닉스","TSMC","인텔","엔비디아","GPU","AP칩"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'semiconductor';

-- AI/인공지능 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT 'AI/인공지능 키워드 분류', 'AI 관련 키워드가 포함된 기사를 AI 테마로 분류', 'KEYWORD', t.id, 5,
    '{"keywords":["AI","인공지능","LLM","GPT","ChatGPT","딥러닝","머신러닝","자율주행","로보틱스","생성AI","OpenAI"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'ai';

-- 스타트업 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '스타트업 키워드 분류', '스타트업 관련 키워드가 포함된 기사를 스타트업 테마로 분류', 'KEYWORD', t.id, 15,
    '{"keywords":["스타트업","벤처","VC","투자유치","유니콘","시리즈A","시리즈B","액셀러레이터","엑싯","M&A"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'startup';

-- 에너지 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '에너지 키워드 분류', '에너지 관련 키워드가 포함된 기사를 에너지 테마로 분류', 'KEYWORD', t.id, 15,
    '{"keywords":["태양광","풍력","원유","배터리","수소","신재생에너지","전기차","2차전지","LNG","원전","탄소중립"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'energy';

-- 바이오/헬스 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '바이오/헬스 키워드 분류', '바이오/헬스 관련 키워드가 포함된 기사를 바이오 테마로 분류', 'KEYWORD', t.id, 15,
    '{"keywords":["제약","바이오","헬스케어","신약","임상","FDA","의료기기","백신","유전자","세포치료"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'bio-health';

-- 정치 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '정치 키워드 분류', '경제 정책 관련 정치 뉴스를 정치 테마로 분류', 'KEYWORD', t.id, 20,
    '{"keywords":["국회","대통령","총리","정부","법안","규제","세금","정책","선거","여당","야당"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'politics';

-- 글로벌 테마 키워드 규칙
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '글로벌 키워드 분류', '해외/국제 관련 키워드가 포함된 기사를 글로벌 테마로 분류', 'KEYWORD', t.id, 25,
    '{"keywords":["미국","중국","일본","유럽","연준","Fed","나스닥","S&P500","다우존스","월가","무역전쟁","관세"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'global';
