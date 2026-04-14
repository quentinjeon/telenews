-- V16: 사용자 포트폴리오 + 의사결정 + 관심종목 (Phase 5)
-- 의존: V15 (users, agent_signals)

-- ============================================================
-- 1. user_portfolios — 사용자 보유 종목 / 포트폴리오
-- ============================================================
CREATE TABLE user_portfolios (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL COMMENT 'users FK',
    stock_code        VARCHAR(20)  NOT NULL COMMENT '종목코드',

    -- 보유 정보
    quantity          INT          NOT NULL DEFAULT 0 COMMENT '보유 수량',
    avg_buy_price     BIGINT       NOT NULL DEFAULT 0 COMMENT '평균 매수 단가',

    -- 메모
    memo              TEXT         NULL COMMENT '종목 메모',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_portfolio_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    -- 중복 방지 (사용자당 종목 1건)
    UNIQUE KEY uk_user_stock (user_id, stock_code),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. user_decisions — 매매 의사결정 기록
-- ============================================================
CREATE TABLE user_decisions (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL COMMENT 'users FK',
    stock_code        VARCHAR(20)  NOT NULL COMMENT '종목코드',

    -- 의사결정 내용
    decision_type     VARCHAR(10)  NOT NULL COMMENT 'BUY / SELL / HOLD',
    quantity          INT          NULL COMMENT '매매 수량',
    price             BIGINT       NULL COMMENT '매매 가격',

    -- 시그널 스냅샷 (불변 저장 — 판단 시점의 시그널 기록)
    signal_id         BIGINT       NULL COMMENT '참조한 agent_signals ID',
    signal_snapshot   JSON         NULL COMMENT '시그널 시점 스냅샷 (JSON 불변 저장)',

    -- 메모
    memo              TEXT         NULL COMMENT '판단 사유 메모',

    -- 결과 추적
    result_price      BIGINT       NULL COMMENT '결과 확인 시점 주가',
    result_pnl_pct    DECIMAL(6,2) NULL COMMENT '손익률 (%)',
    result_checked_at DATETIME     NULL COMMENT '결과 확인 시각',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_decisions_user   FOREIGN KEY (user_id)   REFERENCES users(id)          ON DELETE CASCADE,
    CONSTRAINT fk_decisions_signal FOREIGN KEY (signal_id)  REFERENCES agent_signals(id)  ON DELETE SET NULL,

    -- 인덱스
    INDEX idx_user_stock (user_id, stock_code),
    INDEX idx_user_decisions_created (user_id, created_at DESC),
    INDEX idx_decision_type (decision_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. user_watchlists — 관심종목 (서버 동기화)
-- ============================================================
CREATE TABLE user_watchlists (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL COMMENT 'users FK',
    stock_code        VARCHAR(20)  NOT NULL COMMENT '종목코드',

    -- 설정
    alert_enabled     BOOLEAN      NOT NULL DEFAULT TRUE COMMENT '시그널 알림 활성화',
    sort_order        INT          NOT NULL DEFAULT 0 COMMENT '정렬 순서',
    memo              TEXT         NULL COMMENT '메모',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_watchlist_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    -- 중복 방지
    UNIQUE KEY uk_user_watchlist_stock (user_id, stock_code),
    INDEX idx_user_watchlist (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
