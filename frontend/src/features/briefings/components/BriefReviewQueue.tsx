"use client";

/**
 * BriefReviewQueue — operator 검수 큐.
 *
 *  - GET /api/v1/admin/briefings (type/status 필터)
 *  - 각 row: 메타 + 본문 미리보기
 *  - 액션: View, Approve, Approve+Dispatch, Reject, Dispatch (FAILED 재시도)
 *
 * Stage 1 정책: REVIEW_PENDING 만 기본 표시. 운영자가 모든 brief 를 보고 발송.
 * Stage 2 이후: 안전 필터 통과는 자동 SENT — 큐는 예외/실패만 남음.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6b
 */
import { useState } from "react";
import { Loader2, RefreshCw, Send, Check, X, Eye } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import {
  useAdminBriefings,
  useApproveBrief,
  useDispatchBrief,
  useRejectBrief,
} from "../hooks/useAdminBriefings";
import type {
  BriefReviewItem,
  BriefingType,
  DeliveryStatus,
} from "../api/adminBriefingApi";

const STATUS_FILTER_OPTIONS: { value: DeliveryStatus | "ALL"; label: string }[] =
  [
    { value: "REVIEW_PENDING", label: "검수 대기" },
    { value: "APPROVED", label: "승인됨" },
    { value: "SENT", label: "발송 완료" },
    { value: "FAILED", label: "발송 실패" },
    { value: "REJECTED", label: "반려" },
    { value: "ALL", label: "전체" },
  ];

const TYPE_FILTER_OPTIONS: { value: BriefingType | "ALL"; label: string }[] = [
  { value: "ALL", label: "전체" },
  { value: "WHY_MOVED", label: "Why Moved?" },
  { value: "SILENT_MOVE", label: "Silent Move" },
  { value: "MORNING_SIGNAL", label: "Morning Signal" },
  { value: "WEEKLY_THESIS", label: "Weekly Thesis" },
  { value: "DAILY_DIARY", label: "Daily Diary" },
  { value: "WEEKLY_RECAP", label: "Weekly Recap" },
  { value: "YEARLY_WRAPPED", label: "Yearly Wrapped" },
];

