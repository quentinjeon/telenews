"use client";

/**
 * useRequireRole — pathname-aware role gate.
 *
 * PRD: Docs/prd/20260525-roles-and-tenancy-prd.md §8
 *
 * Three outcomes (matching the PRD's 3 gate patterns):
 *   - "loading"      : auth store hasn't hydrated yet → render a loader
 *   - "ok"           : current user is allowed → render the page
 *   - "denied:401"   : not authenticated → redirect to /login + toast
 *   - "denied:403"   : authenticated but wrong role → redirect to fallback + toast
 *
 * The hook itself does the redirect + toast. Callers just check `state` to
 * decide whether to render a loader vs the real page.
 *
 * Usage:
 *   const gate = useRequireRole(['ADMIN'], { fallback: '/me' });
 *   if (gate !== 'ok') return <Loader />;
 *   return <RealPage />;
 *
 * Why client-side gate (and not middleware)?
 *   - Auth state lives in Zustand-persisted localStorage (set on login response).
 *     Middleware sees only cookies, which we don't issue. Server-side gate would
 *     require an httpOnly cookie + a refactor of the auth flow.
 *   - This is a *secondary* defense; the *primary* defense is the backend
 *     enforcing /api/v1/users/me/* by JWT user_id. UI gate prevents accidental
 *     navigation, not motivated attackers.
 *   - Vercel Authentication (CLAUDE.md) is the *primary* defense for the whole
 *     site during the private demo phase.
 */
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { useAuthStore } from "@/features/auth/stores/authStore";

export type GateState = "loading" | "ok" | "denied:401" | "denied:403";

export interface UseRequireRoleOptions {
  /** Where to send a wrong-role user. Defaults to `/me`. */
  fallback?: string;
  /** Override the 401 toast copy. */
  unauthMessage?: string;
  /** Override the 403 toast copy. */
  forbiddenMessage?: string;
  /** Override the 401 destination (default `/login`). */
  unauthRedirect?: string;
}

export function useRequireRole(
  allowed: ReadonlyArray<string>,
  opts: UseRequireRoleOptions = {},
): GateState {
  const router = useRouter();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const role = useAuthStore((s) => s.role);

  // Zustand persist hydration — first render is SSR-empty, second is the
  // real persisted state. Without this guard a logged-in user briefly
  // sees the denial branch and gets bounced.
  const [hydrated, setHydrated] = useState(false);
  useEffect(() => setHydrated(true), []);

  const {
    fallback = "/me",
    unauthMessage = "로그인이 필요합니다",
    forbiddenMessage = "관리자 전용 화면입니다",
    unauthRedirect = "/login",
  } = opts;

  // Compute state without firing side-effects in render.
  let state: GateState;
  if (!hydrated) state = "loading";
  else if (!isAuthenticated) state = "denied:401";
  else if (role && allowed.includes(role)) state = "ok";
  else state = "denied:403";

  useEffect(() => {
    if (state === "denied:401") {
      toast.error(unauthMessage);
      router.replace(unauthRedirect);
    } else if (state === "denied:403") {
      toast.error(forbiddenMessage);
      router.replace(fallback);
    }
  }, [
    state,
    router,
    unauthMessage,
    unauthRedirect,
    forbiddenMessage,
    fallback,
  ]);

  return state;
}
