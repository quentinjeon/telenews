-- V11: 종목 차트 × 뉴스 분석 기능을 위한 테이블 추가
-- stock_prices: 종목별 일봉 주가 데이터 (캔들 차트용)
-- stock_news_daily_summary: 종목별·날짜별 뉴스 밀도 캐시

-- 종목별 일봉 주가 데이터 (캔들 차트 + 인사이트 적중률 검증용)
CREATE TABLE IF NOT EXISTS stock_prices (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드 (예: 005930, TSLA)',
    trade_date        DATE NOT NULL COMMENT '거래일',

    -- OHLCV 데이터 (캔들 차트 핵심)
    open_price        BIGINT NOT NULL COMMENT '시가 (원 또는 센트)',
    high_price        BIGINT NOT NULL COMMENT '고가',
    low_price         BIGINT NOT NULL COMMENT '저가',
    close_price       BIGINT NOT NULL COMMENT '종가',
    volume            BIGINT NOT NULL COMMENT '거래량',

    -- 보조 지표
    change_pct        DECIMAL(6,2) COMMENT '전일 대비 등락률 (%)',
    market_cap        BIGINT COMMENT '시가총액',

    -- 메타
    market            VARCHAR(20) NOT NULL DEFAULT 'KOSPI' COMMENT '시장 (KOSPI/KOSDAQ/NYSE/NASDAQ)',
    source            VARCHAR(50) NOT NULL DEFAULT 'KRX' COMMENT '데이터 소스',
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_stock_date (stock_code, trade_date),
    INDEX idx_trade_date (trade_date),
    INDEX idx_stock_code (stock_code),
    INDEX idx_market (market)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 종목별·날짜별 뉴스 밀도 캐시 (차트 마커 표시용)
CREATE TABLE IF NOT EXISTS stock_news_daily_summary (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    summary_date      DATE NOT NULL COMMENT '집계 날짜',

    -- 콘텐츠 유형별 건수
    news_count        INT NOT NULL DEFAULT 0 COMMENT '뉴스 기사 수',
    disclosure_count  INT NOT NULL DEFAULT 0 COMMENT '공시 수',
    research_count    INT NOT NULL DEFAULT 0 COMMENT '리서치 수',
    total_count       INT NOT NULL DEFAULT 0 COMMENT '전체 콘텐츠 수',

    -- 감성 집계
    positive_count    INT NOT NULL DEFAULT 0,
    negative_count    INT NOT NULL DEFAULT 0,
    neutral_count     INT NOT NULL DEFAULT 0,

    -- 주요 키워드 (상위 5개)
    top_keywords      JSON COMMENT '["반도체","실적","AI"]',

    -- 최고 중요도 콘텐츠
    max_importance    DOUBLE NOT NULL DEFAULT 0.0,
    has_high_disclosure BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'HIGH 등급 공시 존재 여부',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_stock_summary_date (stock_code, summary_date),
    INDEX idx_summary_date (summary_date),
    INDEX idx_stock_code (stock_code),
    INDEX idx_has_high_disclosure (has_high_disclosure)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
