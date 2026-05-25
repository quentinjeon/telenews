"use client";

/**
 * PublicHeader — slim wedge-focused header for /me/*, /login, /register, /blog.
 *
 * Marketing routes (/, /preview, ...) bring their own TopNav inside the
 * LandingHero component, so this header never renders there. Admin routes
 * are gated by (admin)/layout.tsx and render their own chrome.
 *
 * `/blog` (AI 분석 리포트) was promoted from (admin)/blog to the public
 * main nav — see Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4.
 *
 * 모바일: 좌측 햄버거 → Sheet 으로 통합 nav (메인 + me 항목).
 * 데스크톱(sm+): 인라인 nav.
 */
import Link from "next/link";
import { useEffect, useState } from "react";
import { usePathname } from "next/navigation";
import {
  Menu,
  Inbox,
  ListChecks,
  Radio,
  Briefcase,
  History,
  Sunrise,
  Target,
  BookOpen,
  Settings,
  LogIn,
  LogOut,
  type LucideIcon,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Sheet, SheetContent, SheetTrigger } from "@/components/ui/sheet";
import { useAuthStore } from "@/features/auth/stores/authStore";
import { useLogout } from "@/features/auth/hooks/useAuth";
import { cn } from "@/lib/utils";

interface NavItem {
  href: string;
  label: string;
  icon: LucideIcon;
  exact?: boolean;
}

// 메인 네비 (모두 노출)
const MAIN_NAV: NavItem[] = [
  { href: "/blog", label: "AI 분석 리포트", icon: BookOpen },
];

// /me 사이드바와 동일 구조 — 인증된 사용자에게만 노출.
// /me/layout.tsx 의 meNavItems 와 동기화 유지.
const ME_NAV: NavItem[] = [
  { href: "/me", label: "내 Brief", icon: Inbox, exact: true },
  { href: "/me/watchlist", label: "관심종목", icon: ListChecks },
  { href: "/me/connectors", label: "알림 채널 연결", icon: Radio },
  { href: "/me/daily-digest", label: "일일 다이제스트", icon: Sunrise },
  { href: "/me/thesis-report", label: "가설 트래커", icon: Target },
  { href: "/me/diary", label: "다이어리", icon: BookOpen },
  { href: "/me/settings", label: "알림 설정", icon: Settings },
  { href: "/me/portfolio", label: "포트폴리오", icon: Briefcase },
  { href: "/me/decisions", label: "의사결정 이력", icon: History },
];

