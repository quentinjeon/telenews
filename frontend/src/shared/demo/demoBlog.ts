import type { BlogListResponse, BlogPostSummary } from '@/entities/blog';

const NOW = new Date('2026-05-23T09:00:00+09:00').toISOString();

const POSTS: BlogPostSummary[] = [
  {
    trace_id: 'demo-trace-001',
    started_at: NOW,
    ended_at: NOW,
    cluster_id: 9_001,
    cluster_category: 'STOCK',
    disclosure_type: '주요사항보고서',
    impact_direction: 'UP',
    angle: 'HBM 슈퍼사이클',
    est_value: '+3.2%',
    content_excerpt:
      '삼성전자가 HBM4 양산을 본격화하면서 엔비디아 차세대 GPU 공급이 확정되었습니다. 평택 P3 라인 1.4조원 시설 투자 공시까지 동반되며, 분봉 임팩트는 +3.2% / 거래량 4.1배로 확인됩니다.',
    mirror_url: null,
    x_thread_url: null,
    telegram_message_id: null,
    reward_usdc: null,
    reward_views: 1248,
  },
  {
    trace_id: 'demo-trace-002',
    started_at: NOW,
    ended_at: NOW,
    cluster_id: 9_003,
    cluster_category: 'STOCK',
    disclosure_type: '단일판매·공급계약체결',
    impact_direction: 'UP',
    angle: '이차전지 장기 수주',
    est_value: '+2.7%',
    content_excerpt:
      '에코프로비엠이 GM 향 27조원 장기 공급계약을 체결했습니다. 자기자본 대비 3.2배 규모의 계약으로, 2026~2032년 양산 가시성이 한층 높아졌습니다. LG에너지솔루션의 ESS 8.7GWh 수주와 함께 이차전지 밸류체인 동반 강세가 관찰됩니다.',
    mirror_url: null,
    x_thread_url: null,
    telegram_message_id: null,
    reward_usdc: null,
    reward_views: 872,
  },
  {
    trace_id: 'demo-trace-003',
    started_at: NOW,
    ended_at: NOW,
    cluster_id: 9_004,
    cluster_category: 'CRYPTO',
    disclosure_type: null,
    impact_direction: 'UP',
    angle: 'ETF 수급',
    est_value: '+5.1%',
    content_excerpt:
      '비트코인 현물 ETF로의 자금 유입이 4주 연속 플러스를 유지하면서 비트코인이 11만 달러를 돌파했습니다. 같은 기간 이더리움 ETF 누적 유입도 30억 달러를 돌파해, 두 자산 모두 기관 수급이 본격화되는 모습입니다.',
    mirror_url: null,
    x_thread_url: null,
    telegram_message_id: null,
    reward_usdc: null,
    reward_views: 1574,
  },
  {
    trace_id: 'demo-trace-004',
    started_at: NOW,
    ended_at: NOW,
    cluster_id: 9_005,
    cluster_category: 'TECH',
    disclosure_type: '자기주식취득결정',
    impact_direction: 'UP',
    angle: '주주환원 + 턴어라운드',
    est_value: '+1.8%',
    content_excerpt:
      '카카오가 신규 CEO 체제에서 첫 분기 흑자전환에 성공하면서 동시에 3,000억원 규모 자기주식 취득을 결정했습니다. 광고 매출 회복과 구조조정 일단락이 맞물려 시장은 본격 턴어라운드로 해석하고 있습니다.',
    mirror_url: null,
    x_thread_url: null,
    telegram_message_id: null,
    reward_usdc: null,
    reward_views: 643,
  },
];

export function getDemoBlogList(limit = 12, offset = 0): BlogListResponse {
  return {
    data: POSTS.slice(offset, offset + limit),
    total: POSTS.length,
    limit,
    offset,
  };
}
