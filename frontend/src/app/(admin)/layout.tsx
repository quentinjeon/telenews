'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { cn } from '@/lib/utils';
import {
  LayoutDashboard,
  Radio,
  FileSearch,
  Tags,
  FileText,
  ArrowLeft,
  Settings,
  LogOut,
  Loader2,
  Sparkles,
  Bot,
  Rss,
  Network,
  Target,
  History,
  BarChart3,
  Newspaper,
  CandlestickChart,
  TrendingUp,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { useLogout } from '@/features/auth/hooks/useAuth';
import { useEffect, useState } from 'react';

// Admin navigation has two sections: live operator tools (top) and
// "legacy" — pages that used to be user-facing but are now operator-only
// because the wedge is Why Moved (briefs) and the news-clustering UI
// stays internal for copyright + focus reasons. Legacy items keep their
// original URLs (/feed, /articles, /analysis, /stocks, /blog) and live
// inside this (admin) route group for the JWT gate.
const adminNavItems = [
  { href: '/dashboard', label: '대시보드', icon: LayoutDashboard },
  { href: '/dashboard/channels', label: '소스 · 테마 관리', icon: Radio },
  { href: '/dashboard/clusters', label: '클러스터 큐레이션', icon: Network },
  { href: '/dashboard/clusters/analytics', label: '클러스터 대시보드', icon: BarChart3 },
  { href: '/dashboard/curation', label: '콘텐츠 큐레이션', icon: FileSearch },
  { href: '/dashboard/feed', label: '피드 발행 규칙', icon: Rss },
  { href: '/dashboard/classification', label: '분류 규칙', icon: Tags },
  { href: '/dashboard/category-anchors', label: 'AI 분류 anchor', icon: Target },
  { href: '/dashboard/dart', label: 'DART 공시', icon: FileText },
  { href: '/dashboard/contents', label: '콘텐츠 만들기', icon: Sparkles },
  { href: '/dashboard/contents/list', label: '콘텐츠 히스토리', icon: History },
  { href: '/dashboard/prompts', label: '프롬프트 관리', icon: Bot },
];

// Legacy user-facing pages — now operator-only. Kept around for
// monitoring/reference; not promoted to the public surface.
const legacyNavItems = [
  { href: '/feed', label: '사용자 피드 (legacy)', icon: Newspaper },
  { href: '/analysis', label: '종목 분석 (legacy)', icon: CandlestickChart },
  { href: '/stocks', label: '종목 목록 (legacy)', icon: TrendingUp },
  { href: '/blog', label: 'AI 블로그 (legacy)', icon: Bot },
];

export default function AdminLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const router = useRouter();
  const { isAuthenticated, username } = useAuthStore();
  const logout = useLogout();
  const [isHydrated, setIsHydrated] = useState(false);

  // Zustand persist 스토어 하이드레이션 대기
  useEffect(() => {
    setIsHydrated(true);
  }, []);

  // 하이드레이션 완료 후 미인증 시 로그인 페이지로 리다이렉트
  useEffect(() => {
    if (isHydrated && !isAuthenticated) {
      router.replace('/login');
    }
  }, [isHydrated, isAuthenticated, router]);

  // 하이드레이션 전이거나 미인증 상태면 로딩 표시 (자식 렌더링 방지)
  if (!isHydrated || !isAuthenticated) {
    return (
      <div className="flex min-h-[calc(100vh-3.5rem)] items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
          <p className="text-sm text-muted-foreground">인증 확인 중...</p>
        </div>
      </div>
    );
  }

  // Note: root layout no longer renders a global Header above admin pages
  // (AppShell skips chrome for the (admin) group), so admin owns the full
  // viewport. Sidebar pins to top-0 and uses h-screen.
  return (
    <div className="flex min-h-screen">
      {/* 관리자 사이드바 */}
      <aside className="hidden w-56 shrink-0 border-r bg-muted/30 md:block">
        <div className="sticky top-0 flex h-screen flex-col p-4">
          {/* 관리자 타이틀 */}
          <div className="mb-6 flex items-center gap-2 px-2">
            <Settings className="h-5 w-5 text-primary" />
            <span className="font-bold text-sm">관리자 패널</span>
          </div>

          {/* 네비게이션 — 운영 도구 + Legacy 사용자 화면 */}
          <nav className="flex flex-col gap-1 overflow-y-auto">
            {adminNavItems.map(({ href, label, icon: Icon }) => {
              // 부모-자식 경로 충돌 방지: 자식 라우트(/contents/list 등)가 있는 메뉴는
              // 정확히 일치할 때만 active. 그 외는 startsWith.
              const hasChildRoute = adminNavItems.some(
                (other) => other.href !== href && other.href.startsWith(`${href}/`),
              );
              const isActive = href === '/dashboard' || hasChildRoute
                ? pathname === href
                : pathname?.startsWith(href);
              return (
                <Link
                  key={href}
                  href={href}
                  className={cn(
                    'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
                    isActive
                      ? 'bg-primary text-primary-foreground'
                      : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
                  )}
                >
                  <Icon className="h-4 w-4" />
                  {label}
                </Link>
              );
            })}

            <div className="my-3 px-3 text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
              Legacy (operator-only)
            </div>
            {legacyNavItems.map(({ href, label, icon: Icon }) => {
              const isActive = pathname === href || pathname?.startsWith(`${href}/`);
              return (
                <Link
                  key={href}
                  href={href}
                  className={cn(
                    'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
                    isActive
                      ? 'bg-primary text-primary-foreground'
                      : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
                  )}
                >
                  <Icon className="h-4 w-4" />
                  {label}
                </Link>
              );
            })}
          </nav>

          {/* 하단: 사용자 정보 + 로그아웃 */}
          <div className="mt-auto space-y-2 border-t pt-4">
            {username && (
              <p className="px-3 text-xs text-muted-foreground">
                👤 {username}
              </p>
            )}
            <Link href="/">
              <Button variant="ghost" className="w-full justify-start gap-2 text-sm">
                <ArrowLeft className="h-4 w-4" />
                사용자 사이트로 이동
              </Button>
            </Link>
            <Button
              variant="ghost"
              className="w-full justify-start gap-2 text-sm text-destructive hover:text-destructive"
              onClick={logout}
            >
              <LogOut className="h-4 w-4" />
              로그아웃
            </Button>
          </div>
        </div>
      </aside>

      {/* 관리자 메인 콘텐츠 */}
      <div className="flex-1 overflow-y-auto">
        <div className="mx-auto max-w-5xl p-6">{children}</div>
      </div>
    </div>
  );
}
