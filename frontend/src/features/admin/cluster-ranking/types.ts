export interface ClusterRankingSettings {
  CLUSTER_RANK_MEMBER_WEIGHT: string;
  CLUSTER_RANK_VELOCITY_WEIGHT: string;
  CLUSTER_RANK_CTR_WEIGHT: string;
  CLUSTER_RANK_STOCK_IMPACT_WEIGHT: string;
  CLUSTER_RANK_TRUST_WEIGHT: string;
  CLUSTER_RANK_RECENCY_DECAY: string;
  CLUSTER_MMR_LAMBDA: string;
  CLUSTER_EXPLORATION_SLOT_COUNT: string;
  CLUSTER_RANK_TOPN_BEFORE_MMR: string;
  CLUSTER_RANK_ENABLED: string;
}

export type ClusterRankingSettingsMap = Record<string, string>;

export interface PreviewRequest {
  weights?: ClusterRankingSettingsMap;
  category?: string;
  windowHours?: number;
  minMembers?: number;
  limit?: number;
}

export const SETTING_LABELS: Record<string, { label: string; min: number; max: number; step: number; help: string }> = {
  CLUSTER_RANK_MEMBER_WEIGHT: {
    label: '멤버 가중치 (memberCount)',
    min: 0, max: 1, step: 0.05,
    help: '기사 개수 많을수록 점수 ↑ (로그 정규화)',
  },
  CLUSTER_RANK_VELOCITY_WEIGHT: {
    label: '가속도 가중치 (1h 신규 멤버)',
    min: 0, max: 1, step: 0.05,
    help: '최근 1시간 새로 들어온 기사 수 — 급부상 캐치',
  },
  CLUSTER_RANK_CTR_WEIGHT: {
    label: '조회수 가중치 (평균 view_count)',
    min: 0, max: 1, step: 0.05,
    help: '멤버 기사 평균 조회수',
  },
  CLUSTER_RANK_STOCK_IMPACT_WEIGHT: {
    label: '종목 임팩트 가중치',
    min: 0, max: 1, step: 0.05,
    help: 'stockTag.relevance × |importance| 합산',
  },
  CLUSTER_RANK_TRUST_WEIGHT: {
    label: '신뢰 매체 보너스 가중치',
    min: 0, max: 1, step: 0.05,
    help: '신뢰 매체 포함 + sourceCount ≥ 3 보너스',
  },
  CLUSTER_RANK_RECENCY_DECAY: {
    label: '시간 감쇠 계수 (per hour)',
    min: 0.01, max: 0.5, step: 0.01,
    help: '예: 0.087 = 12시간 후 35%',
  },
  CLUSTER_MMR_LAMBDA: {
    label: 'MMR λ (관련성↔다양성)',
    min: 0, max: 1, step: 0.05,
    help: '1.0=관련성만, 0.0=다양성만',
  },
  CLUSTER_EXPLORATION_SLOT_COUNT: {
    label: '신규 슬롯 수 (cold-start)',
    min: 0, max: 5, step: 1,
    help: '12개 중 N개를 최근 1h 내 신규 클러스터에 예약',
  },
  CLUSTER_RANK_TOPN_BEFORE_MMR: {
    label: 'MMR 입력 풀 크기',
    min: 10, max: 100, step: 5,
    help: 'top-N을 DB에서 가져와 MMR 재정렬',
  },
};
