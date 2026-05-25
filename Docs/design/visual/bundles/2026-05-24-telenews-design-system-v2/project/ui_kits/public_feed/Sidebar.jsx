/* eslint-disable */
// Sidebar — 240px left rail with 13 categories + admin links.
// Source: frontend/src/shared/components/layout/Sidebar.tsx

function Sidebar({ currentCategory, onCategorySelect, currentRoute, onRouteChange }) {
  const allCategories = [
    "ECONOMY","STOCK","CRYPTO","FOREX","REAL_ESTATE",
    "TECH","STARTUP","POLITICS","GLOBAL",
    "SPORTS","ENTERTAINMENT","SOCIETY","OTHERS",
  ];

  return (
    <aside className="flex h-full flex-col gap-2 bg-background p-4">
      <nav className="flex flex-col gap-1">
        <SidebarItem
          active={currentRoute === "feed" && !currentCategory}
          onClick={() => { onCategorySelect(null); onRouteChange("feed"); }}
        >
          <LucideIcon name="LayoutDashboard" size={16} />
          전체 뉴스
        </SidebarItem>

        <div className="my-2 px-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          카테고리
        </div>

        {allCategories.map((cat) => {
          const info = CATEGORY_MAP[cat];
          const active = currentCategory === cat && currentRoute === "feed";
          return (
            <SidebarItem
              key={cat}
              active={active}
              onClick={() => { onCategorySelect(cat); onRouteChange("feed"); }}
            >
              <span className="text-base leading-none">{info.emoji}</span>
              {info.label}
            </SidebarItem>
          );
        })}
      </nav>

      <div className="mt-auto flex flex-col gap-1 border-t pt-4">
        <SidebarItem
          active={currentRoute === "analysis"}
          onClick={() => onRouteChange("analysis")}
        >
          <LucideIcon name="BarChart3" size={16} />
          종목 분석
        </SidebarItem>
        <SidebarItem
          active={currentRoute === "stocks"}
          onClick={() => onRouteChange("stocks")}
        >
          <LucideIcon name="TrendingUp" size={16} />
          종목 탐색
        </SidebarItem>
        <SidebarItem
          active={currentRoute === "admin"}
          onClick={() => onRouteChange("admin")}
        >
          <LucideIcon name="LayoutDashboard" size={16} />
          관리자 대시보드
        </SidebarItem>
        <SidebarItem onClick={() => onRouteChange("feed")}>
          <LucideIcon name="Rss" size={16} />
          소스 · 테마 관리
        </SidebarItem>
        <SidebarItem onClick={() => onRouteChange("feed")}>
          <LucideIcon name="FileSearch" size={16} />
          콘텐츠 큐레이션
        </SidebarItem>
        <SidebarItem onClick={() => onRouteChange("feed")}>
          <LucideIcon name="Sparkles" size={16} />
          콘텐츠 만들기
        </SidebarItem>
        <SidebarItem onClick={() => onRouteChange("feed")}>
          <LucideIcon name="Bot" size={16} />
          프롬프트 관리
        </SidebarItem>
      </div>
    </aside>
  );
}

function SidebarItem({ active, onClick, children }) {
  return (
    <button
      onClick={onClick}
      className={`flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors text-left ${
        active
          ? "bg-primary text-primary-foreground"
          : "text-muted-foreground hover:bg-accent hover:text-accent-foreground"
      }`}
    >
      {children}
    </button>
  );
}

window.Sidebar = Sidebar;
window.SidebarItem = SidebarItem;
