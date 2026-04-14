-- V15: 사용자 테이블 + 에이전트 시그널 시스템 (Phase 5)
-- 의존 관계: users → agent_signals → agent_signal_factors / signal_accuracy_checks

-- ============================================================
-- 1. users — 사용자 마스터 (모든 user_* 테이블의 부모)
-- ============================================================
CREATE TABLE users (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    username          VARCHAR(50)  NOT NULL UNIQUE COMMENT '로그인 ID',
    email             VARCHAR(200) NULL UNIQUE COMMENT '이메일',
    password_hash     VARCHAR(255) NOT NULL COMMENT 'BCrypt 해시',
    display_name      VARCHAR(100) NULL COMMENT '표시명',
    role              VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,

    last_login_at     DATETIME NULL COMMENT '최근 로그인 시각',
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_users_email (email),
    INDEX idx_users_role (role),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 기존 Admin 계정을 시드 데이터로 마이그레이션
INSERT INTO users (username, email, password_hash, display_name, role, is_active)
VALUES ('admin', 'admin@telenews.io',
        '$2a$10$dummyhashplaceholder000000000000000000000000000000', -- 실제 운영 시 교체 필요
        'TeleNews Admin', 'ADMIN', TRUE);

-- ============================================================
-- 2. agent_signals — 에이전트 시그널 (핵심 테이블)
-- ============================================================
CREATE TABLE agent_signals (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20)  NOT NULL COMMENT '종목코드',
    agent_type        VARCHAR(30)  NOT NULL COMMENT 'NEWS_AGENT / CHART_AGENT / PORTFOLIO_AGENT / AGGREGATED',

    -- 시그널 결과
    signal_type       VARCHAR(20)  NOT NULL COMMENT 'STRONG_BUY / BUY / HOLD / SELL / STRONG_SELL',
    score             DECIMAL(5,2) NOT NULL COMMENT '시그널 점수 (-100.0 ~ +100.0)',
    confidence        DECIMAL(3,2) NOT NULL COMMENT '확신도 (0.00 ~ 1.00)',

    -- 근거 요약
    rationale         TEXT         NOT NULL COMMENT '판단 근거 (자연어 2~3문장)',

    -- 메타데이터
    session_id        VARCHAR(36)  NULL COMMENT '멀티에이전트 토론 세션 UUID (Phase 8+)',
    user_id           BIGINT       NULL COMMENT 'PortfolioAgent 전용 사용자 ID',
    data_window_start DATE         NULL COMMENT '분석 데이터 시작일',
    data_window_end   DATE         NULL COMMENT '분석 데이터 종료일',

    -- 적중률 추적
    is_accuracy_checked BOOLEAN    NOT NULL DEFAULT FALSE COMMENT '적중률 검증 완료 여부',
    generated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '시그널 생성 시각',
    expires_at        DATETIME     NULL COMMENT '시그널 만료 시각',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_signal_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,

    -- 인덱스
    INDEX idx_stock_agent (stock_code, agent_type, generated_at DESC),
    INDEX idx_stock_latest (stock_code, generated_at DESC),
    INDEX idx_agent_type (agent_type),
    INDEX idx_generated_at (generated_at DESC),
    INDEX idx_accuracy_pending (is_accuracy_checked, generated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. agent_signal_factors — 시그널 근거 요소
-- ============================================================
CREATE TABLE agent_signal_factors (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    signal_id         BIGINT       NOT NULL COMMENT 'agent_signals FK',

    -- 근거 요소
    factor_type       VARCHAR(30)  NOT NULL COMMENT 'NEWS_SENTIMENT / DISCLOSURE_IMPACT / RSI / MACD / POSITION_SIZE / ...',
    factor_name       VARCHAR(100) NOT NULL COMMENT '요소명 (예: "삼성전자 실적 공시")',
    factor_value      DECIMAL(10,4) NULL COMMENT '정량 값 (예: RSI=72.5)',
    factor_score      DECIMAL(5,2)  NOT NULL COMMENT '해당 요소의 시그널 기여 점수',
    description       TEXT          NULL COMMENT '상세 설명',

    -- 참조 리소스
    related_article_id BIGINT      NULL COMMENT '관련 기사 ID (NewsAgent)',
    related_indicator  VARCHAR(30) NULL COMMENT '관련 기술적 지표 (ChartAgent)',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_factor_signal  FOREIGN KEY (signal_id) REFERENCES agent_signals(id) ON DELETE CASCADE,
    CONSTRAINT fk_factor_article FOREIGN KEY (related_article_id) REFERENCES articles(id) ON DELETE SET NULL,

    -- 인덱스
    INDEX idx_signal_id (signal_id),
    INDEX idx_factor_type (factor_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 4. signal_accuracy_checks — 적중률 추적
-- ============================================================
CREATE TABLE signal_accuracy_checks (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    signal_id         BIGINT       NOT NULL COMMENT 'agent_signals FK',
    check_type        VARCHAR(10)  NOT NULL COMMENT 'DAY_1 / DAY_3 / DAY_7 / DAY_30',

    -- 시그널 생성 시점 주가
    signal_price      BIGINT       NOT NULL COMMENT '시그널 생성 시점 종가',

    -- 체크 시점 주가
    check_price       BIGINT       NULL COMMENT '확인 시점 종가',
    price_change_pct  DECIMAL(6,2) NULL COMMENT '등락률 (%)',

    -- 적중 판정
    is_accurate       BOOLEAN      NULL COMMENT 'TRUE=적중, FALSE=빗나감, NULL=미확인',
    checked_at        DATETIME     NULL COMMENT '확인 시각',

    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- FK
    CONSTRAINT fk_accuracy_signal FOREIGN KEY (signal_id) REFERENCES agent_signals(id) ON DELETE CASCADE,

    -- 중복 방지
    UNIQUE KEY uk_signal_check_type (signal_id, check_type),

    -- 인덱스
    INDEX idx_unchecked (is_accurate, checked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
