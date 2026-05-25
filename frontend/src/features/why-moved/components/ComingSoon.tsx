/**
 * ComingSoon — placeholder card for IA slots whose backend lives with the
 * parallel developer (F1~F4 work per the wow-moments integration PRD).
 *
 * Keeps sidebar links from 404'ing while the real page is built. When the
 * real implementation lands, just delete the page.tsx that imports this.
 */
import Link from "next/link";

export interface ComingSoonProps {
  feature: string; // "F2" | "F3" | "F4" | "횡단"
  title: string;
  sendTime: string;
  summary: string;
  prdSection: string;
  stage: string;
}

export function ComingSoon({
  feature,
  title,
  sendTime,
  summary,
  prdSection,
  stage,
}: ComingSoonProps) {
  return (
    <div className="space-y-6">
      <header className="flex flex-col gap-2">
        <div className="flex items-center gap-2">
          <span className="inline-flex h-6 items-center rounded-md bg-muted px-2 text-xs font-bold tracking-wider text-muted-foreground">
            {feature}
          </span>
          <span className="inline-flex h-6 items-center rounded-md border border-dashed border-border px-2 text-xs text-muted-foreground">
            Coming soon
          </span>
        </div>
        <h1 className="text-2xl font-bold tracking-tight md:text-3xl">
          {title}
        </h1>
      </header>

      <div className="rounded-2xl border border-border bg-muted/40 p-6">
        <p className="text-sm leading-relaxed">{summary}</p>
        <dl className="mt-4 grid gap-3 text-xs md:grid-cols-3">
          <div>
            <dt className="font-semibold uppercase tracking-wider text-muted-foreground">
              발송
            </dt>
            <dd className="mt-1 font-medium">{sendTime}</dd>
          </div>
          <div>
            <dt className="font-semibold uppercase tracking-wider text-muted-foreground">
              로드맵
            </dt>
            <dd className="mt-1 font-medium">{stage}</dd>
          </div>
          <div>
            <dt className="font-semibold uppercase tracking-wider text-muted-foreground">
              PRD
            </dt>
            <dd className="mt-1 font-medium">
              wow-moments {prdSection}
            </dd>
          </div>
        </dl>
      </div>

      <div className="rounded-xl border border-dashed border-border p-4 text-xs text-muted-foreground">
        이 페이지는 다른 개발자가 구현 중입니다. 그동안 IA(라우트 + 사이드바)는
        미리 잡아두어 링크가 끊기지 않게 했습니다. 자세한 데이터 흐름·API
        명세는{" "}
        <code className="rounded bg-muted px-1.5 py-0.5">
          Docs/prd/20260525-wow-moments-integration-prd.md
        </code>{" "}
        참조.
      </div>

      <div className="flex flex-wrap gap-3 text-sm">
        <Link
          href="/preview/wow-moments"
          className="inline-flex h-9 items-center rounded-md border border-border bg-background px-3 font-medium hover:bg-muted"
        >
          PO Working Doc 보기 →
        </Link>
        <Link
          href="/me"
          className="inline-flex h-9 items-center rounded-md border border-border bg-background px-3 font-medium hover:bg-muted"
        >
          내 Brief 인박스
        </Link>
        <Link
          href="/me/watchlist"
          className="inline-flex h-9 items-center rounded-md border border-border bg-background px-3 font-medium hover:bg-muted"
        >
          관심종목 관리
        </Link>
      </div>
    </div>
  );
}
