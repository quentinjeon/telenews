/**
 * /me/thesis-report — F3 Thesis Tracker weekly report (STUB)
 *
 * Owner: parallel developer (see Docs/prd/20260525-wow-moments-integration-prd.md §7)
 *
 * When ready, replace with:
 *   - GET /api/v1/theses/weekly-report
 *   - <WeeklyThesisCard /> + dynamic /me/thesis-report/[week] route
 */
import type { Metadata } from "next";
import { ComingSoon } from "@/features/why-moved/components/ComingSoon";

export const metadata: Metadata = {
  title: "가설 트래커 — TeleNews",
};

export default function ThesisReportPage() {
  return (
    <ComingSoon
      feature="F3"
      title="투자 가설 트래커 (Thesis Tracker)"
      sendTime="매주 일요일 21:00 KST"
      summary='종목 추가 시 "왜 샀어요?" 1줄을 받고, 이후 모든 brief에 가설 강화/약화 라벨이 inline으로 붙습니다. 4주간 누적 약화 ≥ 3회면 "재고 필요" 라벨로 정중히 권유.'
      prdSection="§7"
      stage="M5"
    />
  );
}
