/**
 * /me/settings — Notification settings (STUB)
 *
 * Owner: parallel developer (see Docs/prd/20260525-wow-moments-integration-prd.md §5.5, §14.1)
 *
 * When ready, replace with:
 *   - GET /api/v1/notification-settings
 *   - <NotificationSettingsForm />  (Telegram chat_id, email, time toggles)
 */
import type { Metadata } from "next";
import { ComingSoon } from "@/features/why-moved/components/ComingSoon";

export const metadata: Metadata = {
  title: "알림 설정 — TeleNews",
};

export default function SettingsPage() {
  return (
    <ComingSoon
      feature="횡단"
      title="알림 설정"
      sendTime="언제든"
      summary="채널(Telegram · Email), 발송 시각, 카테고리별 ON/OFF, 토·일·공휴일 토글 등을 한 곳에서. F2~F4 모두가 이 페이지의 설정을 따릅니다."
      prdSection="§5.5 fallback · §14.1"
      stage="M2"
    />
  );
}
