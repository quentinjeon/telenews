/**
 * /preview/wow-moments — PO Working Doc showcase
 *
 * Faithful port of the design bundle's `wm_PO_wow_moments.html` (PO doc that
 * organizes the 4 wow-moment candidates F1~F4 into AHA/DAILY/DEEP/VIRAL
 * categories with mockups, a 6-month roadmap, and open questions).
 *
 * The design bundle URL was 404 at implementation time, so the content here
 * is sourced directly from the integration PRD:
 *   Docs/prd/20260525-wow-moments-integration-prd.md
 *
 * Coordination note: F1~F4 backend + their /me/* routes (daily-digest,
 * thesis-report, diary/*, settings) are owned by another developer per
 * PRD §14.1. This page is *visual showcase only* and does not extend
 * BriefMessage's `variant` prop (also reserved for the other dev). When
 * the real components ship, swap the inline mocks here for live imports.
 */
import type { Metadata } from "next";
import Link from "next/link";
import { AdminOnly } from "@/shared/components/auth/RoleGate";

export const metadata: Metadata = {
  title: "Wow Moments — PO Working Doc — TeleNews",
};

type Category = "AHA" | "DAILY" | "DEEP" | "VIRAL";
type Priority = "P0" | "P1" | "P2";

interface FeatureMeta {
  id: "F1" | "F2" | "F3" | "F4";
  title: string;
  category: Category;
  priority: Priority;
  oneLiner: string;
  successHypothesis: string;
}

const FEATURES: FeatureMeta[] = [
  {
    id: "F1",
    title: "왜 안 움직였지? (Silent Move Alert)",
    category: "AHA",
    priority: "P0",
    oneLiner:
      "peer가 움직였는데 내 종목은 안 움직일 때 4가지 silent 패턴 중 하나로 알린다.",
    successHypothesis: "주 1–2회 알림 · 트리거 절반의 호기심",
  },
  {
    id: "F2",
    title: "내일의 시그널 (Morning Signal · 08:30)",
    category: "DAILY",
    priority: "P0",
    oneLiner:
      "매일 08:30 KST, 내 관심종목 5개의 오늘 catalysts를 5줄로. 미장 동조 · 오늘 일정 · 어제 잔여 + AI가 고른 주의 1가지.",
    successHypothesis: "D1 retention +15pp",
  },
  {
    id: "F3",
    title: "투자 가설 트래커 (Thesis Tracker)",
    category: "DEEP",
    priority: "P1",
    oneLiner:
      '종목 추가 시 "왜 샀어요?" 1줄을 받고, 이후 모든 brief에 가설 강화/약화 라벨이 inline으로 붙는다. 일요일 21:00 weekly 가설 변화 리포트.',
    successHypothesis: "쓸수록 가치 ↑ · 정직 브랜드 강화",
  },
  {
    id: "F4",
    title: "포트폴리오 다이어리 (Portfolio Diary)",
    category: "VIRAL",
    priority: "P2",
    oneLiner:
      "매일 15:30 마감 후 카드 1장. 일요일 weekly recap. 12/31 Spotify Wrapped식 yearly.",
    successHypothesis: "공유 → 신규 유입 채널",
  },
];

const CATEGORY_META: Record<
  Category,
  { question: string; essence: string; color: string }
> = {
  AHA: {
    question: '"헐, 이런 걸 알려준다고?"',
    essence: "정보의 새로운 각도. 기존 인지를 뒤집는 순간.",
    color: "oklch(0.55 0.18 27)",
  },
  DAILY: {
    question: '"이거 매일 받으면 좋겠다"',
    essence: "습관화. 특정 시간에 기다려지는 것. retention 엔진.",
    color: "oklch(0.55 0.10 178)",
  },
  DEEP: {
    question: '"쓸수록 똑똑해진다"',
    essence: "시간이 지날수록 가치 누적. 메타인지 · 개인 history.",
    color: "oklch(0.50 0.16 250)",
  },
  VIRAL: {
    question: '"이거 친구한테 보여주고 싶다"',
    essence: "한 장의 카드로 정체성·재미·신뢰. 공유 → 신규 유입.",
    color: "oklch(0.50 0.16 295)",
  },
};

export default function WowMomentsPage() {
  // PRD: Docs/prd/20260525-roles-and-tenancy-prd.md §5 — strategic doc
  // (roadmap + open questions) is ADMIN-only. Non-admin lands on /preview
  // with a toast.
  return (
    <AdminOnly>
      <div className="mx-auto max-w-5xl px-4 py-10 md:px-6">
        <Eyebrow />
        <Tldr />
        <CeilingSection />
        <FrameworkSection />
        <FeatureGrid />
        <F1Mockup />
        <F2Mockup />
        <F3Mockup />
        <F4Mockup />
        <RoadmapSection />
        <OpenQuestions />
        <Footer />
      </div>
    </AdminOnly>
  );
}

