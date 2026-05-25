"use client";

/**
 * /me — Brief inbox.
 *
 * 데이터 흐름:
 *   useWatchlist()   → 관심종목 개수 (empty state CTA 분기)
 *   useBriefings()   → 실제 Brief 목록 (없으면 SAMPLE 4건으로 데모)
 *
 * 상태 매트릭스:
 *   watchlist 0 + brief 0  → EmptyState + SAMPLE (이렇게 옵니다 데모)
 *   watchlist N + brief 0  → "첫 트리거 대기 중" + SAMPLE
 *   watchlist N + brief M  → 실제 Brief 카드 (SAMPLE 숨김)
 *
 * 백엔드: GET /api/v1/users/me/briefings (PRD D7 · UserBriefingController)
 *
 * PRD: Docs/prd/20260525-roles-and-tenancy-prd.md §7.2
 *      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D7
 */
import Link from "next/link";
import { Inbox, ListChecks, Loader2 } from "lucide-react";
import { BRIEFS } from "@/features/why-moved/data/briefs";
import { WebCard } from "@/features/why-moved/components/WebCard";
import { useWatchlist } from "@/features/watchlist/hooks/useWatchlist";
import { useBriefings } from "@/features/briefings/hooks/useBriefings";
import { BackendBriefCard } from "@/features/briefings/components/BackendBriefCard";

const SAMPLE_BRIEFS = [BRIEFS.A, BRIEFS.C, BRIEFS.B, BRIEFS.D];

export default function MeInboxPage() {
  const { data: watchlistResp, isLoading: watchlistLoading } = useWatchlist();
  const { data: briefingsResp, isLoading: briefingsLoading } = useBriefings(20);

  const watchlistCount = watchlistResp?.success
    ? watchlistResp.data?.length ?? 0
    : 0;
  const realBriefs = briefingsResp?.success ? briefingsResp.data ?? [] : [];
  const hasRealBriefs = realBriefs.length > 0;
  const loading = watchlistLoading || briefingsLoading;

  return (
    <div className="space-y-6">
      <header className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="flex items-center gap-2 text-2xl font-bold tracking-tight">
            <Inbox className="h-6 w-6" />
            내 Brief
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            {loading
              ? "불러오는 중..."
              : hasRealBriefs
                ? `관심종목 ${watchlistCount}개 · Brief ${realBriefs.length}건 도착`
                : watchlistCount > 0
                  ? `관심종목 ${watchlistCount}개 · 첫 트리거 대기 중`
                  : "관심종목을 등록하면 트리거 발생 시 Brief가 자동으로 도착합니다."}
          </p>
        </div>
        {watchlistCount > 0 ? (
          <Link
            href="/me/watchlist"
            className="inline-flex h-9 items-center justify-center gap-1 whitespace-nowrap rounded-md border border-border bg-background px-3 text-sm font-medium hover:bg-muted"
          >
            <ListChecks className="h-4 w-4" />
            관심종목 관리
          </Link>
        ) : null}
      </header>

      {loading ? (
        <div className="flex items-center justify-center py-10 text-muted-foreground">
          <Loader2 className="h-5 w-5 animate-spin" />
        </div>
      ) : !hasRealBriefs && watchlistCount === 0 ? (
        <EmptyState />
      ) : null}

      {hasRealBriefs ? (
        <section>
          <div className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
            도착한 Brief
          </div>
          <ul className="flex flex-col gap-4">
            {realBriefs.map((b) => (
              <li key={b.id} className="flex justify-center">
                <BackendBriefCard data={b} />
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {!hasRealBriefs && !loading ? (
        <section>
          <div className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
            {watchlistCount > 0
              ? "샘플 — 트리거가 잡히면 이렇게 옵니다"
              : "이런 메시지가 옵니다 (샘플)"}
          </div>
          <div className="rounded-lg border border-dashed border-border bg-muted/40 p-4 text-xs text-muted-foreground">
            ※ 실제 Brief 발송 파이프라인은 운영 중입니다. 트리거가 발생할
            때까지 아래 4가지 트리거 유형의 시각 데모를 표시합니다.
          </div>
          <ul className="mt-4 flex flex-col gap-4">
            {SAMPLE_BRIEFS.map((d) => (
              <li key={d.id} className="flex justify-center">
                <WebCard data={d} width={720} />
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}

function EmptyState() {
  return (
    <div className="rounded-2xl border border-border bg-muted/40 p-6 md:p-8">
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div className="flex items-start gap-3">
          <span
            aria-hidden="true"
            className="grid h-12 w-12 shrink-0 place-items-center rounded-xl bg-background text-2xl"
          >
            📡
          </span>
          <div>
            <p className="text-base font-bold tracking-tight md:text-lg">
              관심종목이 아직 0개입니다
            </p>
            <p className="mt-1 text-sm text-muted-foreground">
              60초 안에 5개 등록하면 다음 트리거부터 Brief가 도착합니다.
              가격 ±3% 이상 변동, 공시 발생, 거래량 급증 시 자동 푸시.
            </p>
          </div>
        </div>
        <Link
          href="/onboarding"
          className="inline-flex h-11 shrink-0 items-center justify-center gap-1 whitespace-nowrap rounded-lg bg-foreground px-5 text-sm font-medium text-background"
        >
          관심종목 5개 등록하기 →
        </Link>
      </div>
    </div>
  );
}
