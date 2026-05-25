-- V42: Per-user Telegram bot link.
-- ------------------------------------------------------------------
-- PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3 & §4.2
--
-- 사용자가 /onboarding Step 1 에서 "Telegram 봇 연결" 을 클릭하면 백엔드가
-- 무작위 토큰 1개를 발급해 row 를 만들고, deep link `t.me/{bot}?start={token}`
-- 를 반환한다. 사용자가 그 링크를 누르면 Telegram 봇이 `/start {token}` 을
-- 수신하고, 백엔드는 token 으로 row 를 찾아 chat_id 를 채워서 link 를 완성한다.
--
-- 토큰은 15분만 유효 (expires_at) — claimed 후엔 linked_at 으로 영구화.
-- 한 user 가 여러 row 를 가질 수 있다 (재발급 시) — 가장 최근 linked row 가
-- 활성 chat_id 가 됨.

CREATE TABLE user_telegram_links (
    id                  BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NOT NULL COMMENT 'users.id',
    link_token          VARCHAR(64)  NOT NULL UNIQUE
                        COMMENT 'URL-safe 토큰 (32 bytes base64url) — bot /start 매칭 키',
    telegram_chat_id    BIGINT       NULL
                        COMMENT 'NULL until /start received',
    telegram_username   VARCHAR(64)  NULL
                        COMMENT 'Telegram @username at link time',
    linked_at           DATETIME     NULL
                        COMMENT 'NULL until /start received — 채워지면 활성',
    expires_at          DATETIME     NOT NULL
                        COMMENT '토큰 만료 (보통 발급+15분) — linked_at 이 NULL 일 때만 의미',
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_tg_link_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_active (user_id, linked_at),
    INDEX idx_chat_id (telegram_chat_id),
    INDEX idx_expires (expires_at, linked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Telegram bot deep-link 토큰 ↔ user.id ↔ chat_id 매핑';
