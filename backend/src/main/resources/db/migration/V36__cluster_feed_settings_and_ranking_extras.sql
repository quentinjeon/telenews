-- V36: 클러스터 트렌딩 랭킹 풀스택 고도화
-- 1) cluster_feed_settings 테이블 신설 (feed_settings 패턴 미러)
-- 2) article_clusters 에 5+1 신규 시그널 컬럼 추가
-- 3) advanced_score 정렬용 인덱스

-- 1) 가중치/설정 테이블
CREATE TABLE cluster_feed_settings (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key   VARCHAR(100) NOT NULL UNIQUE,
    setting_value VARCHAR(500) NOT NULL,
    description   TEXT,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='클러스터 트렌딩 랭킹 가중치/설정';

INSERT INTO cluster_feed_settings (setting_key, setting_value, description) VALUES
    ('CLUSTER_RANK_MEMBER_WEIGHT',       '0.30', 'ln(member+1) 정규화 가중치'),
    ('CLUSTER_RANK_VELOCITY_WEIGHT',     '0.25', '최근 1h 신규 멤버 가속도 가중치'),
    ('CLUSTER_RANK_CTR_WEIGHT',          '0.15', '멤버 기사 평균 조회수 가중치'),
    ('CLUSTER_RANK_STOCK_IMPACT_WEIGHT', '0.20', '종목 임팩트(relevance × importance × cap) 가중치'),
    ('CLUSTER_RANK_TRUST_WEIGHT',        '0.10', '신뢰 매체 + sourceCount 보너스 가중치'),
    ('CLUSTER_RANK_RECENCY_DECAY',       '0.087','시간 감쇠 계수 (per hour, exp(-k*h))'),
    ('CLUSTER_MMR_LAMBDA',               '0.7',  'MMR λ — 1.0=관련성만, 0.0=다양성만'),
    ('CLUSTER_EXPLORATION_SLOT_COUNT',   '2',    '신규 클러스터(firstSeenAt 1h 이내) 보장 슬롯 수'),
    ('CLUSTER_RANK_TOPN_BEFORE_MMR',     '30',   'MMR 입력 후보 풀 크기'),
    ('CLUSTER_RANK_ENABLED',             'true', 'true=새 알고리즘 사용, false=기존 trendingScore');

-- 2) article_clusters 시그널 컬럼
ALTER TABLE article_clusters
    ADD COLUMN velocity_1h INT NOT NULL DEFAULT 0 COMMENT '최근 1h 신규 멤버 수',
    ADD COLUMN velocity_30m INT NOT NULL DEFAULT 0 COMMENT '최근 30m 신규 멤버 수',
    ADD COLUMN avg_member_view_24h DOUBLE NOT NULL DEFAULT 0 COMMENT '멤버 기사 평균 조회수 (24h)',
    ADD COLUMN stock_impact_score DOUBLE NOT NULL DEFAULT 0 COMMENT '종목 임팩트 합산 점수',
    ADD COLUMN advanced_score DOUBLE NOT NULL DEFAULT 0 COMMENT '가중합 점수 (MMR 전)',
    ADD COLUMN signals_updated_at TIMESTAMP NULL COMMENT '시그널 마지막 갱신 시각';

-- 3) advanced_score 기준 top-N 빠른 조회용 인덱스
CREATE INDEX idx_clusters_advanced_score
    ON article_clusters (status, advanced_score DESC, last_updated_at DESC);
