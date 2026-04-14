-- V17: 기술적 지표 + 브리핑 + 알림 + 에이전트 대화 (Phase 5)
-- 의존: V15 (users, agent_signals)

-- ============================================================
-- 1. technical_indicators — 기술적 지표 캐시 (ChartAgent 전처리)
-- ============================================================
CREATE TABLE technical_indicators (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20)  NOT NULL COMMENT '종목코드',
    trade_date        DATE         NOT NULL COMMENT '계산 기준일',

    -- 지표 값
    rsi_14            DECIMAL(6,2)  NULL COMMENT 'RSI (14일)',
    macd_line         DECIMAL(10,2) NULL COMMENT 'MACD 라인',
    macd_signal       DECIMAL(10,2) NULL COMMENT 'MACD 시그널',
    macd_histogram    DECIMAL(10,2) NULL COMMENT 'MACD 히스토그램',
    bollinger_upper   BIGINT        NULL COMMENT '볼린저 상단',
    bollinger_middle  BIGINT        NULL COMMENT '볼린저 중간',
    bollinger_lower   BIGINT        NULL COMMENT '볼린저 하단',
    ma_5              BIGINT        NULL COMMENT '5일 이동평균',
    ma_20             BIGINT        NULL COMMENT '20일 이동평균',
    ma_60             BIGINT        NULL COMMENT '60일 이동평균',
    ma_120            BIGINT        NULL COMMENT '120일 이동평균',

    -- 종합 판단 (ChartAgent 전처리)
    trend_direction   VARCHAR(10)  NULL COMMENT 'UP / DOWN / SIDEWAYS',
    ma_alignment      VARCHAR(20)  NULL COMMENT 'GOLDEN / DEATH / MIXED',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- 종목+날짜 고유
    UNIQUE KEY uk_stock_indicator_date (stock_code, trade_date),
    INDEX idx_trade_date (trade_date),
    INDEX idx_stock_code (stock_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. daily_briefings — AI 일일 브리핑
-- ============================================================
CREATE TABLE daily_briefings (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL COMMENT 'users FK',
    briefing_date     DATE         NOT NULL COMMENT '브리핑 대상 날짜',

    -- 브리핑 내용
    title             VARCHAR(500) NOT NULL COMMENT '브리핑 제목',
    content           TEXT         NOT NULL COMMENT '브리핑 본문 (마크다운)',

    -- 포함된 종목/시그널 요약
    stock_summaries   JSON         NOT NULL COMMENT '[{stockCode, signal, keyEvent, ...}]',

    -- 상태
    is_read           BOOLEAN      NOT NULL DEFAULT FALSE,

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_briefing_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    UNIQUE KEY uk_user_briefing_date (user_id, briefing_date),
    INDEX idx_user_created (user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. notifications — 사용자 알림
-- ============================================================
CREATE TABLE notifications (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id            BIGINT       NOT NULL COMMENT 'users FK',

    -- 알림 유형
    notification_type  VARCHAR(30)  NOT NULL COMMENT 'SIGNAL_CHANGE / HIGH_DISCLOSURE / PRICE_ALERT / DAILY_BRIEFING',

    -- 알림 내용
    title              VARCHAR(500) NOT NULL,
    content            TEXT         NOT NULL,

    -- 관련 리소스
    related_stock_code VARCHAR(20)  NULL,
    related_signal_id  BIGINT       NULL,
    related_article_id BIGINT       NULL,

    -- 상태
    is_read            BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at            DATETIME     NULL,

    created_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_notification_user    FOREIGN KEY (user_id)            REFERENCES users(id)          ON DELETE CASCADE,
    CONSTRAINT fk_notification_signal  FOREIGN KEY (related_signal_id)  REFERENCES agent_signals(id)  ON DELETE SET NULL,
    CONSTRAINT fk_notification_article FOREIGN KEY (related_article_id) REFERENCES articles(id)       ON DELETE SET NULL,

    INDEX idx_user_unread (user_id, is_read, created_at DESC),
    INDEX idx_user_created (user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 4. agent_conversations — 에이전트 대화 로그 (Phase 8+ 대비)
-- ============================================================
CREATE TABLE agent_conversations (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id        VARCHAR(36)  NOT NULL COMMENT '토론 세션 UUID',
    stock_code        VARCHAR(20)  NOT NULL COMMENT '토론 대상 종목',

    -- 메시지 정보
    sender_agent      VARCHAR(30)  NOT NULL COMMENT 'NEWS_AGENT / CHART_AGENT / PORTFOLIO_AGENT / ORCHESTRATOR',
    receiver_agent    VARCHAR(30)  NULL COMMENT '수신 에이전트 (NULL=브로드캐스트)',
    message_type      VARCHAR(20)  NOT NULL COMMENT 'ANALYSIS / OPINION / CHALLENGE / AGREEMENT / CONSENSUS',

    -- 메시지 내용
    content           TEXT         NOT NULL COMMENT '에이전트 발언 내용 (자연어)',
    structured_data   JSON         NULL COMMENT '구조화된 데이터 (점수, 지표 등)',

    -- 순서
    sequence_num      INT          NOT NULL DEFAULT 0 COMMENT '대화 순서',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_session (session_id, sequence_num),
    INDEX idx_stock_session (stock_code, session_id),
    INDEX idx_sender (sender_agent)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
