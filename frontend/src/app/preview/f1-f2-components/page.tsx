/**
 * /preview/f1-f2-components — Sprint 1 live component catalog.
 *
 * Renders the *real* React components built in Sprint 1 (Part A) so PO can
 * visually verify against the design handoff:
 *
 *   - MorningSignalMessage × 3 channels (tg / web / plain)
 *   - SilentMoveMessage × 4 patterns (S1/S2/S3/S4) × 2 channels
 *   - BriefMessage with silentTail prop (F1 inline 변종)
 *   - DautionBox, CatalystRow, PatternMicroChip atoms
 *
 * This is intentionally separate from /preview/wow-moments which is the
 * PO Working Doc (owned by another developer per its file header). When
 * Sprint 2 ships /me/daily-digest and /why-moved/b/silent-[code] routes,
 * this catalog stays as a verification surface.
 *
 * See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §16 (Sprint 1)
 */
import type { Metadata } from "next";
import Link from "next/link";
import { MorningSignalMessage } from "@/features/why-moved/components/MorningSignalMessage";
import { SilentMoveMessage } from "@/features/why-moved/components/SilentMoveMessage";
import { BriefMessage } from "@/features/why-moved/components/BriefMessage";
import { DautionBox } from "@/features/why-moved/components/DautionBox";
import { CatalystRow } from "@/features/why-moved/components/CatalystRow";
import { PatternMicroChip } from "@/features/why-moved/components/PatternMicroChip";
import { MORNING_SAMPLE } from "@/features/why-moved/data/morning";
import { SILENT_SAMPLES } from "@/features/why-moved/data/silentMoves";
import { BRIEFS } from "@/features/why-moved/data/briefs";

export const metadata: Metadata = {
  title: "F1·F2 Components — Sprint 1 — TeleNews",
};

export default function F1F2ComponentsPage() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
      <Header />
      <AtomsSection />
      <MorningSection />
      <SilentSection />
      <SilentTailSection />
      <Footer />
    </div>
  );
}

function Header() {
  return (
    <header className="mb-10 space-y-2 border-b pb-6">
      <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        Sprint 1 Catalog
      </span>
      <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">
        F1 Silent Move · F2 Morning Signal — Live Components
      </h1>
      <p className="max-w-3xl text-sm leading-relaxed text-muted-foreground">
        Sprint 1에서 작성한 *실제* React 컴포넌트를 mock 데이터로 렌더링합니다.
        PO 검증 체크리스트(통합 PRD §16)의 시각 일관성 확인용. Sprint 2에서{" "}
        <code className="rounded bg-muted px-1.5 py-0.5 text-[11px]">
          /me/daily-digest
        </code>{" "}
        와{" "}
        <code className="rounded bg-muted px-1.5 py-0.5 text-[11px]">
          /why-moved/b/silent-[code]
        </code>{" "}
        라우트가 추가되면 동일 컴포넌트를 그대로 재사용합니다.
      </p>
    </header>
  );
}

function Section({
  eyebrow,
  title,
  children,
}: {
  eyebrow: string;
  title: string;
  children: React.ReactNode;
}) {
  return (
    <section className="mb-12 space-y-4">
      <div className="flex flex-col gap-1">
        <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          {eyebrow}
        </span>
        <h2 className="text-xl font-bold tracking-tight sm:text-2xl">{title}</h2>
      </div>
      {children}
    </section>
  );
}

function Frame({
  label,
  children,
  width,
}: {
  label: string;
  children: React.ReactNode;
  width?: number;
}) {
  return (
    <div className="space-y-2">
      <div className="text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
        {label}
      </div>
      <div
        className="rounded-xl border border-border bg-card p-4"
        style={{ width, maxWidth: "100%" }}
      >
        {children}
      </div>
    </div>
  );
}

function AtomsSection() {
  return (
    <Section eyebrow="Atoms" title="신규 atoms — PatternMicroChip · DautionBox · CatalystRow">
      <div className="grid gap-6 lg:grid-cols-2">
        <Frame label="PatternMicroChip (S1~S4)">
          <div className="flex flex-wrap gap-2">
            <PatternMicroChip>S1 peer 비동조</PatternMicroChip>
            <PatternMicroChip>S2 뉴스 무반응</PatternMicroChip>
            <PatternMicroChip>S3 거래량만</PatternMicroChip>
            <PatternMicroChip>S4 ETF 이격</PatternMicroChip>
          </div>
          <p className="mt-3 text-xs text-muted-foreground">
            본문 메타 라인에 작게 노출. 일반 사용자에겐 부차 정보.
          </p>
        </Frame>

        <Frame label="DautionBox (🎯 오늘의 주의 1가지)">
          <DautionBox>
            반도체 갭상승 시 단기 차익실현 매물 가능. 전일 외인 순매수 1,820억.
          </DautionBox>
        </Frame>

        <Frame label="CatalystRow × 3 (좌측 컬러 바)">
          <div className="flex flex-col gap-3">
            {MORNING_SAMPLE.topCatalysts.map((c) => (
              <CatalystRow key={c.order} catalyst={c} />
            ))}
          </div>
          <p className="mt-3 text-xs text-muted-foreground">
            pos (청록) · warn (황) · cold (청). 색만 보고 카테고리 식별 가능.
          </p>
        </Frame>
      </div>
    </Section>
  );
}

