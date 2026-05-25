import type { Metadata } from "next";
import { LandingHero } from "@/features/why-moved/components/LandingHero";

export const metadata: Metadata = {
  title: "Why Moved? — OpenClaw",
};

export default function WhyMovedLandingPage() {
  // Dual-render to honor design's distinct desktop/mobile layouts.
  // Each variant is naturally laid out for its viewport; CSS visibility
  // toggles which is shown. SSR-safe (both render, no useEffect).
  return (
    <>
      <div className="hidden md:block">
        <LandingHero variant="B" viewport="desktop" />
      </div>
      <div className="md:hidden">
        <LandingHero variant="B" viewport="mobile" />
      </div>
    </>
  );
}
