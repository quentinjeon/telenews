'use client';

import { Search, Menu, Bell, UserCircle, LogIn } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Sheet, SheetContent, SheetTrigger } from '@/components/ui/sheet';
import { useState, useEffect } from 'react';
import { useArticleFilterStore } from '@/features/articles/stores/articleFilterStore';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { useDebounce } from '@/shared/hooks/useDebounce';
import { Sidebar } from './Sidebar';
import Link from 'next/link';

export const Header = () => {
  const [searchOpen, setSearchOpen] = useState(false);
  const [localKeyword, setLocalKeyword] = useState('');
  // SSR + 첫 hydration 까지는 false — auth 상태가 zustand persist (localStorage)
  // 라 SSR 과 client 첫 render 사이 트리가 어긋나는 걸 방지. useEffect 가
  // 돈 후에만 실제 auth 상태 반영하여 base-ui 자동 ID counter 가 흔들리지 않음.
  const [hydrated, setHydrated] = useState(false);
  const setKeyword = useArticleFilterStore((s) => s.setKeyword);
  const storeKeyword = useArticleFilterStore((s) => s.keyword);
  const debouncedKeyword = useDebounce(localKeyword, 400);
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const userId = useAuthStore((s) => s.userId);
  const showAuthed = hydrated && isAuthenticated && userId != null;

  useEffect(() => {
    setHydrated(true);
  }, []);

  // handoff §4.2 followup-header-search — React 19 SSR/Concurrent 안전:
  // 렌더 본문에서 setState 호출 금지, 부수효과는 useEffect 로 격리한다.
  useEffect(() => {
    if (debouncedKeyword !== storeKeyword) {
      setKeyword(debouncedKeyword);
    }
  }, [debouncedKeyword, storeKeyword, setKeyword]);

  return (
    <header className="sticky top-0 z-50 border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
      <div className="mx-auto flex h-14 max-w-7xl items-center gap-4 px-4 sm:px-6 lg:px-8">
        {/* 모바일 메뉴
            base-ui Sheet/Trigger 의 자동 ID 가 SSR/hydration 사이에 가끔 어긋나는
            (auth store · zustand 등 client-only 상태로 인한 tree 차이 효과) — 알려진 이슈.
            기능에는 영향 없음. suppressHydrationWarning 으로 노이즈 제거. */}
        <Sheet>
          <SheetTrigger
            suppressHydrationWarning
            className="md:hidden inline-flex items-center justify-center rounded-md p-2 text-muted-foreground hover:bg-accent hover:text-accent-foreground transition-colors"
          >
            <Menu className="h-5 w-5" />
            <span className="sr-only">메뉴</span>
          </SheetTrigger>
          <SheetContent side="left" className="w-64 p-0">
            <Sidebar />
          </SheetContent>
        </Sheet>

        {/* 로고 */}
        <Link href="/" className="flex items-center gap-2 font-bold text-lg">
          <span className="text-primary">📡</span>
          <span className="hidden sm:inline">TeleNews</span>
        </Link>

        {/* 검색바 */}
        <div className="flex flex-1 items-center justify-end gap-2">
          {searchOpen ? (
            <div className="relative w-full max-w-sm">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                placeholder="뉴스 검색..."
                className="pl-9"
                value={localKeyword}
                onChange={(e) => setLocalKeyword(e.target.value)}
                autoFocus
                onBlur={() => {
                  if (!localKeyword) setSearchOpen(false);
                }}
              />
            </div>
          ) : (
            <Button
              variant="ghost"
              size="icon"
              onClick={() => setSearchOpen(true)}
            >
              <Search className="h-5 w-5" />
              <span className="sr-only">검색</span>
            </Button>
          )}

          <Button variant="ghost" size="icon" className="relative">
            <Bell className="h-5 w-5" />
            {/* 알림 dot — brand canon v2 mobile-shared.MobileHeader 패턴 */}
            <span className="absolute right-2 top-2 h-1.5 w-1.5 rounded-full bg-orange-500" />
            <span className="sr-only">알림</span>
          </Button>

          {/*
           * 로그인/내 계정 진입은 모바일에서 BottomNav 의 "마이" 탭으로 승격됨
           * → 모바일에서는 헤더 우측을 검색·종 두 개로 정리.
           * 데스크톱(md+) 에서는 기존 패턴 유지.
           */}
          {showAuthed ? (
            <Link href="/me/watchlist" className="hidden md:inline-flex">
              <Button variant="ghost" size="icon" aria-label="내 계정">
                <UserCircle className="h-5 w-5" />
              </Button>
            </Link>
          ) : (
            <Link href="/login" className="hidden md:inline-flex">
              <Button variant="ghost" size="sm" aria-label="로그인">
                <LogIn className="mr-1 h-4 w-4" />
                <span className="hidden sm:inline">로그인</span>
              </Button>
            </Link>
          )}
        </div>
      </div>
    </header>
  );
};
