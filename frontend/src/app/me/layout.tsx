'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import {
  ListChecks,
  History,
  LogOut,
  Loader2,
  Briefcase,
  Inbox,
  Sunrise,
  Target,
  BookOpen,
  Settings,
  Radio,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { useLogout } from '@/features/auth/hooks/useAuth';

// /me nav.
//
//   "Live"   — 이미 동작하는 페이지 (Brief 인박스 · 관심종목)
//   "Soon"   — 다른 개발자가 구현 중인 F2/F3/F4 슬롯 (Coming soon stub)
//   "기타"   — Stage 4에 정리 예정 (portfolio · decisions)
//
// IA 슬롯을 미리 잡아두어야 사이드바 링크가 깨지지 않고, 백엔드 붙는 순서에
// 맞춰 stub 페이지를 실제 구현으로 교체하기만 하면 됨. PRD §14.1 매핑.
const meNavItems = [
  // Live
  { href: '/me', label: '내 Brief', icon: Inbox, exact: true, group: 'live' },
  { href: '/me/watchlist', label: '관심종목', icon: ListChecks, group: 'live' },
  { href: '/me/connectors', label: '알림 채널 연결', icon: Radio, group: 'live' },
  // Soon
  { href: '/me/daily-digest', label: '일일 다이제스트', icon: Sunrise, group: 'soon' },
  { href: '/me/thesis-report', label: '가설 트래커', icon: Target, group: 'soon' },
  { href: '/me/diary', label: '다이어리', icon: BookOpen, group: 'soon' },
  { href: '/me/settings', label: '알림 설정', icon: Settings, group: 'soon' },
  // 기타 (Stage 4 정리 예정)
  { href: '/me/portfolio', label: '포트폴리오', icon: Briefcase, group: 'misc' },
  { href: '/me/decisions', label: '의사결정 이력', icon: History, group: 'misc' },
];

export default function MeLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const router = useRouter();
  const { isAuthenticated, username, userId } = useAuthStore();
  const logout = useLogout();
  const [isHydrated, setIsHydrated] = useState(false);

  useEffect(() => {
    setIsHydrated(true);
  }, []);

  useEffect(() => {
    if (isHydrated && !isAuthenticated) {
      router.replace('/login');
    }
  }, [isHydrated, isAuthenticated, router]);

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

  if (userId == null) {
    return (
      <div className="flex min-h-[calc(100vh-3.5rem)] items-center justify-center p-6">
        <div className="max-w-md rounded-lg border border-amber-300 bg-amber-50 p-6 text-sm text-amber-900 dark:bg-amber-950/40 dark:text-amber-100">
          <p className="mb-3 font-semibold">개인화 기능은 DB 가입 사용자만 사용할 수 있습니다.</p>
          <p className="mb-4">
            현재 로그인은 환경변수 기반의 관리자 계정입니다. 회원가입 후 다시 로그인해주세요.
          </p>
          <Link href="/register">
            <Button>회원가입 하러 가기</Button>
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-[calc(100vh-3.5rem)]">
      <aside className="hidden w-56 shrink-0 border-r bg-muted/30 md:block">
        <div className="sticky top-14 flex h-[calc(100vh-3.5rem)] flex-col p-4">
          <div className="mb-6 px-2">
            <p className="text-xs uppercase tracking-wide text-muted-foreground">
              내 계정
            </p>
            <p className="mt-1 font-bold text-sm">{username}</p>
          </div>

          <nav className="flex flex-col gap-1 overflow-y-auto">
            {(['live', 'soon', 'misc'] as const).map((group) => {
              const items = meNavItems.filter((i) => i.group === group);
              if (items.length === 0) return null;
              return (
                <div key={group} className="flex flex-col gap-1">
                  {group !== 'live' && (
                    <div className="mt-3 px-3 text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
                      {group === 'soon' ? 'Coming soon' : 'Stage 4 정리 예정'}
                    </div>
                  )}
                  {items.map(({ href, label, icon: Icon, exact }) => {
                    const isActive = exact
                      ? pathname === href
                      : pathname?.startsWith(href);
                    return (
                      <Link
                        key={href}
                        href={href}
                        className={cn(
                          'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                          isActive
                            ? 'bg-primary text-primary-foreground'
                            : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
                        )}
                      >
                        <Icon className="h-4 w-4" />
                        <span className="flex-1">{label}</span>
                        {group === 'soon' && !isActive && (
                          <span className="inline-flex h-4 items-center rounded border border-dashed border-border px-1 text-[9px] font-semibold uppercase tracking-wider">
                            Soon
                          </span>
                        )}
                      </Link>
                    );
                  })}
                </div>
              );
            })}
          </nav>

          <div className="mt-auto border-t pt-4">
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

      <div className="flex-1 overflow-y-auto">
        <div className="mx-auto max-w-5xl p-6">{children}</div>
      </div>
    </div>
  );
}
