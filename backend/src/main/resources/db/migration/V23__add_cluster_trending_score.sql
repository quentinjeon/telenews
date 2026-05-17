-- V23: 클러스터 트렌딩 점수 컬럼 추가
-- 목적: 카테고리별 실시간 트렌딩 클러스터 노출 (메인 피드 "지금 뜨는 이슈" 섹션)
-- 점수 공식: log(member_count + 1) * exp(-decay * hours_since_last_update)

ALTER TABLE article_clusters
    ADD COLUMN trending_score DOUBLE NOT NULL DEFAULT 0 COMMENT '실시간 트렌딩 점수 (멤버 수 + 시간 감쇠)';

-- 트렌딩 조회 최적화 인덱스
CREATE INDEX idx_clusters_trending
    ON article_clusters (category, status, trending_score DESC, last_updated_at DESC);

-- 초기 점수 백필: log(member_count + 1)
UPDATE article_clusters
SET trending_score = LN(member_count + 1)
WHERE trending_score = 0;