export function PublicHeader() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const userId = useAuthStore((s) => s.userId);
  const role = useAuthStore((s) => s.role);
  const username = useAuthStore((s) => s.username);
  const [hydrated, setHydrated] = useState(false);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const pathname = usePathname();
  const logout = useLogout();
  useEffect(() => setHydrated(true), []);

  // ADMIN 은 userId 없이도 (env 계정) 헤더에서 dashboard 진입 가능해야 함.
  // 일반 USER 는 DB userId 가 있어야 본인 데이터 접근 가능 → 둘 다 분기.
  const isAdmin = hydrated && isAuthenticated && role === 'ADMIN';
  const showAuthed = hydrated && isAuthenticated && userId != null;
  const isBlog = pathname?.startsWith('/blog') ?? false;

  return (
    <header
      className="sticky top-0 z-40 flex h-14 items-center gap-2 border-b bg-background/95 px-3 backdrop-blur supports-[backdrop-filter]:bg-background/60 sm:gap-4 sm:px-6"
    >
      {/* 모바일 햄버거 — sm 이상에서 숨김 */}
      <Sheet open={mobileNavOpen} onOpenChange={setMobileNavOpen}>
        <SheetTrigger
          suppressHydrationWarning
          className="inline-flex h-10 w-10 items-center justify-center rounded-md text-muted-foreground transition-colors active:translate-y-px active:bg-muted sm:hidden"
          aria-label="메뉴 열기"
        >
          <Menu className="h-5 w-5" />
        </SheetTrigger>
        <SheetContent side="left" className="w-72 p-0">
          <MobileNavBody
            mainNav={MAIN_NAV}
            meNav={ME_NAV}
            pathname={pathname ?? ''}
            showAuthed={showAuthed}
            isAdmin={isAdmin}
            username={username}
            onClose={() => setMobileNavOpen(false)}
            onLogout={() => {
              setMobileNavOpen(false);
              logout();
            }}
          />
        </SheetContent>
      </Sheet>

      <Link href="/" className="flex items-center gap-2">
        <span aria-hidden="true" className="text-lg">
          📡
        </span>
        <strong className="text-base font-bold tracking-tight">
          TeleNews
        </strong>
        <span className="ml-1 hidden whitespace-nowrap rounded-full border border-dashed border-border px-2 py-0.5 text-[11px] text-muted-foreground sm:inline">
          Why Moved?
        </span>
      </Link>

      {/* 중앙 메인 네비 — sm 이상에서만 (모바일은 햄버거 안에) */}
      <nav className="ml-6 hidden items-center gap-1 sm:flex">
        <Link
          href="/blog"
          className={cn(
            'inline-flex items-center gap-2 rounded-md px-3 py-1.5 text-sm font-medium transition-colors',
            isBlog
              ? 'bg-accent text-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-foreground',
          )}
        >
          <span>AI 분석 리포트</span>
          {/* 🤖 라이브 배지 — agent가 활동 중임을 알리는 시각 신호 */}
          <span
            className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-1.5 py-0.5 text-[9px] font-semibold uppercase tracking-wider text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-400"
            title="에이전트가 자동으로 분석글을 발행합니다"
          >
            <span className="inline-block h-1 w-1 animate-pulse rounded-full bg-emerald-500" />
            LIVE
          </span>
        </Link>
      </nav>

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
        {isAdmin ? (
          <Link
            href="/dashboard"
            className="hidden whitespace-nowrap rounded-md border border-dashed border-border px-2 py-1 text-xs font-medium text-foreground hover:bg-muted sm:inline-flex sm:items-center sm:gap-1"
            aria-label="관리자 패널로 이동"
          >
            🛠 <span>관리자 패널</span>
          </Link>
        ) : null}
        {showAuthed || isAdmin ? null : (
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

interface MobileNavBodyProps {
  mainNav: NavItem[];
  meNav: NavItem[];
  pathname: string;
  showAuthed: boolean;
  isAdmin: boolean;
  username: string | null;
  onClose: () => void;
  onLogout: () => void;
}

function MobileNavBody({
  mainNav,
  meNav,
  pathname,
  showAuthed,
  isAdmin,
  username,
  onClose,
  onLogout,
}: MobileNavBodyProps) {
  return (
    <div className="flex h-full flex-col">
      {/* 헤더 — 브랜드 */}
      <div className="flex h-14 items-center gap-2 border-b px-4">
        <span aria-hidden="true" className="text-lg">
          📡
        </span>
        <strong className="text-base font-bold tracking-tight">
          TeleNews
        </strong>
      </div>

      {/* 사용자 정보 */}
      {showAuthed && username && (
        <div className="border-b bg-muted/30 px-4 py-3">
          <p className="text-[11px] uppercase tracking-wider text-muted-foreground">
            로그인
          </p>
          <p className="mt-0.5 text-sm font-bold">{username}</p>
        </div>
      )}

      {/* 메인 네비 */}
      <nav className="flex-1 overflow-y-auto p-3">
        <div className="mb-1 px-2 text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
          탐색
        </div>
        <div className="flex flex-col gap-1">
          {mainNav.map(({ href, label, icon: Icon, exact }) => (
            <NavLink
              key={href}
              href={href}
              label={label}
              icon={Icon}
              active={exact ? pathname === href : pathname.startsWith(href)}
              onClick={onClose}
            />
          ))}
          {isAdmin && (
            <NavLink
              href="/dashboard"
              label="관리자 패널"
              icon={Settings}
              active={pathname.startsWith('/dashboard')}
              onClick={onClose}
              accent="admin"
            />
          )}
        </div>

        {/* /me 사이드바 — 인증된 사용자에게만 */}
        {showAuthed && (
          <>
            <div className="mb-1 mt-4 px-2 text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
              내 계정
            </div>
            <div className="flex flex-col gap-1">
              {meNav.map(({ href, label, icon: Icon, exact }) => (
                <NavLink
                  key={href}
                  href={href}
                  label={label}
                  icon={Icon}
                  active={
                    exact ? pathname === href : pathname.startsWith(href)
                  }
                  onClick={onClose}
                />
              ))}
            </div>
          </>
        )}
      </nav>

      {/* 하단 — 로그인/로그아웃 */}
      <div className="border-t p-3">
        {showAuthed ? (
          <button
            onClick={onLogout}
            className="flex h-10 w-full items-center gap-2 rounded-lg px-3 text-sm font-medium text-destructive transition-colors active:translate-y-px active:bg-muted"
          >
            <LogOut className="h-4 w-4" />
            로그아웃
          </button>
        ) : (
          <Link
            href="/login"
            onClick={onClose}
            className="flex h-10 w-full items-center gap-2 rounded-lg px-3 text-sm font-medium text-foreground transition-colors active:translate-y-px active:bg-muted"
          >
            <LogIn className="h-4 w-4" />
            로그인
          </Link>
        )}
      </div>
    </div>
  );
}

function NavLink({
  href,
  label,
  icon: Icon,
  active,
  onClick,
  accent,
}: {
  href: string;
  label: string;
  icon: LucideIcon;
  active: boolean;
  onClick: () => void;
  accent?: 'admin';
}) {
  return (
    <Link
      href={href}
      onClick={onClick}
      className={cn(
        'flex h-10 items-center gap-3 rounded-lg px-3 text-sm font-medium transition-colors',
        active
          ? 'bg-primary text-primary-foreground'
          : 'text-muted-foreground active:translate-y-px active:bg-muted',
        accent === 'admin' &&
          !active &&
          'border border-dashed border-border',
      )}
    >
      <Icon className="h-4 w-4 shrink-0" />
      <span className="truncate">{label}</span>
    </Link>
  );
}
