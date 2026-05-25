"use client";

import { BriefReviewQueue } from "@/features/briefings/components/BriefReviewQueue";
import { ManualClaimForm } from "@/features/briefings/components/ManualClaimForm";

export default function BriefReviewPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Brief 검수 큐</h1>
        <p className="mt-1 text-muted-foreground">
          Trigger Engine 이 발동한 brief 를 검수하고 Telegram 발송 여부를
          결정합니다. Stage 1 정책: 모든 brief 운영자 검수 필수.
        </p>
      </div>

      <BriefReviewQueue />

      <section className="space-y-2">
        <h2 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
          Telegram 수동 매핑 (임시)
        </h2>
        <ManualClaimForm />
      </section>
    </div>
  );
}
