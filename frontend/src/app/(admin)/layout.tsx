'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { cn } from '@/lib/utils';
import {
  LayoutDashboard,
  Radio,
  FileSearch,
  Tag,
  ArrowLeft,
  Settings,
  LogOut,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { useLogout } from '@/features/auth/hooks/useAuth';
import { useEffect } from 'react';

const adminNavItems = [
  { href: '/dashboard', label: '대시보드', icon: LayoutDashboard },
  { href: '/dashboard/channels', label: '소스 관리', icon: Radio },
  { href: '/dashboard/themes', label: '테마 관리', icon: Tag },
  { href: '/dashboard/curation', label: '뉴스 큐레이션', icon: FileSearch },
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

  // 미인증 시 로그인 페이지로 리다이렉트
  useEffect(() => {
    if (!isAuthenticated) {
      router.replace('/login');
    }
  }, [isAuthenticated, router]);

  return (
    <div className="flex min-h-[calc(100vh-3.5rem)]">
      {/* 관리자 사이드바 */}
      <aside className="hidden w-56 shrink-0 border-r bg-muted/30 md:block">
        <div className="sticky top-14 flex h-[calc(100vh-3.5rem)] flex-col p-4">
          {/* 관리자 타이틀 */}
          <div className="mb-6 flex items-center gap-2 px-2">
            <Settings className="h-5 w-5 text-primary" />
            <span className="font-bold text-sm">관리자 패널</span>
          </div>

          {/* 네비게이션 */}
          <nav className="flex flex-col gap-1">
            {adminNavItems.map(({ href, label, icon: Icon }) => {
              const isActive = pathname === href;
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
                뉴스 피드로 돌아가기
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
