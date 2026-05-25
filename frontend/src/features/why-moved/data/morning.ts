/**
 * F2 Morning Signal — mock 데이터.
 *
 * Sprint 1: mock으로 시안 검증. Sprint 4에서 backend Morning Curator
 * (`/api/v1/briefings?type=MORNING_SIGNAL`)로 교체.
 *
 * 디자인 브리프 §9.1 yaml을 그대로 TS로 변환.
 * See: Docs/prd/20260525-f1-f2-wow-design-brief-for-claude-design.md §9.1
 *      Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §3.4
 */
export type CatalystTone = 'pos' | 'warn' | 'cold';

export interface MorningCatalyst {
  order: 1 | 2 | 3;
  category: string; // '미국시장 동조' | '실적 발표' | '공시 예정' 등
  title: string;
  summary: string;
  tone: CatalystTone;
  clusterId?: number; // backend article_clusters.id — 관련 AI 분석글 매칭용 (D Surface 3)
}

export interface MorningData {
  date: string; // 2026-05-25
  weekday: string; // '월'
  display: string; // '5월 25일 (월)'
  topCatalysts: [MorningCatalyst, MorningCatalyst, MorningCatalyst];
  dautionOfTheDay: string;
  sentAt: string; // '08:30'
  reviewedAt?: string;
  watchlistSize: number;
}

export const MORNING_SAMPLE: MorningData = {
  date: '2026-05-25',
  weekday: '월',
  display: '5월 25일 (월)',
  topCatalysts: [
    {
      order: 1,
      category: '미국시장 동조',
      title: '갭상승 가능성',
      summary: '엔비디아 +3.4% → SK하이닉스 갭+ 예상',
      tone: 'pos',
      clusterId: 8821,
    },
    {
      order: 2,
      category: '실적 발표',
      title: '장 후 NAVER 발표',
      summary: '16:30, 컨센서스 영익 4,250억',
      tone: 'warn',
      clusterId: 8847,
    },
    {
      order: 3,
      category: '공시 예정',
      title: 'HLB 임시주총',
      summary: '13:00 — CB 발행 의안',
      tone: 'cold',
      clusterId: 8853,
    },
  ],
  dautionOfTheDay:
    '반도체 갭상승 시 단기 차익실현 매물 가능. 전일 외인 순매수 1,820억.',
  sentAt: '08:30',
  reviewedAt: '08:28',
  watchlistSize: 5,
};

/**
 * 최근 30일 morning signal 리스트 — DailyDigestPage 좌측 navigator용.
 */
export const DIGEST_HISTORY: Array<{ date: string; display: string; oneLine: string }> = [
  { date: '2026-05-23', display: '5/23 금', oneLine: 'FOMC 의사록 + 반도체 매수세' },
  { date: '2026-05-22', display: '5/22 목', oneLine: '엔화 약세 + 자동차 강세' },
  { date: '2026-05-21', display: '5/21 수', oneLine: '국채 금리 급등 + 성장주 약세' },
  { date: '2026-05-20', display: '5/20 화', oneLine: 'AI 컨퍼런스 + 2차전지 약세' },
];
