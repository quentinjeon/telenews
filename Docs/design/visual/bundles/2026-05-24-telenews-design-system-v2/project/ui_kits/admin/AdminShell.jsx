/* eslint-disable */
// AdminShell — public Header + admin sidebar + main scroll area
// Source: frontend/src/app/(admin)/layout.tsx

function AdminShell({ active, onNavigate, children }) {
  const items = [
    { id: "dashboard",     label: "대시보드",           icon: "LayoutDashboard" },
    { id: "channels",      label: "소스 · 테마 관리",   icon: "Radio" },
    { id: "clusters",      label: "클러스터 큐레이션",  icon: "Network" },
    { id: "curation",      label: "콘텐츠 큐레이션",    icon: "FileSearch" },
    { id: "feed",          label: "피드 관리",          icon: "Rss" },
    { id: "classification",label: "분류 규칙",          icon: "Tags" },
    { id: "anchors",       label: "AI 분류 anchor",     icon: "Target" },
    { id: "dart",          label: "DART 공시",          icon: "FileText" },
    { id: "contents",      label: "콘텐츠 만들기",      icon: "Sparkles" },
    { id: "prompts",       label: "프롬프트 관리",      icon: "Bot" },
  ];

  return (
    <div className="flex min-h-screen flex-col" data-screen-label={`Admin · ${active}`}>
      {/* Header — same as public */}
      <header className="sticky top-0 z-50 border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
        <div className="mx-auto flex h-14 max-w-7xl items-center gap-4 px-4 sm:px-6 lg:px-8">
          <a href="../public_feed/index.html" className="flex items-center gap-2 font-bold text-lg">
            <span className="text-primary">📡</span>
            <span className="hidden sm:inline">TeleNews</span>
          </a>
          <div className="flex flex-1 items-center justify-end gap-2">
            <button className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-muted-foreground hover:bg-muted hover:text-foreground transition-colors">
              <LucideIcon name="Search" size={20} />
            </button>
            <button className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-muted-foreground hover:bg-muted hover:text-foreground transition-colors">
              <LucideIcon name="Bell" size={20} />
            </button>
            <div className="ml-2 flex items-center gap-2 rounded-md border bg-card px-2 py-1 text-xs">
              <span>👤</span><span className="font-medium">admin</span>
            </div>
          </div>
        </div>
      </header>

      <div className="flex min-h-[calc(100vh-3.5rem)]">
        {/* Admin sidebar */}
        <aside className="hidden w-56 shrink-0 border-r bg-muted/30 md:block">
          <div className="sticky top-14 flex h-[calc(100vh-3.5rem)] flex-col p-4">
            <div className="mb-6 flex items-center gap-2 px-2">
              <span className="text-primary"><LucideIcon name="Settings" size={20} /></span>
              <span className="font-bold text-sm">관리자 패널</span>
            </div>
            <nav className="flex flex-col gap-1">
              {items.map((it) => (
                <button
                  key={it.id}
                  onClick={() => onNavigate(it.id)}
                  className={`flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors text-left ${
                    active === it.id
                      ? "bg-primary text-primary-foreground"
                      : "text-muted-foreground hover:bg-accent hover:text-accent-foreground"
                  }`}
                >
                  <LucideIcon name={it.icon} size={16} />
                  {it.label}
                </button>
              ))}
            </nav>
            <div className="mt-auto space-y-2 border-t pt-4">
              <p className="px-3 text-xs text-muted-foreground">👤 admin</p>
              <a href="../public_feed/index.html"
                 className="flex w-full items-center justify-start gap-2 h-8 rounded-lg px-2.5 text-sm font-medium text-muted-foreground hover:bg-muted hover:text-foreground transition-colors">
                <LucideIcon name="ArrowLeft" size={14} />뉴스 피드로 돌아가기
              </a>
              <button className="flex w-full items-center justify-start gap-2 h-8 rounded-lg px-2.5 text-sm font-medium text-destructive hover:bg-destructive/10 transition-colors">
                <LucideIcon name="LogOut" size={14} />로그아웃
              </button>
            </div>
          </div>
        </aside>

        <div className="flex-1 overflow-y-auto">
          <div className="mx-auto max-w-5xl p-6">{children}</div>
        </div>
      </div>
    </div>
  );
}

window.AdminShell = AdminShell;
