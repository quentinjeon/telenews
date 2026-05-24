-- V33__stock_intraday_prices.sql
-- 종목 분봉(1m / 5m) 가격 + 거래량 저장.
-- 뉴스 송출 시점 ± 60분 임팩트 분석에 사용 (NewsImpactUseCase).
--
-- 시간대 정책:
--   * trade_time 은 KST(Asia/Seoul) 기준 ROUND-DOWN 시각 (분 단위)
--   * 분봉 인터벌은 MIN_1, MIN_5
--   * Yahoo Finance 응답의 UTC epoch 를 KST 로 변환 후 저장
--
-- 유니크 제약: (stock_code, interval_type, trade_time) — 동일 시각/단위 중복 방지

CREATE TABLE IF NOT EXISTS stock_intraday_prices (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    stock_code      VARCHAR(20)  NOT NULL,
    interval_type   VARCHAR(10)  NOT NULL COMMENT 'MIN_1, MIN_5',
    trade_time      DATETIME     NOT NULL COMMENT 'KST 기준 분 단위 시각',
    open_price      BIGINT       NOT NULL,
    high_price      BIGINT       NOT NULL,
    low_price       BIGINT       NOT NULL,
    close_price     BIGINT       NOT NULL,
    volume          BIGINT       NOT NULL DEFAULT 0,
    market          VARCHAR(20)  NOT NULL DEFAULT 'KOSPI',
    source          VARCHAR(50)  NOT NULL DEFAULT 'YAHOO',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_stock_interval_time (stock_code, interval_type, trade_time),
    KEY idx_intraday_time_lookup (stock_code, trade_time),
    KEY idx_intraday_interval_time (interval_type, trade_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