// ─── Eyebrow ─────────────────────────────────────────────────
function Eyebrow() {
  return (
    <header className="mb-8 flex flex-col gap-2">
      <span className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        <span aria-hidden="true">📡</span>
        TeleNews · PO Working Doc · 2026-05-25
      </span>
      <h1 className="text-3xl font-bold tracking-tight md:text-4xl">
        Wow Moments — 4가지 카테고리 × F1~F4
      </h1>
      <p className="max-w-3xl text-sm text-muted-foreground md:text-base">
        Why Moved? wedge가 <em>움직임을 설명하는</em> reactive 제품이라면, 이
        문서는 그 위에 4가지 wow를 얹어 <strong>매일 기다려지는</strong>{" "}
        제품으로 만드는 전략을 정리합니다. 출처:{" "}
        <code className="rounded bg-muted px-1.5 py-0.5 text-xs">
          Docs/prd/20260525-wow-moments-integration-prd.md
        </code>
      </p>
    </header>
  );
}

// ─── TLDR ────────────────────────────────────────────────────
function Tldr() {
  return (
    <section className="mb-10 rounded-2xl border border-border bg-muted/40 p-6">
      <p className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
        TL;DR
      </p>
      <p className="mt-2 text-lg font-semibold leading-snug md:text-xl">
        wow는 한 종류가 아니다. AHA · DAILY · DEEP · VIRAL 네 카테고리가
        retention 곡선의 다른 구간을 잡는다 — 그래서 4가지 후보를{" "}
        <em>동시에</em> 시작하지 않고 <strong>순서로 쌓는다</strong>.
      </p>
      <p className="mt-3 text-sm text-muted-foreground">
        전략적 순서: <strong>F2 (Daily)</strong> 먼저 → <strong>F1 (AHA)</strong>{" "}
        → <strong>F3 (Deep)</strong> → <strong>F4 (Viral)</strong>
      </p>
    </section>
  );
}

// ─── Ceilings ────────────────────────────────────────────────
function CeilingSection() {
  const ceilings = [
    {
      title: "Reactive only · proactive 없음",
      detail: "트리거가 없는 날엔 침묵. retention 곡선이 평탄해진다.",
      fix: "→ F2 morning signal이 잡는다",
    },
    {
      title: "Daily ritual 부재",
      detail: "09:00 직전 5분을 못 잡고 있다. 출근길 차트앱에 밀린다.",
      fix: "→ F2 08:30 발송으로 시간 ritual 점유",
    },
    {
      title: "메타인지 zero",
      detail: '사용자가 "왜 샀는지" 잊는다. AI도 추적 안 함.',
      fix: "→ F3 thesis tracker가 시간을 가치로 바꾼다",
    },
  ];
  return (
    <section className="mb-10">
      <SectionHeader
        eyebrow="현재 wedge의 3가지 ceiling"
        title="지금 무엇이 retention을 누르는가"
      />
      <div className="grid gap-3 md:grid-cols-3">
        {ceilings.map((c, i) => (
          <div
            key={i}
            className="rounded-xl border border-border bg-card p-5"
            style={{
              boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.06)",
            }}
          >
            <div className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
              Ceiling {i + 1}
            </div>
            <div className="mt-1.5 text-base font-bold tracking-tight">
              {c.title}
            </div>
            <p className="mt-2 text-sm text-muted-foreground">{c.detail}</p>
            <p className="mt-3 text-sm font-medium" style={{ color: "oklch(0.50 0.16 250)" }}>
              {c.fix}
            </p>
          </div>
        ))}
      </div>
    </section>
  );
}

