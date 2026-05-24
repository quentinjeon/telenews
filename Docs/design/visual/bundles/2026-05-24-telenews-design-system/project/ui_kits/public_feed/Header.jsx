/* eslint-disable */
// Header — sticky top bar with brand mark, search, bell, auth.
// Source: frontend/src/shared/components/layout/Header.tsx

function Header({ onLogoClick, onLoginClick }) {
  const [searchOpen, setSearchOpen] = React.useState(false);
  const [query, setQuery] = React.useState("");

  return (
    <header className="sticky top-0 z-50 border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
      <div className="mx-auto flex h-14 max-w-7xl items-center gap-4 px-4 sm:px-6 lg:px-8">
        {/* Mobile menu — placeholder, hidden on md+ */}
        <button className="md:hidden inline-flex items-center justify-center rounded-md p-2 text-muted-foreground hover:bg-accent hover:text-accent-foreground transition-colors">
          <LucideIcon name="Menu" size={20} />
          <span className="sr-only">메뉴</span>
        </button>

        {/* Logo */}
        <button
          type="button"
          onClick={onLogoClick}
          className="flex items-center gap-2 font-bold text-lg"
        >
          <span className="text-primary">📡</span>
          <span className="hidden sm:inline">TeleNews</span>
        </button>

        <div className="flex flex-1 items-center justify-end gap-2">
          {searchOpen ? (
            <div className="relative w-full max-w-sm">
              <span className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground">
                <LucideIcon name="Search" size={16} />
              </span>
              <input
                autoFocus
                placeholder="뉴스 검색..."
                className="h-9 w-full rounded-md border bg-background pl-9 pr-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                onBlur={() => { if (!query) setSearchOpen(false); }}
              />
            </div>
          ) : (
            <IconButton onClick={() => setSearchOpen(true)} ariaLabel="검색">
              <LucideIcon name="Search" size={20} />
            </IconButton>
          )}

          <IconButton ariaLabel="알림">
            <LucideIcon name="Bell" size={20} />
          </IconButton>

          <button
            onClick={onLoginClick}
            className="inline-flex items-center gap-1 h-8 rounded-lg px-2.5 text-sm font-medium text-muted-foreground hover:bg-muted hover:text-foreground transition-colors active:translate-y-px"
          >
            <LucideIcon name="LogIn" size={16} className="mr-1" />
            <span className="hidden sm:inline">로그인</span>
          </button>
        </div>
      </div>
    </header>
  );
}

function IconButton({ children, onClick, ariaLabel }) {
  return (
    <button
      onClick={onClick}
      aria-label={ariaLabel}
      className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-muted-foreground hover:bg-muted hover:text-foreground transition-colors active:translate-y-px"
    >
      {children}
    </button>
  );
}

window.Header = Header;
window.IconButton = IconButton;
