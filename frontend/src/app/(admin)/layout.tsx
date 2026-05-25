'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useState } from 'react';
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
  Menu,
  Cpu,
  Inbox,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Sheet, SheetContent, SheetTrigger } from '@/components/ui/sheet';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { useLogout } from '@/features/auth/hooks/useAuth';
import { useRequireRole } from '@/shared/hooks/useRequireRole';
import { GateLoader } from '@/shared/components/layout/GateLoader';

// Admin navigation has two sections: live operator tools (top) and
// "legacy" — pages that used to be user-facing but are now operator-only
// because the wedge is Why Moved (briefs) and the news-clustering UI
// stays internal for copyright + focus reasons. Legacy items keep their
// original URLs (/feed, /articles, /analysis, /stocks, /blog) and live
// inside this (admin) route group for the JWT gate.
const adminNavItems = [
  { href: '/dashboard', label: '대시보드', icon: LayoutDashboard },
  { href: '/dashboard/briefings', label: 'Brief 검수 큐', icon: Inbox },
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
  // agent-wallet 자율 발행 모니터링 — trace timeline, 정책 결정, KPI, few-shots.
  // 페이지 코드: /(admin)/dashboard/agent/page.tsx
  { href: '/dashboard/agent', label: '자율 에이전트', icon: Cpu },
];

// Legacy user-facing pages — now operator-only. Kept around for
// monitoring/reference; not promoted to the public surface.
// Note: /blog was promoted to the public main nav as "AI 분석 리포트"
// (the agent-wallet customer-attraction channel) and removed from here.
// See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4 (Part B)
const legacyNavItems = [
  { href: '/feed', label: '사용자 피드 (legacy)', icon: Newspaper },
  { href: '/analysis', label: '종목 분석 (legacy)', icon: CandlestickChart },
  { href: '/stocks', label: '종목 목록 (legacy)', icon: TrendingUp },
];

export default function AdminLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const username = useAuthStore((s) => s.username);
  const logout = useLogout();
  // 모바일 Sheet open state — Link 클릭 시 자동 close 위해 controlled
  const [mobileNavOpen, setMobileNavOpen] = useState(false);

  // PRD: Docs/prd/20260525-roles-and-tenancy-prd.md §5
  // (admin) 라우트 그룹은 ADMIN-only. USER 가 직접 진입하면 /me 로
  // redirect + toast. Anonymous 는 /login 으로.
  const gate = useRequireRole(['ADMIN'], {
    fallback: '/me',
    forbiddenMessage: '관리자 전용 화면입니다',
  });
  if (gate !== 'ok') return <GateLoader />;

  // 현재 페이지 타이틀 (모바일 topbar 에 표시)
  const allNavItems = [...adminNavItems, ...legacyNavItems];
  const currentNav =
    allNavItems.find((it) =>
      it.href === '/dashboard'
        ? pathname === it.href
        : pathname?.startsWith(it.href),
    ) ?? null;
  const pageTitle = currentNav?.label ?? '관리자';

  // 사이드바 콘텐츠 — 데스크톱 aside / 모바일 Sheet 모두에서 재사용
  const sidebarBody = (
    <div className="flex h-full flex-col p-4">
      {/* 관리자 타이틀 */}
      <div className="mb-6 flex items-center gap-2 px-2">
        <Settings className="h-5 w-5 text-primary" />
        <span className="text-sm font-bold">관리자 패널</span>
      </div>

      {/* 네비게이션 — 운영 도구 + Legacy 사용자 화면 */}
      <nav className="flex flex-col gap-1 overflow-y-auto">
        {adminNavItems.map(({ href, label, icon: Icon }) => {
          // 부모-자식 경로 충돌 방지: 자식 라우트(/contents/list 등)가 있는 메뉴는
          // 정확히 일치할 때만 active. 그 외는 startsWith.
          const hasChildRoute = adminNavItems.some(
            (other) => other.href !== href && other.href.startsWith(`${href}/`),
          );
          const isActive =
            href === '/dashboard' || hasChildRoute
              ? pathname === href
              : pathname?.startsWith(href);
          return (
            <Link
              key={href}
              href={href}
              onClick={() => setMobileNavOpen(false)}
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
          const isActive =
            pathname === href || pathname?.startsWith(`${href}/`);
          return (
            <Link
              key={href}
              href={href}
              onClick={() => setMobileNavOpen(false)}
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
          <p className="px-3 text-xs text-muted-foreground">👤 {username}</p>
        )}
        <Link href="/" onClick={() => setMobileNavOpen(false)}>
          <Button
            variant="ghost"
            className="w-full justify-start gap-2 text-sm"
          >
            <ArrowLeft className="h-4 w-4" />
            사용자 사이트로 이동
          </Button>
        </Link>
        <Button
          variant="ghost"
          className="w-full justify-start gap-2 text-sm text-destructive hover:text-destructive"
          onClick={() => {
            setMobileNavOpen(false);
            logout();
          }}
        >
          <LogOut className="h-4 w-4" />
          로그아웃
        </Button>
      </div>
    </div>
  );

  // Note: root layout no longer renders a global Header above admin pages
  // (AppShell skips chrome for the (admin) group), so admin owns the full
  // viewport. Sidebar pins to top-0 and uses h-screen on desktop.
  // Mobile: Sheet-based hamburger nav + sticky topbar with current page title.
  return (
    <div className="flex min-h-screen">
      {/* 관리자 사이드바 — 데스크톱 */}
      <aside className="hidden w-56 shrink-0 border-r bg-muted/30 md:block">
        <div className="sticky top-0 h-screen">{sidebarBody}</div>
      </aside>

      {/* 관리자 메인 콘텐츠 */}
      <div className="flex min-w-0 flex-1 flex-col overflow-y-auto">
        {/* 모바일 sticky topbar — 햄버거 + 현재 페이지 타이틀 */}
        <header className="sticky top-0 z-40 flex h-12 items-center gap-2 border-b bg-background/95 px-2 backdrop-blur supports-[backdrop-filter]:bg-background/70 md:hidden">
          <Sheet open={mobileNavOpen} onOpenChange={setMobileNavOpen}>
            <SheetTrigger
              suppressHydrationWarning
              className="inline-flex h-10 w-10 items-center justify-center rounded-md text-muted-foreground active:translate-y-px active:bg-muted"
              aria-label="관리자 메뉴 열기"
            >
              <Menu className="h-5 w-5" />
            </SheetTrigger>
            <SheetContent
              side="left"
              className="w-72 bg-muted/30 p-0"
            >
              {sidebarBody}
            </SheetContent>
          </Sheet>
          <div className="flex min-w-0 items-center gap-1.5 text-sm font-semibold">
            <Settings className="h-4 w-4 shrink-0 text-primary" />
            <span className="truncate">{pageTitle}</span>
          </div>
        </header>

        <div className="mx-auto w-full max-w-5xl p-3 sm:p-4 md:p-6">
          {children}
        </div>
      </div>
    </div>
  );
}
