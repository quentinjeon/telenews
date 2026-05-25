-- V46: Extend daily_briefings to carry every wow-type and track delivery state.
-- ------------------------------------------------------------------
-- PRD: Docs/prd/20260525-wow-moments-integration-prd.md §3.3 (스키마 확장 요약)
--      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §4.3
--
-- 기존 V17 의 daily_briefings 는 "사용자당 하루 1통 일일 요약" 가정으로
-- (user_id, briefing_date) UNIQUE 였다. wow 전환 (WHY_MOVED, SILENT_MOVE,
-- MORNING_SIGNAL, WEEKLY_THESIS, DAILY_DIARY, WEEKLY_RECAP, YEARLY_WRAPPED) 은
-- 하루에 같은 사용자에게 여러 brief 를 보낼 수 있으므로 daily-unique 제약을
-- 푸는 게 핵심. 대신 dedup 은 application 단(30분 윈도우)에서 처리한다.

-- 1) 새 컬럼들
ALTER TABLE daily_briefings
  ADD COLUMN briefing_type     VARCHAR(30)  NOT NULL DEFAULT 'WHY_MOVED'
        COMMENT 'WHY_MOVED | SILENT_MOVE | MORNING_SIGNAL | WEEKLY_THESIS | DAILY_DIARY | WEEKLY_RECAP | YEARLY_WRAPPED'
        AFTER briefing_date,
  ADD COLUMN delivery_status   VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
        COMMENT 'DRAFT | REVIEW_PENDING | APPROVED | REJECTED | SENT | FAILED'
        AFTER stock_summaries,
  ADD COLUMN sent_via          JSON         NULL
        COMMENT '실제 발송된 채널 배열 — 예: ["telegram"], ["telegram","email"]',
  ADD COLUMN sent_at           DATETIME     NULL
        COMMENT 'SENT 상태 진입 시각',
  ADD COLUMN source_trigger    JSON         NULL
        COMMENT '발동 trigger payload — {type:T1, ticker, window, sigma, ...}',
  ADD COLUMN share_token       VARCHAR(40)  NULL
        COMMENT '공개 공유 URL /b/{token} 의 token — 미발급 시 NULL',
  ADD COLUMN updated_at        DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP
        COMMENT '상태 변화 추적용';

-- 2) share_token 은 unique (생성 시에만 채워짐)
ALTER TABLE daily_briefings
  ADD UNIQUE KEY uk_share_token (share_token);

-- 3) 운영자 검수 큐 + brief 인박스 쿼리용 인덱스
ALTER TABLE daily_briefings
  ADD INDEX idx_type_status_created (briefing_type, delivery_status, created_at DESC),
  ADD INDEX idx_user_type_created   (user_id, briefing_type, created_at DESC);

-- 4) 하루 1통 제약 해제 — wow 는 하루에 여러 통이 정상
--    dedup 은 application 에서 (사용자, 종목, 패턴, 30분) 윈도우로 처리
ALTER TABLE daily_briefings
  DROP INDEX uk_user_briefing_date;
