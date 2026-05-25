/* eslint-disable */
// AdminDashboard — stat cards, recent channels, system status
// Source: frontend/src/app/(admin)/dashboard/page.tsx

function StatCard({ title, value, iconName, iconColor, description }) {
  return (
    <div className="flex flex-col gap-4 overflow-hidden rounded-xl bg-card py-4 text-sm text-card-foreground ring-1 ring-foreground/10">
      <div className="px-4 pt-2 flex items-center justify-between">
        <div>
          <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">{title}</p>
          <p className="mt-1 text-3xl font-bold tabular-nums">{value}</p>
          <p className="mt-1 text-xs text-muted-foreground">{description}</p>
        </div>
        <div className="rounded-lg bg-muted p-2.5">
          <span className={iconColor}><LucideIcon name={iconName} size={20} /></span>
        </div>
      </div>
    </div>
  );
}

function SystemStatusRow({ label, status, description }) {
  const cfg = {
    online:  { color: "bg-green-500",  text: "온라인" },
    offline: { color: "bg-red-500",    text: "오프라인" },
    unknown: { color: "bg-yellow-500", text: "미확인" },
    planned: { color: "bg-gray-400",   text: "예정" },
  }[status];
  return (
    <div className="flex items-center justify-between rounded-md border px-3 py-2.5">
      <div className="flex items-center gap-3">
        <span className={`h-2.5 w-2.5 rounded-full ${cfg.color}`} />
        <div>
          <p className="text-sm font-medium">{label}</p>
          <p className="text-xs text-muted-foreground">{description}</p>
        </div>
      </div>
      <span className="text-xs text-muted-foreground">{cfg.text}</span>
    </div>
  );
}

function ChannelRow({ name, handle, status }) {
  return (
    <div className="flex items-center justify-between rounded-md border px-3 py-2">
      <div className="flex items-center gap-3">
        <div className="flex h-8 w-8 items-center justify-center rounded-full bg-primary/10">
          <span className="text-primary"><LucideIcon name="Radio" size={14} /></span>
        </div>
        <div>
          <p className="text-sm font-medium">{name}</p>
          <p className="text-xs text-muted-foreground">@{handle}</p>
        </div>
      </div>
      <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${
        status === "ACTIVE"
          ? "bg-green-100 text-green-700"
          : "bg-gray-100 text-gray-600"
      }`}>
        {status === "ACTIVE" ? "활성" : "비활성"}
      </span>
    </div>
  );
}

function AdminDashboard() {
  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">관리자 대시보드</h1>
        <p className="mt-1 text-muted-foreground">TeleNews 시스템의 전체 현황을 확인하고 관리합니다.</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard title="전체 채널"   value="38" iconName="Radio"      iconColor="text-blue-500"   description="등록된 텔레그램 채널" />
        <StatCard title="활성 채널"   value="29" iconName="Activity"   iconColor="text-green-500"  description="현재 스크래핑 중" />
        <StatCard title="비활성 채널" value="9"  iconName="TrendingUp" iconColor="text-yellow-500" description="스크래핑 중지됨" />
        <StatCard title="수집된 뉴스" value="12,840" iconName="Newspaper" iconColor="text-purple-500" description="총 아티클 수" />
      </div>

      <div className="grid gap-6 md:grid-cols-2">
        <div className="flex flex-col gap-4 overflow-hidden rounded-xl bg-card py-4 text-sm text-card-foreground ring-1 ring-foreground/10">
          <div className="px-4 flex items-center justify-between">
            <div className="text-base font-medium">등록된 채널</div>
            <button className="inline-flex items-center justify-center h-7 rounded-md border bg-background px-2.5 text-[0.8rem] font-medium text-foreground hover:bg-muted active:translate-y-px">
              전체 보기
            </button>
          </div>
          <div className="px-4 space-y-2">
            <ChannelRow name="한국경제 속보"   handle="hankyung_breaking" status="ACTIVE" />
            <ChannelRow name="매일경제 실시간" handle="mk_realtime"       status="ACTIVE" />
            <ChannelRow name="블룸버그 KR"     handle="bbg_kr"            status="ACTIVE" />
            <ChannelRow name="암호화폐 뉴스봇" handle="crypto_news_bot"   status="INACTIVE" />
            <ChannelRow name="DART 공시 봇"    handle="dart_official"     status="ACTIVE" />
            <p className="text-center text-xs text-muted-foreground">+33개 더 있습니다</p>
          </div>
        </div>

        <div className="flex flex-col gap-4 overflow-hidden rounded-xl bg-card py-4 text-sm text-card-foreground ring-1 ring-foreground/10">
          <div className="px-4 text-base font-medium">시스템 상태</div>
          <div className="px-4 space-y-3">
            <SystemStatusRow label="백엔드 API"     status="online"  description="Spring Boot 3.4.3" />
            <SystemStatusRow label="데이터베이스"   status="online"  description="MySQL 8.4.4" />
            <SystemStatusRow label="Ollama"        status="online"  description="qwen2.5:3b · bge-m3" />
            <SystemStatusRow label="메시지 큐"     status="planned" description="Kafka 3.9.0 (예정)" />
            <SystemStatusRow label="캐시"          status="planned" description="Redis 7.4 (예정)" />
          </div>
          <p className="px-4 text-xs text-muted-foreground">* 실시간 헬스체크는 Actuator 연동 후 활성화됩니다.</p>
        </div>
      </div>
    </div>
  );
}

window.AdminDashboard = AdminDashboard;
window.StatCard = StatCard;
window.SystemStatusRow = SystemStatusRow;
window.ChannelRow = ChannelRow;