export function BriefReviewQueue() {
  const [statusFilter, setStatusFilter] = useState<DeliveryStatus | "ALL">(
    "REVIEW_PENDING",
  );
  const [typeFilter, setTypeFilter] = useState<BriefingType | "ALL">("ALL");
  const [expanded, setExpanded] = useState<Set<number>>(new Set());

  const { data, isLoading, isFetching, refetch } = useAdminBriefings({
    status: statusFilter === "ALL" ? undefined : statusFilter,
    type: typeFilter === "ALL" ? undefined : typeFilter,
    limit: 100,
  });

  const items: BriefReviewItem[] = data?.success ? data.data ?? [] : [];
  const approve = useApproveBrief();
  const reject = useRejectBrief();
  const dispatch = useDispatchBrief();

  const toggleExpand = (id: number) =>
    setExpanded((s) => {
      const next = new Set(s);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  return (
    <div className="space-y-4">
      {/* Filters */}
      <div className="flex flex-wrap items-center gap-3">
        <div className="flex items-center gap-1">
          <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground mr-1">
            Status
          </span>
          {STATUS_FILTER_OPTIONS.map((opt) => (
            <button
              key={opt.value}
              type="button"
              onClick={() => setStatusFilter(opt.value)}
              className={cn(
                "rounded-md border px-3 py-1.5 text-xs font-medium transition-colors",
                statusFilter === opt.value
                  ? "border-foreground bg-foreground text-background"
                  : "border-border bg-background text-muted-foreground hover:bg-muted",
              )}
            >
              {opt.label}
            </button>
          ))}
        </div>
        <div className="flex items-center gap-1">
          <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground mr-1">
            Type
          </span>
          <select
            value={typeFilter}
            onChange={(e) =>
              setTypeFilter(e.target.value as BriefingType | "ALL")
            }
            className="h-8 rounded-md border border-border bg-background px-2 text-xs"
          >
            {TYPE_FILTER_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </div>
        <Button
          variant="ghost"
          size="sm"
          onClick={() => refetch()}
          disabled={isFetching}
          className="ml-auto"
        >
          <RefreshCw
            className={cn("h-3.5 w-3.5", isFetching && "animate-spin")}
          />
          새로고침
        </Button>
      </div>

      <div className="text-sm text-muted-foreground">
        {isLoading
          ? "불러오는 중..."
          : `${items.length}건 (${statusFilter === "ALL" ? "전체" : STATUS_FILTER_OPTIONS.find((o) => o.value === statusFilter)?.label})`}
      </div>

      {/* Rows */}
      {isLoading ? (
        <div className="flex items-center justify-center py-10 text-muted-foreground">
          <Loader2 className="h-5 w-5 animate-spin" />
        </div>
      ) : items.length === 0 ? (
        <div className="rounded-lg border border-dashed border-border bg-muted/30 p-8 text-center text-sm text-muted-foreground">
          큐가 비어있습니다.
        </div>
      ) : (
        <ul className="flex flex-col gap-2">
          {items.map((item) => (
            <li
              key={item.id}
              className="rounded-lg border border-border bg-card p-4 shadow-sm"
            >
              <div className="flex flex-wrap items-start gap-2">
                <StatusChip status={item.deliveryStatus} />
                <span className="text-xs font-medium text-muted-foreground">
                  {item.briefingType}
                </span>
                <span className="text-xs tabular-nums text-muted-foreground">
                  user#{item.userId}
                </span>
                <span className="ml-auto text-xs tabular-nums text-muted-foreground">
                  {fmtTime(item.createdAt)}
                </span>
              </div>
              <div className="mt-2 text-sm font-semibold leading-snug">
                {item.title}
              </div>
              {expanded.has(item.id) ? (
                <pre className="mt-3 whitespace-pre-wrap rounded-md border border-border bg-muted/40 p-3 font-sans text-xs leading-relaxed">
                  {item.content}
                </pre>
              ) : (
                <p className="mt-1 line-clamp-1 text-xs text-muted-foreground">
                  {item.content.split("\n")[0]}
                </p>
              )}

              <div className="mt-3 flex flex-wrap items-center gap-1.5">
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => toggleExpand(item.id)}
                >
                  <Eye className="h-3.5 w-3.5" />
                  {expanded.has(item.id) ? "접기" : "본문 보기"}
                </Button>
                {item.deliveryStatus === "REVIEW_PENDING" ? (
                  <>
                    <Button
                      size="sm"
                      onClick={() =>
                        approve.mutate({ id: item.id, autoDispatch: false })
                      }
                      disabled={approve.isPending}
                    >
                      <Check className="h-3.5 w-3.5" />
                      승인
                    </Button>
                    <Button
                      size="sm"
                      onClick={() =>
                        approve.mutate({ id: item.id, autoDispatch: true })
                      }
                      disabled={approve.isPending}
                    >
                      <Send className="h-3.5 w-3.5" />
                      승인 + 발송
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => reject.mutate(item.id)}
                      disabled={reject.isPending}
                      className="text-destructive hover:bg-destructive/10"
                    >
                      <X className="h-3.5 w-3.5" />
                      반려
                    </Button>
                  </>
                ) : item.deliveryStatus === "APPROVED" ||
                  item.deliveryStatus === "FAILED" ? (
                  <Button
                    size="sm"
                    onClick={() => dispatch.mutate(item.id)}
                    disabled={dispatch.isPending}
                  >
                    <Send className="h-3.5 w-3.5" />
                    {item.deliveryStatus === "FAILED" ? "재발송" : "발송"}
                  </Button>
                ) : null}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function StatusChip({ status }: { status: DeliveryStatus }) {
  const s = CHIP_STYLE[status];
  return (
    <span
      className="inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-medium"
      style={{ background: s.bg, color: s.fg, borderColor: s.border }}
    >
      {s.label}
    </span>
  );
}

const CHIP_STYLE: Record<
  DeliveryStatus,
  { bg: string; fg: string; border: string; label: string }
> = {
  DRAFT: {
    bg: "oklch(0.96 0 0)",
    fg: "oklch(0.46 0 0)",
    border: "oklch(0.86 0 0)",
    label: "초안",
  },
  REVIEW_PENDING: {
    bg: "oklch(0.96 0.04 80)",
    fg: "oklch(0.48 0.10 70)",
    border: "oklch(0.88 0.05 75)",
    label: "검수 대기",
  },
  APPROVED: {
    bg: "oklch(0.95 0.03 178)",
    fg: "oklch(0.43 0.08 178)",
    border: "oklch(0.87 0.04 178)",
    label: "승인됨",
  },
  REJECTED: {
    bg: "oklch(0.96 0 0)",
    fg: "oklch(0.46 0 0)",
    border: "oklch(0.86 0 0)",
    label: "반려",
  },
  SENT: {
    bg: "oklch(0.95 0.03 178)",
    fg: "oklch(0.40 0.10 178)",
    border: "oklch(0.85 0.04 178)",
    label: "발송됨",
  },
  FAILED: {
    bg: "oklch(0.95 0.03 27)",
    fg: "oklch(0.50 0.14 27)",
    border: "oklch(0.87 0.05 27)",
    label: "발송 실패",
  },
};

function fmtTime(iso: string): string {
  const d = new Date(iso);
  return `${d.getMonth() + 1}/${d.getDate()} ${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}`;
}
