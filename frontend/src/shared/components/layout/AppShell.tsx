"use client";

/**
 * AppShell — pathname-aware chrome dispatcher.
 *
 * The product has three surfaces with very different chrome needs:
 *
 *  1. Marketing (Why Moved wedge): /, /preview, /onboarding, /b/[id]
 *     - No global header/sidebar. LandingHero & friends ship their own
 *       branded TopNav + Footer.
 *
 *  2. User app: /me/*, /login, /register
 *     - Light global header (logo + auth area). No 13-category sidebar
 *       (clustering UI is admin-only now). /me has its own left rail layout.
 *
 *  3. Admin: everything under (admin) — /dashboard/*, plus legacy moved
 *     pages /feed, /articles, /analysis, /stocks.
 *     - (admin)/layout.tsx already supplies the operator chrome. We just
 *       skip the public header here.
 *
 *  Note: /blog used to live in (admin), but was promoted to the public
 *  surface as "AI 분석 리포트" — the agent-wallet autonomous publishing
 *  channel. It now uses the standard PublicHeader + Footer chrome (the
 *  default bucket below).
 *  See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4 (Part B).
 *
 * Keep this list in sync with src/app/ — adding a new top-level route
 * means deciding which bucket it falls into.
 */
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { PublicHeader } from "./PublicHeader";
import { Footer } from "./Footer";

const MARKETING_PREFIXES = ["/preview", "/onboarding", "/b/"];

// (admin) route group URLs — these all auth-gate via (admin)/layout.tsx
// and bring their own chrome. We render children bare so the admin
// AdminLayout owns the viewport.
const ADMIN_PREFIXES = [
  "/dashboard",
  "/feed",
  "/articles",
  "/analysis",
  "/stocks",
];

function isMarketing(path: string): boolean {
  if (path === "/") return true;
  return MARKETING_PREFIXES.some((p) => path === p || path.startsWith(`${p}/`));
}

function isAdmin(path: string): boolean {
  return ADMIN_PREFIXES.some((p) => path === p || path.startsWith(`${p}/`));
}

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname() ?? "/";

  // Marketing & admin both manage their own chrome → render bare.
  if (isMarketing(pathname) || isAdmin(pathname)) {
    return <>{children}</>;
  }

  // /me/*, /login, /register, anything else logged-in user-facing.
  return (
    <div className="flex min-h-screen flex-col">
      <PublicHeader />
      <main className="flex-1">{children}</main>
      <Footer />
    </div>
  );
}
