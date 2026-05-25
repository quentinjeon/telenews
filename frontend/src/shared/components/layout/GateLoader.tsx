/**
 * GateLoader — shared loader shown while useRequireRole is hydrating or
 * mid-redirect. Matches the pattern from (admin)/layout.tsx so admin /me/*
 * /onboarding all show the same loading affordance.
 */
import { Loader2 } from "lucide-react";

export interface GateLoaderProps {
  message?: string;
}

export function GateLoader({ message = "인증 확인 중..." }: GateLoaderProps) {
  return (
    <div className="flex min-h-[calc(100vh-3.5rem)] items-center justify-center">
      <div className="flex flex-col items-center gap-3">
        <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
        <p className="text-sm text-muted-foreground">{message}</p>
      </div>
    </div>
  );
}
