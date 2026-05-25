import type { Metadata } from "next";
import { notFound } from "next/navigation";
import Link from "next/link";
import { BRIEFS, type BriefData } from "@/features/why-moved/data/briefs";
import { WebCard } from "@/features/why-moved/components/WebCard";
import { ShareCard } from "@/features/why-moved/components/ShareCard";

export const metadata: Metadata = {
  title: "Brief — OpenClaw",
};

interface PageProps {
  params: Promise<{ id: string }>;
}

// Slug format mirrors WebCard.tsx: lowercased variant key + last 6 digits of timeISO.
// For MVP we only ship the 4 specimens; production will swap to a DB lookup.
function resolveBrief(slug: string): BriefData | null {
  const key = slug.charAt(0).toUpperCase() as keyof typeof BRIEFS;
  return BRIEFS[key] ?? null;
}

export default async function SharedBriefPage({ params }: PageProps) {
  const { id } = await params;
  const data = resolveBrief(id);
  if (!data) notFound();

  return (
    <div className="mx-auto max-w-5xl px-4 py-10 md:px-6">
      <header className="mb-6 flex flex-col gap-2">
        <span className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          <span aria-hidden="true">📡</span> OpenClaw · Why Moved?
        </span>
        <h1 className="text-2xl font-bold tracking-tight md:text-3xl">
          공유 받은 브리핑
        </h1>
        <p className="text-sm text-muted-foreground">
          본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.
        </p>
      </header>

      {/* Web card — primary readable surface */}
      <div className="mb-10 flex justify-center">
        <WebCard data={data} width={560} />
      </div>

      {/* Pre-rendered share card for download/screenshot.
          Wrapped in scrollable container since 1080×1350 overflows phone width. */}
      <section className="mb-10">
        <h2 className="mb-3 text-base font-semibold">공유 카드 (1080×1350)</h2>
        <div className="overflow-x-auto rounded-xl border border-border bg-muted p-4">
          <div
            style={{
              transform: "scale(0.32)",
              transformOrigin: "top left",
              width: 1080,
              height: 1350,
            }}
          >
            <ShareCard data={data} size="1080x1350" />
          </div>
          <div style={{ width: 1080 * 0.32, height: 1350 * 0.32 }} />
        </div>
        <p className="mt-2 text-xs text-muted-foreground">
          위 카드는 인스타·카카오톡 공유 사이즈입니다. 실제 발송 시 PNG로
          렌더됩니다.
        </p>
      </section>

      {/* CTA */}
      <section className="rounded-2xl bg-muted p-6 md:p-8">
        <div className="flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
          <div>
            <div className="text-lg font-bold tracking-tight md:text-xl">
              내 종목도 이런 브리핑으로 받기
            </div>
            <p className="mt-1 text-sm text-muted-foreground">
              무료 · 카드 등록 없이 · 60초 안에 설정 완료
            </p>
          </div>
          <Link
            href="/onboarding"
            className="inline-flex h-11 items-center justify-center gap-1 whitespace-nowrap rounded-lg bg-foreground px-5 text-sm font-medium text-background"
          >
            지금 시작하기 →
          </Link>
        </div>
      </section>
    </div>
  );
}
