-- V41: Stock peer groups for F1 Silent Move detection.
-- ------------------------------------------------------------------
-- PRD: Docs/prd/20260525-wow-moments-integration-prd.md §6.3
--      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §4.1
--
-- F1 Silent Move 가 "peer 가 움직였는데 내 종목은 안 움직임" 을 감지하려면
-- 종목 ↔ peer 매핑이 먼저 필요하다. 시드 데이터는 M3 (F1 정식 도입) 에서
-- 채운다 — 이 마이그레이션은 *스키마* 만 깐다.
--
-- peer_type 의미:
--   SECTOR  — KRX 같은 업종 안의 다른 종목 (강한 peer, weight=1.0)
--   ETF     — 섹터 대표 ETF (예: KODEX 반도체) — weight=0.5
--   US_PEER — 미국 시장 동조 ADR/ETF (예: 005930 ↔ MU) — weight=0.3
--   MANUAL  — 운영자 수동 매핑

CREATE TABLE stock_peer_groups (
    id                BIGINT       AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20)  NOT NULL COMMENT '기준 종목코드 (예: 005930)',
    peer_stock_code   VARCHAR(20)  NOT NULL COMMENT 'peer 종목코드 (예: 000660)',
    peer_type         VARCHAR(20)  NOT NULL COMMENT 'SECTOR | ETF | US_PEER | MANUAL',
    weight            DOUBLE       NOT NULL DEFAULT 1.0 COMMENT '0.0~1.0 — 약하게 묶일수록 작음',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uk_peer_pair (stock_code, peer_stock_code),
    INDEX idx_peer_stock (stock_code),
    INDEX idx_peer_type  (peer_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='F1 Silent Move 용 종목 peer 매핑. M3 시드 예정.';
