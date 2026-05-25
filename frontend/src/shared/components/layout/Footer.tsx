'use client';

import { usePathname } from 'next/navigation';

/**
 * 푸터.
 *
 * Brand canon v2 모바일 시안 §7 이식 노트:
 * - 모바일(md 미만) 에서는 푸터를 `/me` 라우트에서만 노출.
 * - 데스크톱(md+) 에서는 모든 라우트에서 그대로 노출.
 */
export const Footer = () => {
  const pathname = usePathname();
  const isMobileFooterRoute =
    pathname === '/me' || pathname.startsWith('/me/');

  return (
    <footer
      className={`border-t bg-background py-6 ${
        isMobileFooterRoute ? 'block' : 'hidden md:block'
      }`}
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col items-center justify-between gap-4 sm:flex-row">
          <p className="text-sm text-muted-foreground">
            © 2026 TeleNews. 텔레그램 금융 뉴스 AI 큐레이션.
          </p>
          <div className="flex gap-4 text-sm text-muted-foreground">
            <a href="#" className="hover:text-foreground transition-colors">
              이용약관
            </a>
            <a href="#" className="hover:text-foreground transition-colors">
              개인정보처리방침
            </a>
          </div>
        </div>
      </div>
    </footer>
  );
};
