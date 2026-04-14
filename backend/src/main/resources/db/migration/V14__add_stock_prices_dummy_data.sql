-- V14: 주요 종목 더미 주가 데이터 (최근 30일)
-- 종목 분석 캔들 차트 검증용 — 삼성전자, SK하이닉스, NVIDIA, NAVER, 카카오

-- ============================================================
-- 더미 데이터 생성 프로시저 (반복 INSERT)
-- ============================================================
CREATE PROCEDURE generate_stock_prices()
BEGIN
    DECLARE i INT DEFAULT 0;
    DECLARE target_date DATE;
    DECLARE base_price_005930 BIGINT DEFAULT 71000;
    DECLARE base_price_000660 BIGINT DEFAULT 180000;
    DECLARE base_price_NVDA BIGINT DEFAULT 880;
    DECLARE base_price_035420 BIGINT DEFAULT 210000;
    DECLARE base_price_035720 BIGINT DEFAULT 48000;

    WHILE i < 60 DO
        SET target_date = DATE_SUB(CURDATE(), INTERVAL (60 - i) DAY);

        -- 주말 제외 (토=7, 일=1)
        IF DAYOFWEEK(target_date) NOT IN (1, 7) THEN

            -- 삼성전자 (005930)
            INSERT IGNORE INTO stock_prices (stock_code, trade_date, open_price, high_price, low_price, close_price, volume, change_pct, market, source)
            VALUES (
                '005930', target_date,
                base_price_005930 + FLOOR(RAND() * 2000 - 1000),
                base_price_005930 + FLOOR(RAND() * 2500),
                base_price_005930 - FLOOR(RAND() * 2500),
                base_price_005930 + FLOOR(RAND() * 2000 - 1000),
                FLOOR(RAND() * 20000000 + 5000000),
                ROUND((RAND() * 6 - 3), 2),
                'KOSPI', 'SEED'
            );
            SET base_price_005930 = base_price_005930 + FLOOR(RAND() * 1000 - 500);

            -- SK하이닉스 (000660)
            INSERT IGNORE INTO stock_prices (stock_code, trade_date, open_price, high_price, low_price, close_price, volume, change_pct, market, source)
            VALUES (
                '000660', target_date,
                base_price_000660 + FLOOR(RAND() * 5000 - 2500),
                base_price_000660 + FLOOR(RAND() * 7000),
                base_price_000660 - FLOOR(RAND() * 7000),
                base_price_000660 + FLOOR(RAND() * 5000 - 2500),
                FLOOR(RAND() * 5000000 + 1000000),
                ROUND((RAND() * 8 - 4), 2),
                'KOSPI', 'SEED'
            );
            SET base_price_000660 = base_price_000660 + FLOOR(RAND() * 3000 - 1500);

            -- NVIDIA (NVDA) — 달러 단위
            INSERT IGNORE INTO stock_prices (stock_code, trade_date, open_price, high_price, low_price, close_price, volume, change_pct, market, source)
            VALUES (
                'NVDA', target_date,
                base_price_NVDA + FLOOR(RAND() * 30 - 15),
                base_price_NVDA + FLOOR(RAND() * 40),
                base_price_NVDA - FLOOR(RAND() * 40),
                base_price_NVDA + FLOOR(RAND() * 30 - 15),
                FLOOR(RAND() * 50000000 + 10000000),
                ROUND((RAND() * 10 - 5), 2),
                'NASDAQ', 'SEED'
            );
            SET base_price_NVDA = base_price_NVDA + FLOOR(RAND() * 20 - 10);

            -- NAVER (035420)
            INSERT IGNORE INTO stock_prices (stock_code, trade_date, open_price, high_price, low_price, close_price, volume, change_pct, market, source)
            VALUES (
                '035420', target_date,
                base_price_035420 + FLOOR(RAND() * 5000 - 2500),
                base_price_035420 + FLOOR(RAND() * 7000),
                base_price_035420 - FLOOR(RAND() * 7000),
                base_price_035420 + FLOOR(RAND() * 5000 - 2500),
                FLOOR(RAND() * 2000000 + 300000),
                ROUND((RAND() * 6 - 3), 2),
                'KOSPI', 'SEED'
            );
            SET base_price_035420 = base_price_035420 + FLOOR(RAND() * 2000 - 1000);

            -- 카카오 (035720)
            INSERT IGNORE INTO stock_prices (stock_code, trade_date, open_price, high_price, low_price, close_price, volume, change_pct, market, source)
            VALUES (
                '035720', target_date,
                base_price_035720 + FLOOR(RAND() * 1500 - 750),
                base_price_035720 + FLOOR(RAND() * 2000),
                base_price_035720 - FLOOR(RAND() * 2000),
                base_price_035720 + FLOOR(RAND() * 1500 - 750),
                FLOOR(RAND() * 5000000 + 1000000),
                ROUND((RAND() * 6 - 3), 2),
                'KOSPI', 'SEED'
            );
            SET base_price_035720 = base_price_035720 + FLOOR(RAND() * 800 - 400);

        END IF;

        SET i = i + 1;
    END WHILE;
END;

-- ============================================================
-- 프로시저 실행 및 정리
-- ============================================================
CALL generate_stock_prices();
DROP PROCEDURE IF EXISTS generate_stock_prices;
