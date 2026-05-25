"use client";

/**
 * BackendBriefCard — 백엔드에서 도착한 실제 Brief 한 건을 카드로 렌더.
 *
 * GenerateBriefUseCase 가 content 를 이미 사람-읽기-쉬운 markdown 같은 5줄
 * 텍스트 형태로 생성해 두기 때문에, 프론트는 그 텍스트를 그대로 보여주고
 * 메타(원인 라벨, 상태)만 chip 으로 표시한다.
 *
 * 향후 (M2~M3) BriefMessage variant 확장이 백엔드에 붙으면 그쪽 컴포넌트로
 * swap 가능. 이번 W1 에선 단순 텍스트 카드로 시작.
 */
import { Clock, Send, ShieldAlert } from "lucide-react";
import type { BriefInboxItem } from "../api/briefingApi";

export interface BackendBriefCardProps {
  data: BriefInboxItem;
  width?: number;
}

export function BackendBriefCard({ data, width = 720 }: BackendBriefCardProps) {
  return (
    <article
      className="rounded-xl border border-border bg-card p-5 shadow-sm"
      style={{ width, maxWidth: "100%" }}
    >
      <header className="mb-3 flex flex-wrap items-center gap-2">
        <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          {typeLabel(data.briefingType)}
        </span>
        <StatusChip status={data.deliveryStatus} />
        <span className="ml-auto inline-flex items-center gap-1 text-xs tabular-nums text-muted-foreground">
          <Clock className="h-3 w-3" />
          {formatRelative(data.sentAt ?? data.createdAt)}
        </span>
      </header>
      <h3 className="mb-3 text-base font-bold leading-snug tracking-tight">
        {data.title}
      </h3>
      <pre className="whitespace-pre-wrap font-sans text-sm leading-relaxed text-foreground">
        {data.content}
      </pre>
    </article>
  );
}

function StatusChip({ status }: { status: BriefInboxItem["deliveryStatus"] }) {
  const style = STATUS_STYLE[status];
  return (
    <span
      className="inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-medium"
      style={{
        background: style.bg,
        color: style.fg,
        borderColor: style.border,
      }}
    >
      {style.icon}
      {style.label}
    </span>
  );
}

const STATUS_STYLE: Record<
  BriefInboxItem["deliveryStatus"],
  { bg: string; fg: string; border: string; label: string; icon: React.ReactNode }
> = {
  DRAFT: {
    bg: "oklch(0.96 0 0)",
    fg: "oklch(0.46 0 0)",
    border: "oklch(0.86 0 0)",
    label: "초안",
    icon: null,
  },
  REVIEW_PENDING: {
    bg: "oklch(0.96 0.04 80)",
    fg: "oklch(0.48 0.10 70)",
    border: "oklch(0.88 0.05 75)",
    label: "검수 대기",
    icon: <ShieldAlert className="h-3 w-3" />,
  },
  APPROVED: {
    bg: "oklch(0.95 0.03 178)",
    fg: "oklch(0.43 0.08 178)",
    border: "oklch(0.87 0.04 178)",
    label: "승인됨",
    icon: null,
  },
  REJECTED: {
    bg: "oklch(0.96 0 0)",
    fg: "oklch(0.46 0 0)",
    border: "oklch(0.86 0 0)",
    label: "반려",
    icon: null,
  },
  SENT: {
    bg: "oklch(0.95 0.03 178)",
    fg: "oklch(0.40 0.10 178)",
    border: "oklch(0.85 0.04 178)",
    label: "발송 완료",
    icon: <Send className="h-3 w-3" />,
  },
  FAILED: {
    bg: "oklch(0.95 0.03 27)",
    fg: "oklch(0.50 0.14 27)",
    border: "oklch(0.87 0.05 27)",
    label: "발송 실패",
    icon: <ShieldAlert className="h-3 w-3" />,
  },
};

function typeLabel(t: BriefInboxItem["briefingType"]): string {
  switch (t) {
    case "WHY_MOVED":
      return "Why Moved?";
    case "SILENT_MOVE":
      return "📡 Silent Move";
    case "MORNING_SIGNAL":
      return "🌅 Morning Signal";
    case "WEEKLY_THESIS":
      return "🎯 Weekly Thesis";
    case "DAILY_DIARY":
      return "🌙 Daily Diary";
    case "WEEKLY_RECAP":
      return "📊 Weekly Recap";
    case "YEARLY_WRAPPED":
      return "🎁 Yearly Wrapped";
  }
}

function formatRelative(iso: string): string {
  const date = new Date(iso);
  const diffMs = Date.now() - date.getTime();
  const m = Math.floor(diffMs / 60_000);
  if (m < 1) return "방금 전";
  if (m < 60) return `${m}분 전`;
  const h = Math.floor(m / 60);
  if (h < 24) return `${h}시간 전`;
  const d = Math.floor(h / 24);
  return `${d}일 전`;
}
