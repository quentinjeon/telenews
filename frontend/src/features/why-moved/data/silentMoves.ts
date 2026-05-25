/**
 * F1 Silent Move — 4 패턴 mock 데이터.
 *
 * Sprint 1: mock으로 시안 검증 + 컴포넌트 안정화. Sprint 3에서 backend API
 * (`/api/v1/briefings?type=SILENT_MOVE`) 응답으로 교체 예정.
 *
 * 디자인 브리프 §9.2 yaml을 그대로 TS로 변환.
 * See: Docs/prd/20260525-f1-f2-wow-design-brief-for-claude-design.md §9.2
 *      Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §3.4
 */
export type SilentPattern = 'S1_PEER' | 'S2_NEWS_MUTE' | 'S3_VOLUME_ONLY' | 'S4_ETF';

export interface SilentPeer {
  code: string;
  name: string;
  ret: number; // % return
}

export interface NewsToneBreakdown {
  positive: number;
  negative: number;
  neutral: number;
}

export interface IntradaySpark {
  price: number[];
  volume: number[];
}

export interface SilentMoveData {
  id: string;
  ticker: { code: string; name: string };
  pattern: SilentPattern;
  patternLabel: string; // 'S1 peer 비동조' 등
  headline: string;
  sub: string;
  observations: string[];
  chips: string[];
  timeISO: string; // ISO 8601 + KST
  reviewedAt?: string;
  // 패턴별 페이로드 (선택)
  peers?: SilentPeer[];
  newsTones?: NewsToneBreakdown;
  spark?: IntradaySpark;
  etf?: { code: string; name: string; ret: number };
  self: { code: string; name: string; ret: number; volRatio?: number };
}

export const SILENT_SAMPLES: Record<'S1' | 'S2' | 'S3' | 'S4', SilentMoveData> = {
  S1: {
    id: 'silent-005930-2026-05-25-1142',
    ticker: { code: '005930', name: '삼성전자' },
    pattern: 'S1_PEER',
    patternLabel: 'S1 peer 비동조',
    headline: '왜 안 움직였지?',
    sub: 'peer는 +3.8% 이동, 삼전 +0.2%로 비동조 감지',
    observations: [
      'SK하이닉스 +4.2%, 마이크론 ADR +3.5% (간밤)',
      'KODEX 반도체 +2.1% — 섹터 동조 강세',
      '삼전: +0.2%, 거래량 평소 0.9배 (보통)',
      '동시간대 부정 공시·보도 없음',
      '비동조 원인 미확정 — 외인 매도 누적 가능성',
    ],
    chips: ['peer 비교', '외인 수급', 'DART'],
    timeISO: '2026-05-25T11:42:00+09:00',
    peers: [
      { code: '000660', name: 'SK하이닉스', ret: 4.2 },
      { code: 'MU', name: '마이크론(ADR)', ret: 3.5 },
      { code: 'TIGER반도체', name: 'TIGER 반도체', ret: 2.1 },
    ],
    self: { code: '005930', name: '삼성전자', ret: 0.2, volRatio: 0.9 },
  },
  S2: {
    id: 'silent-005380-2026-05-25-1105',
    ticker: { code: '005380', name: '현대차' },
    pattern: 'S2_NEWS_MUTE',
    patternLabel: 'S2 뉴스 무반응',
    headline: '왜 안 움직였지?',
    sub: '24h 부정 보도 7건에도 가격 +0.1%',
    observations: [
      '오전 9-11시 7개 매체 부정 톤 (리콜 우려 관련)',
      '동시간대 가격 변동: +0.1% / 거래량 평소 1.1배',
      '자동차 섹터 -0.4% — 동조 약함',
      '공시 없음, 매크로 이벤트 없음',
      '비반응 원인 미확정 — 시장 선반영 또는 무관 판단 가능성',
    ],
    chips: ['관련 보도 톤', '섹터 지수', 'DART'],
    timeISO: '2026-05-25T11:05:00+09:00',
    newsTones: { positive: 1, negative: 7, neutral: 3 },
    self: { code: '005380', name: '현대차', ret: 0.1, volRatio: 1.1 },
  },
  S3: {
    id: 'silent-028300-2026-05-25-1330',
    ticker: { code: '028300', name: 'HLB' },
    pattern: 'S3_VOLUME_ONLY',
    patternLabel: 'S3 거래량만',
    headline: '왜 안 움직였지?',
    sub: '거래량 평소 3.2배인데 가격 +0.3%',
    observations: [
      '거래량 z-score +2.8σ (5일 평균 대비)',
      '가격 변동: +0.3% / 일중 변동성 평소와 유사',
      '외인 매수 우위 추정 (거래원 추가 확인 권장)',
      '동시간대 공시·보도 없음',
      '원인 미확정 — 매집 또는 단순 거래 활성화 가능성',
    ],
    chips: ['거래원 보기', '외인 수급', 'DART'],
    timeISO: '2026-05-25T13:30:00+09:00',
    spark: {
      price: [101.0, 101.2, 100.9, 101.1, 101.4, 101.3, 101.5, 101.3],
      volume: [120, 110, 140, 300, 410, 390, 340, 280],
    },
    self: { code: '028300', name: 'HLB', ret: 0.3, volRatio: 3.2 },
  },
  S4: {
    id: 'silent-373220-2026-05-25-1015',
    ticker: { code: '373220', name: 'LG에너지솔루션' },
    pattern: 'S4_ETF',
    patternLabel: 'S4 ETF 이격',
    headline: '왜 안 움직였지?',
    sub: 'TIGER 2차전지 +2.4%, LG엔솔 -0.6% 이격 감지',
    observations: [
      'TIGER 2차전지 +2.4% (오전 강세)',
      'LG엔솔: -0.6%, 거래량 평소 1.0배',
      'POSCO홀딩스 +1.8%, 에코프로비엠 +2.9% — peer 강세',
      '동시간대 LG엔솔 관련 공시·보도 부정 톤 없음',
      '이격 원인 미확정 — 종목별 수급 차이 또는 기관 이탈 가능성',
    ],
    chips: ['섹터 ETF', 'peer 비교', 'DART'],
    timeISO: '2026-05-25T10:15:00+09:00',
    etf: { code: 'TIGER2차전지', name: 'TIGER 2차전지', ret: 2.4 },
    self: { code: '373220', name: 'LG에너지솔루션', ret: -0.6, volRatio: 1.0 },
  },
};
