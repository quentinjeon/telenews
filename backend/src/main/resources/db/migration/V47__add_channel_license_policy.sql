-- ============================================================
-- V47: 채널별 저작권 라이선스 정책
-- ============================================================
-- 매체별 저작권 표시 / 이용약관에 따른 5단계 등급(LicenseTier)과
-- 세부 옵션을 channels 테이블에 추가한다.
--
-- 결정 근거:
--   - 연합뉴스/연합뉴스 경제: RSS <copyright>에 "AI 학습 및 활용 금지" 명시
--   - 뉴시스: 통신사 표준 "재판매 및 DB 금지"
--   - Bloomberg: ToS상 AI/스크래핑 명시적 금지
--   - 그 외 일반 매체: STANDARD (기본값) — 헤드라인 + 자체 요약 노출
-- ============================================================

ALTER TABLE channels
    ADD COLUMN license_tier             VARCHAR(20) NOT NULL DEFAULT 'STANDARD',
    ADD COLUMN allow_full_content_storage BOOLEAN   NOT NULL DEFAULT FALSE,
    ADD COLUMN allow_ai_input            BOOLEAN    NOT NULL DEFAULT TRUE,
    ADD COLUMN allow_derivative_embedding BOOLEAN   NOT NULL DEFAULT TRUE,
    ADD COLUMN allow_image_storage       BOOLEAN    NOT NULL DEFAULT TRUE,
    ADD COLUMN allow_image_proxy         BOOLEAN    NOT NULL DEFAULT FALSE,
    ADD COLUMN max_quote_chars           INT        NOT NULL DEFAULT 200,
    ADD COLUMN attribution_required      BOOLEAN    NOT NULL DEFAULT TRUE,
    ADD COLUMN source_url_required       BOOLEAN    NOT NULL DEFAULT TRUE,
    ADD COLUMN retention_days            INT        NULL,
    ADD COLUMN policy_note               TEXT       NULL;

CREATE INDEX idx_channels_license_tier ON channels (license_tier);

-- ============================================================
-- 채널별 정책 시드 (2026-05-25 매체 footer/RSS copyright 조사 결과)
-- ============================================================

-- AI_RESTRICTED — RSS <copyright>에 "AI 학습 및 활용 금지" 명시
UPDATE channels
SET license_tier = 'AI_RESTRICTED',
    allow_ai_input = FALSE,
    max_quote_chars = 150,
    policy_note = 'RSS <copyright>에 "AI 학습 및 활용 금지" 명시 (2026-05-25 확인)',
    updated_at = NOW()
WHERE name IN ('연합뉴스', '연합뉴스 경제');

-- AI_RESTRICTED — 통신사 "재판매 및 DB 금지" 관행
UPDATE channels
SET license_tier = 'AI_RESTRICTED',
    allow_ai_input = FALSE,
    max_quote_chars = 150,
    policy_note = '통신사 표준 "재판매 및 DB 금지". 본문 LLM 입력 금지',
    updated_at = NOW()
WHERE name IN ('뉴시스 경제');

-- AI_RESTRICTED — Bloomberg ToS상 명시적 AI/scraping 금지
UPDATE channels
SET license_tier = 'AI_RESTRICTED',
    allow_ai_input = FALSE,
    max_quote_chars = 150,
    policy_note = 'Bloomberg Terms of Service: 명시적 AI/scraping 금지. 헤드라인+짧은 발췌만',
    updated_at = NOW()
WHERE name = 'Bloomberg Markets';

-- 나머지는 모두 STANDARD (DEFAULT)로 유지 — policy_note만 채움
UPDATE channels
SET policy_note = 'BBC Terms of Use #15: RSS feeds for personal, non-commercial use. 헤드라인+요약 OK',
    updated_at = NOW()
WHERE name IN ('BBC News', 'BBC Business');

UPDATE channels
SET policy_note = '일반 매체 copyright. 헤드라인 + 자체 요약 + 발췌 인용은 관행상 허용',
    updated_at = NOW()
WHERE source_type = 'NEWS_OUTLET'
  AND policy_note IS NULL;
