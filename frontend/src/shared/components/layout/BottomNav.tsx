'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { Home, Flame, BookOpen } from 'lucide-react';

const NAV_ITEMS = [
  { href: '/', label: '피드', icon: Home },
  { href: '/blog', label: '블로그', icon: BookOpen },
];

/**
 * 모바일 전용 하단 네비게이션 바 (md 이상에서 숨김)
 */
export function BottomNav() {
  const pathname = usePathname();

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-50 flex h-bottom-nav items-center justify-around border-t bg-background/95 backdrop-blur pb-safe-bottom md:hidden">
      {NAV_ITEMS.map(({ href, label, icon: Icon }) => {
        const active =
          href === '/' ? pathname === '/' : pathname.startsWith(href);
        return (
          <Link
            key={href}
            href={href}
            className={`flex flex-col items-center gap-0.5 px-5 py-1 text-xs font-medium transition-colors ${
              active
                ? 'text-primary'
                : 'text-muted-foreground hover:text-foreground'
            }`}
          >
            <Icon className="h-5 w-5" aria-hidden />
            {label}
          </Link>
        );
      })}
    </nav>
  );
}