function MorningSection() {
  return (
    <Section
      eyebrow="F2 · Morning Signal"
      title="매일 08:30 — 3 catalysts + 1 daution"
    >
      <div className="grid gap-6 lg:grid-cols-2">
        <Frame label="F2-W · Web (/me/daily-digest)" width={520}>
          <MorningSignalMessage data={MORNING_SAMPLE} channel="web" />
        </Frame>

        <Frame label="F2-T · Telegram 말풍선 (light)" width={360}>
          <div
            className="rounded-xl rounded-tl-sm bg-white p-3.5"
            style={{
              boxShadow:
                "0 1px 2px oklch(0.16 0 0 / 0.06), 0 0 0 1px oklch(0.16 0 0 / 0.05)",
            }}
          >
            <MorningSignalMessage data={MORNING_SAMPLE} channel="tg" />
          </div>
        </Frame>

        <Frame label="F2-E · Email 본문 (plain)" width={560}>
          <MorningSignalMessage data={MORNING_SAMPLE} channel="plain" />
        </Frame>
      </div>
    </Section>
  );
}

function SilentSection() {
  const patterns: Array<{ id: "S1" | "S2" | "S3" | "S4"; data: typeof SILENT_SAMPLES.S1 }> = [
    { id: "S1", data: SILENT_SAMPLES.S1 },
    { id: "S2", data: SILENT_SAMPLES.S2 },
    { id: "S3", data: SILENT_SAMPLES.S3 },
    { id: "S4", data: SILENT_SAMPLES.S4 },
  ];

  return (
    <Section
      eyebrow="F1 · Silent Move"
      title="4 패턴 × Telegram + Web — 같은 라벨, 다른 본문 구조"
    >
      <p className="-mt-2 mb-4 text-sm text-muted-foreground">
        4 패턴 모두 라벨은{" "}
        <code className="rounded bg-muted px-1.5 py-0.5 text-[11px]">
          📡 Silent Move
        </code>{" "}
        +{" "}
        <code className="rounded bg-muted px-1.5 py-0.5 text-[11px]">
          🔍 관찰
        </code>{" "}
        동일. *결과 라벨*은 단일, *본문 구조*만 패턴별로 다릅니다.
      </p>
      <div className="grid gap-6 lg:grid-cols-2">
        {patterns.map(({ id, data }) => (
          <Frame key={id} label={`F1-${id} · ${data.patternLabel}`} width={420}>
            <div
              className="rounded-xl rounded-tl-sm bg-white p-3.5"
              style={{
                boxShadow:
                  "0 1px 2px oklch(0.16 0 0 / 0.06), 0 0 0 1px oklch(0.16 0 0 / 0.05)",
              }}
            >
              <SilentMoveMessage data={data} channel="tg" />
            </div>
          </Frame>
        ))}
      </div>
    </Section>
  );
}

function SilentTailSection() {
  // BRIEFS에서 첫 번째 brief를 사용. silentTail prop으로 inline 변종 검증.
  const sample = Object.values(BRIEFS)[0];

  return (
    <Section
      eyebrow="F1 · Silent Tail"
      title="BriefMessage 확장 — silentTail prop (inline 변종)"
    >
      <p className="-mt-2 mb-4 text-sm text-muted-foreground">
        기존 Why Moved? brief 본문 끝에 점선 구분선 + 📡 Silent Move 1줄 alert.
        한 메시지에서 두 관점 전달 (스팸 방지).
      </p>
      <div className="grid gap-6 lg:grid-cols-2">
        <Frame label="Web · Brief + Silent Tail" width={520}>
          <BriefMessage
            data={sample}
            channel="web"
            silentTail={{
              note: "같은 종목에서 거래량만 +2.8σ 폭증, 가격 무반응이 동시 관측됐습니다.",
              href: "/why-moved/b/silent-005930",
            }}
          />
        </Frame>

        <Frame label="Telegram · Brief + Silent Tail" width={380}>
          <div
            className="rounded-xl rounded-tl-sm bg-white p-3.5"
            style={{
              boxShadow:
                "0 1px 2px oklch(0.16 0 0 / 0.06), 0 0 0 1px oklch(0.16 0 0 / 0.05)",
            }}
          >
            <BriefMessage
              data={sample}
              channel="tg"
              silentTail={{
                note: "같은 종목에서 거래량만 +2.8σ 폭증, 가격 무반응이 동시 관측됐습니다.",
              }}
            />
          </div>
        </Frame>
      </div>
    </Section>
  );
}

function Footer() {
  return (
    <footer className="mt-10 border-t pt-6 text-xs text-muted-foreground">
      <p>
        본 카탈로그는 Sprint 1 시각 검증용입니다. 모든 메시지에 면책 고지 +
        🤖 AI 자동 생성 뱃지가 포함됩니다. 새 색 토큰은{" "}
        <code className="rounded bg-muted px-1.5 py-0.5">globals.css</code>의 6개
        var만 추가했습니다.
      </p>
      <p className="mt-2 space-x-3">
        <Link href="/preview" className="underline hover:text-foreground">
          ← 일반 brief preview
        </Link>
        <Link
          href="/preview/wow-moments"
          className="underline hover:text-foreground"
        >
          PO Working Doc →
        </Link>
        <Link href="/blog" className="underline hover:text-foreground">
          AI 분석 리포트 →
        </Link>
      </p>
    </footer>
  );
}
