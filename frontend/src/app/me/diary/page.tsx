/**
 * /me/diary — F4 Portfolio Diary calendar (STUB)
 *
 * Owner: parallel developer (see Docs/prd/20260525-wow-moments-integration-prd.md §8)
 *
 * Dynamic routes also reserved for that dev:
 *   /me/diary/[date]              — DailyDiaryCard
 *   /me/diary/weekly/[week]       — WeeklyRecapCard
 *   /me/diary/wrapped/[year]      — YearlyWrapped
 *   /api/og/diary/[type]/[date]/[userId] — Next.js ImageResponse
 */
import type { Metadata } from "next";
import { ComingSoon } from "@/features/why-moved/components/ComingSoon";

export const metadata: Metadata = {
  title: "포트폴리오 다이어리 — OpenClaw",
};

export default function DiaryPage() {
  return (
    <ComingSoon
      feature="F4"
      title="포트폴리오 다이어리 (Portfolio Diary)"
      sendTime="매일 15:30 · 일요일 21:00 · 12/31"
      summary="매일 마감 후 카드 1장, 일요일 weekly recap, 12/31 Spotify Wrapped식 yearly. 받은 brief 개수, 가장 움직인 종목, 가설 적중률, N주년 뱃지."
      prdSection="§8"
      stage="M6 (Stage 3)"
    />
  );
}
