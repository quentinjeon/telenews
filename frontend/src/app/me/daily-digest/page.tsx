/**
 * /me/daily-digest — F2 Morning Signal inbox (STUB)
 *
 * Owner: parallel developer (see Docs/prd/20260525-wow-moments-integration-prd.md §5)
 * This stub claims the IA slot so the sidebar link doesn't 404 and so the
 * coordinating developer can drop in a real implementation without
 * rewiring /me/layout.tsx.
 *
 * When ready, replace with:
 *   - GET /api/v1/briefings?type=MORNING_SIGNAL
 *   - <MorningSignalCard /> + <BriefMessage variant='morning' />
 */
import type { Metadata } from "next";
import { ComingSoon } from "@/features/why-moved/components/ComingSoon";

export const metadata: Metadata = {
  title: "일일 다이제스트 — OpenClaw",
};

export default function DailyDigestPage() {
  return (
    <ComingSoon
      feature="F2"
      title="일일 다이제스트 (Morning Signal)"
      sendTime="평일 08:30 KST"
      summary="매일 08:30 KST에 내 관심종목 5개의 오늘 catalysts를 5줄로 보내드립니다. 미장 동조 · 오늘 일정 · 어제 잔여 + AI가 고른 주의 1가지."
      prdSection="§5"
      stage="M1~M2"
    />
  );
}
