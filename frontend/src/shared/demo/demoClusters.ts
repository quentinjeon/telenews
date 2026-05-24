import type { TrendingCluster } from '@/entities/cluster';

const NOW = new Date('2026-05-23T09:00:00+09:00').toISOString();

export const DEMO_TRENDING_CLUSTERS: TrendingCluster[] = [
  {
    id: 9_001,
    label: '엔비디아 HBM4 공급망 — 삼성·SK 동반 수혜',
    representativeArticleId: 900_000,
    representativeTitle: '삼성전자, HBM4 양산 본격화…엔비디아 공급 확정',
    representativeSummary:
      'HBM4 양산 라인이 평택 P3 에서 본격 가동되며 엔비디아 차세대 GPU 공급이 확정됐다. SK하이닉스도 12-Hi 공급계약을 체결했다.',
    category: 'STOCK',
    categoryDisplayName: '주식',
    contentType: 'NEWS',
    memberCount: 14,
    sourceCount: 9,
    avgImportance: 88,
    hasTrustedSource: true,
    firstSeenAt: NOW,
    lastUpdatedAt: NOW,
    trendingScore: 0.94,
    topSourceNames: ['한국경제', '매일경제', 'Bloomberg'],
    aiHook: '메모리 HBM 사이클 슈퍼사이클 진입 신호 — 삼성·SK 동시 호재',
    intradayImpact: {
      priceChangePct: 3.2,
      volumeAmplification: 4.1,
      peakVolumeMinute: 9,
      impactDirection: 'UP',
      impactScore: 0.86,
      memberSampleSize: 12,
      windowMinutes: 60,
      updatedAt: NOW,
    },
  },
  {
    id: 9_002,
    label: '연준 6월 인하 베팅 가속 — 인하 확률 76%',
    representativeArticleId: 900_004,
    representativeTitle: '미 연준, 6월 FOMC에서 25bp 인하 가능성 76%로 상승',
    representativeSummary:
      'CME FedWatch 기준 인하 확률이 한 주 만에 18%p 상승. PCE 둔화·고용지표 둔화 영향. 신흥국 자산 선호 회복.',
    category: 'GLOBAL',
    categoryDisplayName: '해외',
    contentType: 'NEWS',
    memberCount: 11,
    sourceCount: 7,
    avgImportance: 82,
    hasTrustedSource: true,
    firstSeenAt: NOW,
    lastUpdatedAt: NOW,
    trendingScore: 0.88,
    topSourceNames: ['Reuters', 'Bloomberg', '연합뉴스'],
    aiHook: '연준 피벗 기대 강화 — 신흥국·기술주 동시 강세 가능',
    intradayImpact: {
      priceChangePct: 1.4,
      volumeAmplification: 2.3,
      peakVolumeMinute: 22,
      impactDirection: 'UP',
      impactScore: 0.71,
      memberSampleSize: 9,
      windowMinutes: 60,
      updatedAt: NOW,
    },
  },
  {
    id: 9_003,
    label: '이차전지 — GM 대규모 양극재 장기계약',
    representativeArticleId: 900_009,
    representativeTitle: '에코프로비엠, 2분기 수주 잔고 27조원…사상 최대',
    representativeSummary:
      '에코프로비엠 GM 향 27조원 장기계약 + LG에너지솔루션 ESS 8.7GWh 신규 수주. 이차전지 밸류체인 동반 강세.',
    category: 'STOCK',
    categoryDisplayName: '주식',
    contentType: 'NEWS',
    memberCount: 9,
    sourceCount: 6,
    avgImportance: 78,
    hasTrustedSource: true,
    firstSeenAt: NOW,
    lastUpdatedAt: NOW,
    trendingScore: 0.82,
    topSourceNames: ['머니투데이', '전자신문', 'DART'],
    aiHook: '이차전지 수주 모멘텀 회복 — 양극재·셀 동반 강세',
  },
  {
    id: 9_004,
    label: '비트코인 11만 달러 + ETF 자금 유입 가속',
    representativeArticleId: 900_003,
    representativeTitle: '비트코인 11만 달러 돌파…ETF 유입 한 주 22억 달러',
    representativeSummary:
      '현물 ETF 4주 연속 순유입. BlackRock IBIT 누적 운용액 35억 달러 돌파. 이더리움 ETF 도 누적 30억 달러 돌파.',
    category: 'CRYPTO',
    categoryDisplayName: '암호화폐',
    contentType: 'NEWS',
    memberCount: 7,
    sourceCount: 5,
    avgImportance: 80,
    hasTrustedSource: true,
    firstSeenAt: NOW,
    lastUpdatedAt: NOW,
    trendingScore: 0.78,
    topSourceNames: ['Bloomberg', 'CoinDesk'],
    aiHook: '현물 ETF 자금 누적 유입 — 매크로·기관 수급 동시 신호',
  },
  {
    id: 9_005,
    label: '카카오 자기주식 3,000억 + 흑자전환',
    representativeArticleId: 900_008,
    representativeTitle: '카카오, 신규 CEO 체제 첫 분기 흑자전환',
    representativeSummary:
      '구조조정 일단락 + 광고 매출 회복으로 1분기 흑자전환. 자기주식 3,000억 (발행주식 1.2%) 취득 결정.',
    category: 'TECH',
    categoryDisplayName: 'IT/기술',
    contentType: 'NEWS',
    memberCount: 6,
    sourceCount: 4,
    avgImportance: 70,
    hasTrustedSource: true,
    firstSeenAt: NOW,
    lastUpdatedAt: NOW,
    trendingScore: 0.71,
    topSourceNames: ['전자신문', 'DART'],
    aiHook: '카카오 주주환원 + 실적 턴어라운드 동시 신호',
  },
];

export function getDemoTrendingClusters(category?: string, limit = 12) {
  let filtered = DEMO_TRENDING_CLUSTERS;
  if (category) {
    filtered = filtered.filter((c) => c.category === category);
  }
  return {
    success: true as const,
    data: filtered.slice(0, limit),
    error: null,
    timestamp: new Date().toISOString(),
  };
}
