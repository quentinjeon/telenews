"use client";

/**
 * PublicHeader — slim wedge-focused header for /me/*, /login, /register.
 *
 * Marketing routes (/, /preview, ...) bring their own TopNav inside the
 * LandingHero component, so this header never renders there. Admin routes
 * are gated by (admin)/layout.tsx and render their own chrome.
 */
import Link from "next/link";
import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { useAuthStore } from "@/features/auth/stores/authStore";

export function PublicHeader() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const userId = useAuthStore((s) => s.userId);
  const [hydrated, setHydrated] = useState(false);
  useEffect(() => setHydrated(true), []);

  const showAuthed = hydrated && isAuthenticated && userId != null;

  return (
    <header
      className="sticky top-0 z-40 flex h-14 items-center border-b bg-background/95 px-4 backdrop-blur supports-[backdrop-filter]:bg-background/60 sm:px-6"
    >
      <Link href="/" className="flex items-center gap-2">
        <span aria-hidden="true" className="text-lg">
          📡
        </span>
        <strong className="text-base font-bold tracking-tight">
          OpenClaw
        </strong>
        <span className="ml-1 hidden whitespace-nowrap rounded-full border border-dashed border-border px-2 py-0.5 text-[11px] text-muted-foreground sm:inline">
          Why Moved?
        </span>
      </Link>

      <div className="ml-auto flex items-center gap-2">
        {showAuthed ? (
          <>
            <Link
              href="/me/watchlist"
              className="hidden text-sm text-muted-foreground hover:text-foreground sm:inline"
            >
              관심종목
            </Link>
            <Link
              href="/me"
              className="hidden text-sm text-muted-foreground hover:text-foreground sm:inline"
            >
              내 Brief
            </Link>
          </>
        ) : null}
        {showAuthed ? null : (
          <Link href="/login">
            <Button variant="ghost" size="sm">
              로그인
            </Button>
          </Link>
        )}
        <Link href="/onboarding">
          <Button size="sm">시작하기 →</Button>
        </Link>
      </div>
    </header>
  );
}
