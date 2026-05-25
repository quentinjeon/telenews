"use client";

/**
 * RoleGate — client-side wrapper that gates server-rendered children.
 *
 * Lets you keep server components (and their metadata exports) while still
 * applying the useRequireRole client gate. Used for admin-only pages that
 * live outside the (admin) route group (e.g. /preview/wow-moments).
 *
 * PRD: Docs/prd/20260525-roles-and-tenancy-prd.md §8
 *
 * Children render only after the auth store hydrates and confirms the role.
 * While checking, a GateLoader is shown. Deny states trigger redirect + toast
 * via useRequireRole itself.
 */
import type { ReactNode } from "react";
import { useRequireRole, type UseRequireRoleOptions } from "@/shared/hooks/useRequireRole";
import { GateLoader } from "@/shared/components/layout/GateLoader";

export interface RoleGateProps extends UseRequireRoleOptions {
  allowed: ReadonlyArray<string>;
  children: ReactNode;
}

export function RoleGate({ allowed, children, ...opts }: RoleGateProps) {
  const state = useRequireRole(allowed, opts);
  if (state !== "ok") return <GateLoader />;
  return <>{children}</>;
}

/** Convenience: ADMIN-only gate. */
export function AdminOnly({
  children,
  ...opts
}: Omit<RoleGateProps, "allowed">) {
  return (
    <RoleGate
      allowed={["ADMIN"]}
      fallback="/preview"
      forbiddenMessage="관리자 전용 화면입니다"
      {...opts}
    >
      {children}
    </RoleGate>
  );
}
