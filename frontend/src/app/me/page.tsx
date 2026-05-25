import type { Metadata } from "next";
import Link from "next/link";
import { Inbox, Plus } from "lucide-react";
import { BRIEFS } from "@/features/why-moved/data/briefs";
import { WebCard } from "@/features/why-moved/components/WebCard";

export const metadata: Metadata = {
  title: "내 Brief — OpenClaw",
};

// MVP: backend Brief inbox API 가 붙기 전까지 4 specimen 을 그대로 사용.
// 향후 GET /api/v1/me/briefs?limit=20 으로 교체.
const RECENT_BRIEFS = [BRIEFS.A, BRIEFS.C, BRIEFS.B, BRIEFS.D];

export default function MeInboxPage() {
  return (
    <div className="space-y-6">
      <header className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="flex items-center gap-2 text-2xl font-bold tracking-tight">
            <Inbox className="h-6 w-6" />
            내 Brief
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            관심종목에 트리거가 잡힐 때마다 도착한 브리핑입니다. 24시간 보관됨.
          </p>
        </div>
        <Link
          href="/me/watchlist"
          className="inline-flex h-9 items-center justify-center gap-1 whitespace-nowrap rounded-md border border-border bg-background px-3 text-sm font-medium hover:bg-muted"
        >
          <Plus className="h-4 w-4" />
          관심종목 관리
        </Link>
      </header>

      <div className="rounded-lg border border-dashed border-border bg-muted/40 p-4 text-sm text-muted-foreground">
        ※ 현재는 샘플 Brief 4건을 표시합니다. 실제 Brief 발송 파이프라인은
        Stage 1 백엔드 (Trigger Engine + Attribution Engine) 완료 후 연결.
      </div>

      <ul className="flex flex-col gap-4">
        {RECENT_BRIEFS.map((data) => (
          <li key={data.id} className="flex justify-center">
            <WebCard data={data} width={720} />
          </li>
        ))}
      </ul>
    </div>
  );
}
