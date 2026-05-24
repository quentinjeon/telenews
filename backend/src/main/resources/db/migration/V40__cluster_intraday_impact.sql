-- V40: 클러스터 분봉 임팩트 시그널 + 트렌딩 점수 통합
-- 1) article_clusters 에 분봉 임팩트 컬럼 8개 추가
-- 2) cluster_feed_settings 에 분봉 임팩트 가중치 키 4개 추가 (Area 2 통합)
-- 3) 분봉 임팩트 점수 정렬용 보조 인덱스

-- 1) article_clusters 분봉 임팩트 컬럼
ALTER TABLE article_clusters
    ADD COLUMN intraday_price_change_pct      DOUBLE NULL COMMENT '가중 평균 가격 변화율(%)',
    ADD COLUMN intraday_volume_amplification  DOUBLE NULL COMMENT '거래량 증폭률 (윈도우/baseline)',
    ADD COLUMN intraday_peak_volume_minute    INT NULL COMMENT '최대 거래량 분봉 — 발행 시각 기준 분 오프셋',
    ADD COLUMN intraday_impact_direction      VARCHAR(20) NULL COMMENT 'UP | DOWN | NEUTRAL',
    ADD COLUMN intraday_impact_score          DOUBLE NULL COMMENT '정규화된 통합 임팩트 점수 (0~1)',
    ADD COLUMN intraday_member_sample_size    INT NULL COMMENT '실제 분봉 데이터로 계산된 멤버 수',
    ADD COLUMN intraday_window_minutes        INT NULL COMMENT '윈도우 크기(분)',
    ADD COLUMN intraday_updated_at            TIMESTAMP NULL COMMENT '분봉 임팩트 마지막 갱신 시각';

-- 2) 트렌딩 가중치 / 토글 (Area 2)
INSERT INTO cluster_feed_settings (setting_key, setting_value, description) VALUES
    ('CLUSTER_RANK_INTRADAY_IMPACT_WEIGHT', '0.20', '분봉 임팩트(가격×거래량 정규화) 가중치'),
    ('CLUSTER_INTRADAY_PRICE_WEIGHT',       '0.5',  '분봉 임팩트 내 priceImpact 비중 (volume 비중과 합 1)'),
    ('CLUSTER_INTRADAY_VOLUME_WEIGHT',      '0.5',  '분봉 임팩트 내 volumeImpact 비중'),
    ('CLUSTER_RANK_INTRADAY_ENABLED',       'true', 'true=advanced_score 에 분봉 임팩트 반영, false=무시');

-- 3) 분봉 임팩트 점수 기준 정렬 시 보조 인덱스 (관리자 분석/디버깅용)
CREATE INDEX idx_clusters_intraday_score
    ON article_clusters (status, intraday_impact_score DESC, intraday_updated_at DESC);
