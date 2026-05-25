import type { Metadata } from "next";
import { OnboardingFlow } from "@/features/why-moved/components/OnboardingFlow";

export const metadata: Metadata = {
  title: "온보딩 — Why Moved? — TeleNews",
};

export default function OnboardingPage() {
  return (
    <div className="mx-auto flex min-h-[calc(100vh-3.5rem)] w-full max-w-md flex-col">
      <OnboardingFlow />
    </div>
  );
}
