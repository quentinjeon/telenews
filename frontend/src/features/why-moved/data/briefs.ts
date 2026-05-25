// Why Moved? · Brief data + label tokens
// Ported verbatim from claude.ai/design bundle (telenews-design-system).
// Source: ui_kits/why-moved/_shared/wm-data.jsx — DO NOT diverge tones/copy
// without updating the design canon.

export type CauseKey =
  | "공시"
  | "보도"
  | "매크로"
  | "섹터"
  | "수급"
  | "복합"
  | "이유미확정";

export type ImpactKey = "긍정" | "부정" | "중립" | "주의" | "관찰";

export type LabelTone =
  | "blue"
  | "purple"
  | "steel"
  | "olive"
  | "sand"
  | "ink"
  | "gray"
  | "teal"
  | "red"
  | "amber";

export interface LabelMeta {
  emoji: string;
  tone: LabelTone;
  dashed?: boolean;
}

export interface ToneSpec {
  bg: string;
  fg: string;
  border: string;
}

export interface BriefAction {
  label: string;
  kind: "outline" | "primary";
  href?: string;
}

export interface BriefData {
  id: string;
  label: string;
  ticker: { code: string; name: string };
  sentDir: "up" | "down" | "flat";
  movement: string;
  bullets: string[];
  cause: CauseKey[];
  impact: ImpactKey;
  marketLine?: string | null;
  reportLine?: string;
  actions: BriefAction[];
  timeISO: string;
  aiSubcopy?: string;
}

// ─── Cause labels ──────────────────────────────────────────────
export const CAUSE_LABELS: Record<CauseKey, LabelMeta> = {
  공시: { emoji: "📑", tone: "blue" },
  보도: { emoji: "📰", tone: "purple" },
  매크로: { emoji: "🌐", tone: "steel" },
  섹터: { emoji: "🏷", tone: "olive" },
  수급: { emoji: "📊", tone: "sand" },
  복합: { emoji: "🔗", tone: "ink" },
  이유미확정: { emoji: "❓", tone: "gray", dashed: true },
};

// ─── Impact labels ─────────────────────────────────────────────
export const IMPACT_LABELS: Record<ImpactKey, LabelMeta> = {
  긍정: { emoji: "✅", tone: "teal" },
  부정: { emoji: "🔻", tone: "red" },
  중립: { emoji: "—", tone: "gray" },
  주의: { emoji: "⚠️", tone: "amber" },
  관찰: { emoji: "🔍", tone: "gray", dashed: true },
};

// ─── OKLCH tone palette — all chroma ≤ 0.10 (Trustworthy & Calm) ─
export const LABEL_TONES: Record<LabelTone, ToneSpec> = {
  blue: {
    bg: "oklch(0.96 0.02 250)",
    fg: "oklch(0.44 0.08 250)",
    border: "oklch(0.88 0.03 250)",
  },
  purple: {
    bg: "oklch(0.96 0.02 300)",
    fg: "oklch(0.45 0.08 295)",
    border: "oklch(0.88 0.03 295)",
  },
  steel: {
    bg: "oklch(0.96 0.01 235)",
    fg: "oklch(0.46 0.04 235)",
    border: "oklch(0.88 0.02 235)",
  },
  olive: {
    bg: "oklch(0.96 0.02 110)",
    fg: "oklch(0.46 0.08 110)",
    border: "oklch(0.88 0.03 110)",
  },
  sand: {
    bg: "oklch(0.96 0.02 70)",
    fg: "oklch(0.46 0.07 60)",
    border: "oklch(0.88 0.03 65)",
  },
  ink: {
    bg: "oklch(0.95 0.005 250)",
    fg: "oklch(0.30 0.02 250)",
    border: "oklch(0.86 0.01 250)",
  },
  gray: {
    bg: "oklch(0.96 0 0)",
    fg: "oklch(0.46 0 0)",
    border: "oklch(0.86 0 0)",
  },
  teal: {
    bg: "oklch(0.95 0.03 180)",
    fg: "oklch(0.43 0.08 180)",
    border: "oklch(0.87 0.04 180)",
  },
  red: {
    bg: "oklch(0.95 0.03 27)",
    fg: "oklch(0.50 0.14 27)",
    border: "oklch(0.87 0.05 27)",
  },
  amber: {
    bg: "oklch(0.96 0.04 80)",
    fg: "oklch(0.48 0.10 70)",
    border: "oklch(0.88 0.05 75)",
  },
};

