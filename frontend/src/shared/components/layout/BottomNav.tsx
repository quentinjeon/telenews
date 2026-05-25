'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  Rss,
  CandlestickChart,
  FileText,
  User,
  type LucideIcon,
} from 'lucide-react';

interface NavItem {
  href: string;
  label: string;
  icon: LucideIcon;
  /** 활성 판정: 정확히 일치할 때만 true 여야 하면 true */
  exact?: boolean;
}

const NAV_ITEMS: NavItem[] = [
  { href: '/', label: '홈', icon: Rss, exact: true },
  { href: '/analysis', label: '분석', icon: CandlestickChart },
  { href: '/blog', label: '블로그', icon: FileText },
  { href: '/me', label: '마이', icon: User },
];

/**
 * 모바일 전용 하단 네비게이션 바 (md 이상에서 숨김).
 *
 * 디자인: brand canon v2 의 `ui_kits/mobile/_shared/mobile-shared.jsx`
 * - 4탭 grid (홈 · 분석 · 블로그 · 마이)
 * - 활성: text-foreground + 굵은 stroke + semibold
 * - 비활성: text-muted-foreground + 얇은 stroke + medium
 * - safe-area inset 자동 padding
 */
export function BottomNav() {
  const pathname = usePathname();

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-50 border-t bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/70 pb-safe-bottom md:hidden">
      <ul className="grid h-14 grid-cols-4">
        {NAV_ITEMS.map(({ href, label, icon: Icon, exact }) => {
          const active = exact
            ? pathname === href
            : pathname === href || pathname.startsWith(`${href}/`);
          return (
            <li key={href}>
              <Link
                href={href}
                className={`flex h-full w-full flex-col items-center justify-center gap-0.5 transition-colors active:translate-y-px active:bg-muted ${
                  active ? 'text-foreground' : 'text-muted-foreground'
                }`}
                aria-current={active ? 'page' : undefined}
              >
                <Icon
                  className="h-5 w-5"
                  strokeWidth={active ? 2.2 : 1.8}
                  aria-hidden
                />
                <span
                  className={`text-[11px] ${active ? 'font-semibold' : 'font-medium'}`}
                >
                  {label}
                </span>
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