// ─── Framework ───────────────────────────────────────────────
function FrameworkSection() {
  return (
    <section className="mb-10">
      <SectionHeader
        eyebrow="Framework"
        title="wow의 4가지 카테고리 — retention 곡선의 서로 다른 구간"
      />
      <div className="grid gap-3 md:grid-cols-2">
        {(Object.keys(CATEGORY_META) as Category[]).map((cat) => {
          const meta = CATEGORY_META[cat];
          const owner = FEATURES.find((f) => f.category === cat);
          return (
            <div
              key={cat}
              className="rounded-xl border border-border bg-card p-5"
              style={{ boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.06)" }}
            >
              <div className="flex items-center gap-2">
                <span
                  className="rounded-md px-2 py-1 text-xs font-bold tracking-wider"
                  style={{
                    background: `${meta.color.replace(") ", " / 0.10)").replace("oklch(", "oklch(")}`,
                    color: meta.color,
                  }}
                >
                  {cat}
                </span>
                {owner ? (
                  <span className="text-xs text-muted-foreground">
                    → {owner.id} ({owner.priority})
                  </span>
                ) : null}
              </div>
              <p className="mt-3 text-base font-semibold tracking-tight">
                {meta.question}
              </p>
              <p className="mt-1 text-sm text-muted-foreground">
                {meta.essence}
              </p>
            </div>
          );
        })}
      </div>
    </section>
  );
}

// ─── Feature grid ────────────────────────────────────────────
function FeatureGrid() {
  return (
    <section className="mb-12">
      <SectionHeader
        eyebrow="Features"
        title="각 카테고리에 후보 하나씩 (P0 → P2 순서)"
      />
      <div className="grid gap-3 md:grid-cols-2">
        {FEATURES.map((f) => {
          const cat = CATEGORY_META[f.category];
          return (
            <a
              key={f.id}
              href={`#${f.id.toLowerCase()}`}
              className="group rounded-xl border border-border bg-card p-5 transition-shadow hover:shadow-md"
              style={{ boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.06)" }}
            >
              <div className="flex items-center gap-2">
                <span
                  className="inline-flex h-6 items-center rounded-md px-2 text-xs font-bold tracking-wider"
                  style={{
                    background: "oklch(0.96 0 0)",
                    color: cat.color,
                  }}
                >
                  {f.id} · {f.category}
                </span>
                <PriorityChip priority={f.priority} />
              </div>
              <p className="mt-3 text-base font-bold tracking-tight">
                {f.title}
              </p>
              <p className="mt-2 text-sm text-muted-foreground">
                {f.oneLiner}
              </p>
              <p
                className="mt-3 text-xs font-medium"
                style={{ color: cat.color }}
              >
                {f.successHypothesis}
              </p>
            </a>
          );
        })}
      </div>
    </section>
  );
}

function PriorityChip({ priority }: { priority: Priority }) {
  const tone =
    priority === "P0"
      ? "oklch(0.58 0.16 28)"
      : priority === "P1"
        ? "oklch(0.72 0.13 85)"
        : "oklch(0.65 0 0)";
  return (
    <span
      className="inline-flex h-6 items-center rounded-md px-2 text-xs font-bold tracking-wider"
      style={{
        background: "oklch(0.97 0 0)",
        color: tone,
        border: `1px solid ${tone.replace(") ", " / 0.30)")}`,
      }}
    >
      {priority}
    </span>
  );
}

// ─── F1 Mockup: Silent Move ──────────────────────────────────
function F1Mockup() {
  return (
    <FeatureSection id="f1" feature={FEATURES[0]}>
      <p className="mb-4 text-sm text-muted-foreground">
        장중 11:42. SK하이닉스 +4.2%, 마이크론 ADR +3.5%, KODEX 반도체 +2.1%.
        그런데 내 보유 종목 <strong>삼성전자는 +0.2%</strong>. 비동조 감지.
      </p>
      <TelegramMockup
        botName="TeleNews Brief"
        timeStr="11:42"
        title="📡 Silent Move · 🔍 관찰"
        headline="[삼성전자] 005930 — 왜 안 움직였지?"
        subhead="peer는 +3.8% 이동, 삼전 +0.2%로 비동조 감지"
        bullets={[
          "SK하이닉스 +4.2%, 마이크론 ADR +3.5% (간밤)",
          "KODEX 반도체 +2.1% — 섹터 동조 강세",
          "삼전: +0.2%, 거래량 평소 0.9배 (보통)",
          "동시간대 부정 공시·보도 없음",
          "비동조 원인 미확정 — 외인 매도 누적 가능성",
        ]}
        actions={["peer 비교", "외인 수급", "DART"]}
      />
      <PatternsTable />
    </FeatureSection>
  );
}

function PatternsTable() {
  const rows = [
    {
      id: "S1",
      name: "Peer 비동조",
      rule: "peer 그룹 평균 |z| > 1.5 ∧ 내 종목 |z| < 0.5",
    },
    {
      id: "S2",
      name: "부정 뉴스 무반응",
      rule: "24h 부정 톤 보도 ≥ 6건 ∧ 가격 변동 ±0.5% 이내",
    },
    {
      id: "S3",
      name: "거래량만 폭증",
      rule: "거래량 z > 2.5 ∧ 가격 변동 ±0.5% 이내 → 매집 가능성",
    },
    {
      id: "S4",
      name: "섹터 ETF 이격",
      rule: "섹터 ETF 변동 |z| > 1.5 ∧ 내 종목 |z| < 0.5",
    },
  ];
  return (
    <div className="mt-4 rounded-xl border border-border bg-muted/30 p-4">
      <p className="mb-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        4가지 Silent 패턴 (PRD §6.2)
      </p>
      <ul className="flex flex-col divide-y divide-border text-sm">
        {rows.map((r) => (
          <li key={r.id} className="flex gap-3 py-2">
            <span className="w-8 shrink-0 font-mono text-xs text-muted-foreground">
              {r.id}
            </span>
            <span className="w-32 shrink-0 font-semibold">{r.name}</span>
            <span className="text-muted-foreground">{r.rule}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

// ─── F2 Mockup: Morning Signal ────────────────────────────────
function F2Mockup() {
  return (
    <FeatureSection id="f2" feature={FEATURES[1]}>
      <p className="mb-4 text-sm text-muted-foreground">
        매일 08:30 KST. 출근길 5분, 핸드폰에 오늘 봐야 할 것 3가지 + 주의
        1가지가 도착합니다. <strong>전략적 순서 #1</strong> — daily ritual
        부재가 가장 큰 ceiling이라.
      </p>
      <TelegramMockup
        botName="TeleNews Brief"
        timeStr="08:30"
        title="🌅 Morning Signal · 월 · 05.25"
        headline="오늘 09:00 전 봐야 할 3가지"
        bullets={[
          "① 미국시장 동조 · 갭상승 가능성 — 엔비디아 +3.4% → SK하이닉스 갭+ 예상",
          "② 실적 발표 · 장 후 — NAVER 16:30, 컨센서스 영익 4,250억",
          "③ 공시 예정 — HLB 임시주총 13:00, CB 발행 의안",
        ]}
        extraBlock={{
          label: "🎯 오늘의 주의 1가지",
          body: "반도체 갭상승 시 단기 차익실현 매물 가능. 전일 외인 순매수 1,820억.",
        }}
      />
      <div className="mt-4 grid gap-2 text-xs md:grid-cols-3">
        <StatPill label="발송 시각" value="08:30 KST 정시" />
        <StatPill label="목표" value="D1 retention +15pp" />
        <StatPill label="비용 (100명)" value="≈ $0.10/일 폴백" />
      </div>
    </FeatureSection>
  );
}

// ─── F3 Mockup: Thesis Tracker ────────────────────────────────
function F3Mockup() {
  return (
    <FeatureSection id="f3" feature={FEATURES[2]}>
      <p className="mb-4 text-sm text-muted-foreground">
        종목 추가 시 1줄 thesis를 받고, 이후 모든 brief에 가설 강화/약화
        라벨이 자동으로 붙습니다. 4주간 누적 약화가 3회 이상이면{" "}
        <strong>⚠ 재고 필요</strong> 라벨 — 단언이 아니라{" "}
        <em>&quot;직접 다시 봐주세요&quot;</em>의 정중한 권유 (PRD §7.4).
      </p>
      <div className="grid gap-4 md:grid-cols-2">
        <MockCard title="Thesis 입력 카드">
          <div className="text-xs text-muted-foreground">
            왜 이 종목을 관심에 넣으셨어요? (선택)
          </div>
          <div className="mt-2 rounded-lg border border-border bg-background p-3 text-sm leading-relaxed">
            HBM 수요 폭증 수혜, AI 데이터센터 capex 계속 늘 것
          </div>
          <div className="mt-3 flex flex-wrap gap-1.5">
            {["HBM", "AI capex", "데이터센터"].map((k) => (
              <ThesisChip key={k} label={k} tone="cold" />
            ))}
            <span className="self-center text-xs text-muted-foreground">
              AI가 키워드 자동 추출
            </span>
          </div>
        </MockCard>
        <MockCard title="Brief 하단 — Inline 가설 라벨">
          <div className="rounded-lg border border-border bg-muted/30 p-3 text-sm">
            …(brief 본문)…
          </div>
          <div className="mt-3 flex items-center justify-between border-t border-border pt-3">
            <span className="text-xs text-muted-foreground">
              내 가설 영향도
            </span>
            <ThesisDeltaMock label="▲ 강화" tone="pos" conf={0.82} />
          </div>
          <p className="mt-2 text-xs text-muted-foreground">
            “HBM3E 양산은 직접적 강화 시그널”
          </p>
        </MockCard>
        <MockCard title="Weekly 리포트 (일요일 21:00)" full>
          <div className="grid gap-3 md:grid-cols-3 text-sm">
            <ThesisRow label="[삼성전자]" delta="▲ +0.4" tone="pos" note="HBM3E 양산 공시 1건 · 호평 보도 3건" />
            <ThesisRow label="[HLB]" delta="▼ -0.3" tone="neg" note="CB 발행 의안 1건 · 부정 보도 2건" />
            <ThesisRow label="[현대차]" delta="⚠ 재고" tone="warn" note="4주 누적 약화 3회 — 가설 재검토 권유" />
          </div>
        </MockCard>
      </div>
    </FeatureSection>
  );
}

// ─── F4 Mockup: Portfolio Diary ───────────────────────────────
function F4Mockup() {
  return (
    <FeatureSection id="f4" feature={FEATURES[3]}>
      <p className="mb-4 text-sm text-muted-foreground">
        하루 마감 후 15:30, 일요일 21:00 weekly, 12/31 Spotify Wrapped식
        yearly. <strong>F1~F3 데이터가 누적된 뒤가 가장 풍성</strong>이라
        마지막 순서.
      </p>
      <div className="grid gap-4 md:grid-cols-3">
        <DiaryDailyCard />
        <DiaryWeeklyCard />
        <DiaryYearlyCard />
      </div>
      <div className="mt-4 grid gap-2 text-xs md:grid-cols-3">
        <StatPill label="Daily 카드 오픈율 목표" value="40%+" />
        <StatPill label="Yearly 카톡 공유율" value="25%+" />
        <StatPill label="신규 가입 전환" value="3% (diary URL)" />
      </div>
    </FeatureSection>
  );
}

// ─── Roadmap ─────────────────────────────────────────────────
function RoadmapSection() {
  const stages = [
    {
      m: "M1 · Jun",
      stage: "Stage 0~1 — Concierge MVP",
      tasks: [
        "T1+T3 트리거 (v2 PRD §11)",
        "[신규] V41 peer_groups + V46 daily_briefings 확장",
        "[신규] Telegram 발신 어댑터",
        "F2 morning brief MVP (수동 발송, 20명 concierge)",
      ],
      gate: "morning brief 오픈율 40%+, 7일 retention 30%+",
    },
    {
      m: "M2 · Jul",
      stage: "Stage 1 — F2 자동화",
      tasks: [
        "ScrapingScheduler 08:25 / 08:30 cron 추가",
        "MorningCurator LLM 프롬프트 튜닝",
        "Email 인프라 (Postmark 셋업)",
        "/me/settings 페이지",
      ],
      gate: "D1 retention +10pp 측정 (PO 가설 +15pp)",
    },
    {
      m: "M3 · Aug",
      stage: "Stage 2 — F1 Silent Move",
      tasks: [
        "peer 그룹 시드 완성 (200종목 × 5 peer)",
        "Sector ETF 가격 수집",
        "T1·T5 트리거 + Silent Move detector",
        "Stock intraday 분봉 강화 (lazy → 5분 cron)",
      ],
      gate: "Silent Move 알림 👎 < 15%, 클릭률 30%+",
    },
    {
      m: "M4 · Sep",
      stage: "Stage 2 — F2 정착 + AB 테스트",
      tasks: [
        "Morning Signal A/B (Telegram 단독 vs Email 동시)",
        "Brief 포맷 AB (3 vs 5 catalysts)",
        "T2/T4 트리거 추가",
      ],
      gate: "WMBR 100+",
    },
    {
      m: "M5 · Oct",
      stage: "Stage 2 — F3 Thesis Tracker",
      tasks: [
        "V43 user_theses 마이그레이션",
        "Thesis 입력 UX (AddStockModal 확장)",
        "Thesis Scorer LLM 프롬프트",
        "Inline footer (BriefMessage 확장)",
        "Weekly report (일 21:00 cron)",
      ],
      gate: "입력률 60%+, footer 정확도 (👎 < 20%)",
    },
    {
      m: "M6 · Nov",
      stage: "Stage 3 — 유료화 + F4 다이어리 MVP",
      tasks: [
        "Stripe/토스페이먼츠 결제",
        "Free/Pro/Pro+ tier 분기",
        "V44 portfolio_daily_snapshots",
        "F4 Daily card + Weekly recap",
        "/api/og/diary/* 라우트",
      ],
      gate: "무료→유료 3%+, MRR ₩2M+",
    },
    {
      m: "Dec",
      stage: "F4 Yearly Wrapped 12/31 캠페인",
      tasks: [
        "12/31 23:00 cron, viral 캠페인 준비",
        "카톡/인스타 공유 카드 최적화",
      ],
      gate: "공유율 25%+, viral funnel 전환 3%+",
    },
  ];
  return (
    <section className="mb-12">
      <SectionHeader eyebrow="Roadmap" title="6개월 통합 트랙 (PO 문서 + v2 PRD)" />
      <ol className="flex flex-col gap-3">
        {stages.map((s, i) => (
          <li
            key={s.m}
            className="rounded-xl border border-border bg-card p-4 md:p-5"
            style={{ boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.06)" }}
          >
            <div className="flex flex-wrap items-baseline gap-3">
              <span
                className="rounded-md px-2 py-1 font-mono text-xs font-bold"
                style={{
                  background: "oklch(0.16 0 0)",
                  color: "oklch(0.985 0 0)",
                }}
              >
                {s.m}
              </span>
              <span className="text-base font-bold tracking-tight">
                {s.stage}
              </span>
            </div>
            <ul className="mt-2 flex flex-col gap-1 text-sm text-muted-foreground">
              {s.tasks.map((t, j) => (
                <li key={j} className="flex gap-2">
                  <span aria-hidden="true">▸</span>
                  <span>{t}</span>
                </li>
              ))}
            </ul>
            <p
              className="mt-3 text-xs font-semibold"
              style={{ color: "oklch(0.50 0.16 250)" }}
            >
              Go/No-Go: {s.gate}
            </p>
          </li>
        ))}
      </ol>
    </section>
  );
}

// ─── Open Questions ──────────────────────────────────────────
function OpenQuestions() {
  const q = [
    { id: "Q1", text: '"왜 안 움직였지?" 컨셉을 retail 5명 인터뷰로 검증', owner: "PO + UXR" },
    { id: "Q2", text: "F2 morning brief 1통/유저/일 × 활성. LLM 비용 손익분기", owner: "PO + Eng" },
    { id: "Q3", text: "Thesis 입력 — 1줄 freeform vs 구조화 폼", owner: "Design" },
    { id: "Q4", text: "Diary viral 채널 — 카톡 vs 스레드 vs 인스타. 카드 비율", owner: "Growth" },
    { id: "Q5", text: "F1 silent move false positive 임계 정의 v1", owner: "PO + Data" },
    { id: "Q6", text: "발송 시점 통합 — 사용자 메시지 폭격 정책", owner: "PO" },
    { id: "Q7", text: "Sector ETF 가격 데이터 — KRX 직접 vs Yahoo 우회", owner: "Eng" },
    { id: "Q8", text: "미장 peer 매핑 50종목 수동 시드 작성자", owner: "PO + Eng" },
    { id: "Q9", text: "Telegram chat_id 매핑 deep link 보안", owner: "Eng" },
    { id: "Q10", text: "Postmark vs SendGrid vs Resend (Gmail/Naver 도달률)", owner: "Eng" },
    { id: "Q11", text: "daily_briefings briefing_type 마이그레이션 default", owner: "Eng" },
    { id: "Q12", text: "Stock intraday 5분 cron Yahoo rate limit", owner: "Eng" },
    { id: "Q13", text: "카드 이미지 PNG 캐시 — Vercel CDN vs S3", owner: "Eng + PO" },
    { id: "Q14", text: "Thesis 입력 UI — onboarding 1회 vs 매번", owner: "PO + Design" },
  ];
  return (
    <section className="mb-12">
      <SectionHeader eyebrow="Open Questions" title="결정 보류 14건 (PO 6 + Eng 8)" />
      <div className="rounded-xl border border-border bg-muted/30 p-2 md:p-4">
        <ul className="flex flex-col divide-y divide-border">
          {q.map((row) => (
            <li
              key={row.id}
              className="flex flex-col gap-1 py-2.5 md:flex-row md:items-center md:gap-3"
            >
              <span className="w-12 shrink-0 font-mono text-xs text-muted-foreground">
                {row.id}
              </span>
              <span className="flex-1 text-sm">{row.text}</span>
              <span className="text-xs text-muted-foreground md:w-32 md:text-right">
                {row.owner}
              </span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}

// ─── Footer ──────────────────────────────────────────────────
function Footer() {
  return (
    <footer className="mt-10 border-t border-border pt-6 text-xs text-muted-foreground">
      <p>
        본 문서는 PO Working Doc 의 웹 렌더본입니다. 본 화면의 모든 mockup은
        시각적 demonstration이며, 실제 발송 파이프라인·F1~F4 백엔드 구현은{" "}
        <code className="rounded bg-muted px-1.5 py-0.5">
          Docs/prd/20260525-wow-moments-integration-prd.md
        </code>{" "}
        §5~§9 참조.
      </p>
      <p className="mt-2">
        <Link href="/preview" className="underline hover:text-foreground">
          ← Brief 변형(4×3) preview로 돌아가기
        </Link>
      </p>
    </footer>
  );
}

// ─── Building blocks ─────────────────────────────────────────
function SectionHeader({
  eyebrow,
  title,
}: {
  eyebrow: string;
  title: string;
}) {
  return (
    <header className="mb-4 flex flex-col gap-1">
      <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        {eyebrow}
      </span>
      <h2 className="text-xl font-bold tracking-tight md:text-2xl">{title}</h2>
    </header>
  );
}

function FeatureSection({
  id,
  feature,
  children,
}: {
  id: string;
  feature: FeatureMeta;
  children: React.ReactNode;
}) {
  const cat = CATEGORY_META[feature.category];
  return (
    <section id={id} className="mb-12 scroll-mt-20">
      <header className="mb-4 flex flex-wrap items-baseline gap-3 border-b border-border pb-3">
        <span
          className="rounded-md px-2 py-1 text-xs font-bold tracking-wider"
          style={{ background: "oklch(0.96 0 0)", color: cat.color }}
        >
          {feature.id} · {feature.category}
        </span>
        <PriorityChip priority={feature.priority} />
        <h2 className="text-xl font-bold tracking-tight md:text-2xl">
          {feature.title}
        </h2>
      </header>
      <div>{children}</div>
    </section>
  );
}

interface TelegramMockupProps {
  botName: string;
  timeStr: string;
  title: string;
  headline: string;
  subhead?: string;
  bullets: string[];
  extraBlock?: { label: string; body: string };
  actions?: string[];
}

function TelegramMockup(p: TelegramMockupProps) {
  return (
    <div
      style={{
        background: "oklch(0.95 0.01 230)",
        padding: 12,
        borderRadius: 16,
        maxWidth: 440,
      }}
    >
      <div className="mb-1.5 flex items-start gap-2">
        <div
          className="grid place-items-center font-semibold text-white"
          style={{
            width: 32,
            height: 32,
            borderRadius: "50%",
            background: "oklch(0.42 0.11 235)",
            fontSize: 12,
          }}
          aria-hidden="true"
        >
          OC
        </div>
        <div className="flex flex-col leading-tight">
          <span
            className="text-xs font-semibold"
            style={{ color: "oklch(0.40 0.10 235)" }}
          >
            {p.botName}
          </span>
          <span className="text-[10px]" style={{ color: "oklch(0.50 0 0)" }}>
            bot · {p.timeStr}
          </span>
        </div>
      </div>
      <div
        className="rounded-md bg-white p-3.5 text-sm"
        style={{ borderRadius: "4px 14px 14px 14px", color: "oklch(0.16 0 0)" }}
      >
        <div className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          {p.title}
        </div>
        <div className="mt-2 text-base font-bold tracking-tight">
          {p.headline}
        </div>
        {p.subhead ? (
          <div className="mt-1 text-sm text-muted-foreground">{p.subhead}</div>
        ) : null}
        <ul className="mt-3 flex flex-col gap-1.5 text-sm leading-snug">
          {p.bullets.map((b, i) => (
            <li key={i} className="flex gap-2">
              <span className="text-muted-foreground">▸</span>
              <span>{b}</span>
            </li>
          ))}
        </ul>
        {p.extraBlock ? (
          <div
            className="mt-3 rounded-md p-3 text-sm"
            style={{
              background: "oklch(0.96 0.04 80)",
              color: "oklch(0.48 0.10 70)",
              border: "1px solid oklch(0.88 0.05 75)",
            }}
          >
            <div className="text-xs font-semibold">{p.extraBlock.label}</div>
            <div className="mt-1">{p.extraBlock.body}</div>
          </div>
        ) : null}
        {p.actions && p.actions.length > 0 ? (
          <div className="mt-3 grid gap-1" style={{ gridTemplateColumns: `repeat(${p.actions.length}, minmax(0,1fr))` }}>
            {p.actions.map((a, i) => (
              <button
                key={i}
                type="button"
                className="rounded-md py-1.5 text-xs font-medium"
                style={{
                  background: "oklch(0.96 0.02 235)",
                  color: "oklch(0.40 0.10 235)",
                }}
              >
                {a}
              </button>
            ))}
          </div>
        ) : null}
        <p className="mt-3 border-t border-border pt-2 text-[11px] text-muted-foreground">
          🤖 AI 자동 생성 · 본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가
          아닙니다.
        </p>
      </div>
    </div>
  );
}

function MockCard({
  title,
  children,
  full,
}: {
  title: string;
  children: React.ReactNode;
  full?: boolean;
}) {
  return (
    <div
      className={`rounded-xl border border-border bg-card p-4 ${full ? "md:col-span-2" : ""}`}
      style={{ boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.06)" }}
    >
      <div className="mb-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        {title}
      </div>
      {children}
    </div>
  );
}

function ThesisChip({
  label,
  tone,
}: {
  label: string;
  tone: "cold" | "pos" | "neg" | "warn";
}) {
  const tones = {
    cold: { bg: "oklch(0.95 0.03 245)", fg: "oklch(0.40 0.07 245)" },
    pos: { bg: "oklch(0.95 0.03 178)", fg: "oklch(0.43 0.10 178)" },
    neg: { bg: "oklch(0.95 0.03 28)", fg: "oklch(0.50 0.14 28)" },
    warn: { bg: "oklch(0.96 0.04 85)", fg: "oklch(0.48 0.10 85)" },
  } as const;
  const t = tones[tone];
  return (
    <span
      className="inline-flex h-6 items-center rounded-full px-2 text-xs font-medium"
      style={{ background: t.bg, color: t.fg }}
    >
      {label}
    </span>
  );
}

function ThesisDeltaMock({
  label,
  tone,
  conf,
}: {
  label: string;
  tone: "pos" | "neg" | "warn";
  conf: number;
}) {
  return (
    <span className="inline-flex items-center gap-2">
      <ThesisChip label={label} tone={tone} />
      <span className="text-xs text-muted-foreground">
        conf {(conf * 100).toFixed(0)}%
      </span>
    </span>
  );
}

function ThesisRow({
  label,
  delta,
  tone,
  note,
}: {
  label: string;
  delta: string;
  tone: "pos" | "neg" | "warn";
  note: string;
}) {
  return (
    <div className="rounded-lg border border-border bg-muted/30 p-3">
      <div className="flex items-center justify-between">
        <span className="text-sm font-semibold">{label}</span>
        <ThesisChip label={delta} tone={tone} />
      </div>
      <p className="mt-2 text-xs text-muted-foreground">{note}</p>
    </div>
  );
}

function StatPill({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-md border border-border bg-card px-3 py-2">
      <div className="text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
        {label}
      </div>
      <div className="mt-0.5 text-sm font-semibold tabular-nums">{value}</div>
    </div>
  );
}

// ─── F4 sub-cards (visual mocks of Daily / Weekly / Yearly) ───
function DiaryDailyCard() {
  return (
    <div
      className="flex flex-col gap-3 rounded-2xl p-5"
      style={{
        background:
          "linear-gradient(160deg, oklch(0.97 0.01 230) 0%, oklch(0.94 0.02 250) 100%)",
        color: "oklch(0.16 0 0)",
        minHeight: 320,
      }}
    >
      <div className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        2026-05-25 · 오늘의 다이어리
      </div>
      <div className="text-xl font-bold tracking-tight">
        내 포트폴리오의 오늘 이야기
      </div>
      <div className="rounded-xl bg-white/65 p-3 backdrop-blur">
        <div className="flex justify-between text-sm">
          <span>오늘의 winner</span>
          <span className="font-semibold" style={{ color: "oklch(0.55 0.18 27)" }}>
            +4.2%
          </span>
        </div>
        <div className="text-xs text-muted-foreground">[삼성전자] HBM 양산 공시</div>
      </div>
      <div className="rounded-xl bg-white/65 p-3 backdrop-blur">
        <div className="flex justify-between text-sm">
          <span>오늘의 loser</span>
          <span className="font-semibold" style={{ color: "oklch(0.50 0.16 250)" }}>
            −3.2%
          </span>
        </div>
        <div className="text-xs text-muted-foreground">[HLB] CB 발행 공시</div>
      </div>
      <div
        className="mt-auto rounded-xl p-3"
        style={{ background: "oklch(0.18 0 0)", color: "oklch(0.95 0 0)" }}
      >
        <div className="text-xs opacity-80">🌙 기억할 1가지</div>
        <p className="mt-1 text-sm">
          반도체 안에서도 종목 간 비동조가 컸던 하루. HBM 모멘텀은 살아있되,
          파생 의사결정은 내일까지 미뤄도 좋은 날.
        </p>
      </div>
    </div>
  );
}

function DiaryWeeklyCard() {
  return (
    <div
      className="flex flex-col gap-3 rounded-2xl border border-border bg-card p-5"
      style={{ boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.08)", minHeight: 320 }}
    >
      <div className="flex items-center justify-between">
        <span
          className="rounded-full px-2 py-1 text-xs font-semibold"
          style={{
            background: "oklch(0.95 0.03 178)",
            color: "oklch(0.43 0.10 178)",
          }}
        >
          📊 Weekly Recap · 일요일
        </span>
        <span className="text-xs text-muted-foreground tabular-nums">WK 21</span>
      </div>
      <div className="grid grid-cols-3 gap-2 text-center">
        <div className="rounded-lg bg-muted/30 p-3">
          <div className="text-2xl font-bold tabular-nums">7</div>
          <div className="text-[10px] text-muted-foreground">brief 수신</div>
        </div>
        <div className="rounded-lg bg-muted/30 p-3">
          <div className="text-2xl font-bold tabular-nums">삼전</div>
          <div className="text-[10px] text-muted-foreground">가장 활발</div>
        </div>
        <div className="rounded-lg bg-muted/30 p-3">
          <div
            className="text-2xl font-bold tabular-nums"
            style={{ color: "oklch(0.55 0.10 178)" }}
          >
            ▲ +2
          </div>
          <div className="text-[10px] text-muted-foreground">가설 강화</div>
        </div>
      </div>
      <div className="mt-auto rounded-xl bg-muted p-3">
        <div className="text-xs font-semibold text-muted-foreground">
          이번 주의 한 줄
        </div>
        <p className="mt-1 text-sm">
          반도체 모멘텀은 살아있지만 종목 비동조가 커진 한 주. HBM3E 양산
          뉴스가 가장 강한 가설 강화 시그널이었습니다.
        </p>
      </div>
    </div>
  );
}

function DiaryYearlyCard() {
  return (
    <div
      className="flex flex-col gap-3 rounded-2xl p-5"
      style={{
        background:
          "linear-gradient(135deg, oklch(0.28 0.10 295) 0%, oklch(0.18 0.06 270) 100%)",
        color: "oklch(0.97 0 0)",
        minHeight: 320,
      }}
    >
      <div className="text-xs font-semibold uppercase tracking-wider opacity-80">
        Your 2026 Wrapped (Preview)
      </div>
      <div className="text-3xl font-bold tracking-tight">받은 brief 287건</div>
      <div className="text-sm opacity-80">
        그중 218건이 도움됨, 31건이 가설을 흔들었어요.
      </div>
      <div className="grid grid-cols-2 gap-2 text-sm">
        <div className="rounded-lg bg-white/10 p-3 backdrop-blur">
          <div className="text-xs opacity-70">가장 움직인 종목</div>
          <div className="mt-1 font-semibold">[LG에너지솔루션]</div>
        </div>
        <div className="rounded-lg bg-white/10 p-3 backdrop-blur">
          <div className="text-xs opacity-70">가설 적중률</div>
          <div className="mt-1 font-semibold tabular-nums">61%</div>
        </div>
      </div>
      <div className="mt-auto text-sm">
        🎁 1주년 뱃지. <span className="opacity-80">당신의 차분함을 응원합니다.</span>
      </div>
    </div>
  );
}