// Korean convention: up=red, down=blue (NOT the western opposite).
// Surfaced as design-system colors that the BriefMessage paints the ticker.
export const SENT_COLORS = {
  up: "oklch(0.55 0.18 27)", // red
  down: "oklch(0.50 0.16 250)", // blue
  flat: "var(--muted-foreground)",
} as const;

export function labelKo(key: string): string {
  if (key === "이유미확정") return "이유 미확정";
  return key;
}

// ─── 4 specimen briefs (verbatim from design brief §5.2) ──────
export const BRIEFS: Record<"A" | "B" | "C" | "D", BriefData> = {
  A: {
    id: "A",
    label: "A · 가격 + 거래량",
    ticker: { code: "005930", name: "삼성전자" },
    sentDir: "down",
    movement: "장중 -3.2%, 거래량 평소 2.8배",
    bullets: [
      "통계적 이상 변동 감지 (5일 변동성의 2.4σ)",
      "반도체 섹터 -1.8% 동조 약세",
      "오전 9-11시 6개 매체 부정 톤 보도 집중",
      "공시 없음. 원인: 보도 + 섹터 동조 복합 추정",
      "단기 추가 변동 주의, 외인 수급 확인 권장",
    ],
    cause: ["보도", "섹터"],
    impact: "주의",
    marketLine: "KOSPI -0.4%, 반도체 -1.8%",
    reportLine: "보도 6건 (매경1·한경2·연합1·서경1·이데1), 부정 톤",
    actions: [
      { label: "관련 보도 검색", kind: "outline" },
      { label: "섹터 지수", kind: "outline" },
    ],
    timeISO: "2026-05-25 14:32",
  },
  B: {
    id: "B",
    label: "B · 공시 단독",
    ticker: { code: "028300", name: "HLB" },
    sentDir: "down",
    movement: "전환사채 1,000억원 발행 결정 — 단기 희석 가능성",
    bullets: [
      "5/25 14:32 공시 — 무기명 무보증 CB 1,000억원",
      "전환가액 78,500원, 만기 2031년",
      "운영자금 700억 + 시설자금 300억",
      "전환 시 신주 약 127만주 (발행주식 대비 0.02%)",
      "희석 영향 제한적, CB 발행 자체는 단기 부정 신호",
    ],
    cause: ["공시"],
    impact: "주의",
    marketLine: "장중 -2.1%, 거래량 평소 1.5배",
    actions: [{ label: "DART 원문 보기", kind: "outline" }],
    timeISO: "2026-05-25 14:35",
  },
  C: {
    id: "C",
    label: "C · 통합 (공시+보도+섹터)",
    ticker: { code: "373220", name: "LG에너지솔루션" },
    sentDir: "up",
    movement: "장중 +4.5% — 신규 수주 공시 + 매체 일제 호평",
    bullets: [
      "14:00 공시 — GM과 LFP 배터리 5조원 공급 계약",
      "직후 1시간 매체 8건 일제 보도 (긍정 톤)",
      "2차전지 섹터 +2.1% 동조 강세 가세",
      "거래량 평소 3.4배, 외인 매수 우위 추정",
      "단기 모멘텀 지속 가능성, 다만 단기 과열 주의",
    ],
    cause: ["공시", "보도", "섹터"],
    impact: "긍정",
    marketLine: "KOSPI +0.6%, 2차전지 +2.1%",
    actions: [
      { label: "DART 원문", kind: "outline" },
      { label: "관련 보도", kind: "outline" },
    ],
    timeISO: "2026-05-25 15:08",
  },
  D: {
    id: "D",
    label: "D · 이유 미확정 (★ 정직 모먼트)",
    ticker: { code: "005380", name: "현대차" },
    sentDir: "down",
    movement: "장중 -2.8%, 그러나 명확한 원인 발견 못 함",
    bullets: [
      "통계적 이상 변동 감지 (2.1σ)",
      "자동차 섹터는 -0.3%로 동조 없음",
      "동시간대 공시·보도 부족 (보도 1건, 톤 중립)",
      "알려진 매크로 이벤트도 없음",
      "원인 확인을 위해 추가 정보 필요",
    ],
    cause: ["이유미확정"],
    impact: "관찰",
    marketLine: null,
    actions: [
      { label: "DART 검색", kind: "outline" },
      { label: "네이버 종목 뉴스", kind: "outline" },
    ],
    timeISO: "2026-05-25 13:50",
    aiSubcopy: "추측을 강요하지 않습니다.",
  },
};
