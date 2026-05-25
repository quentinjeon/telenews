/* eslint-disable */
// LoginPage — centered card with username/password, lucide icons, brand label.
// Source: frontend/src/app/login/page.tsx

function LoginPage({ onBack }) {
  const [u, setU] = React.useState("admin");
  const [p, setP] = React.useState("");
  const [submitting, setSubmitting] = React.useState(false);

  const submit = (e) => {
    e.preventDefault();
    setSubmitting(true);
    setTimeout(() => { setSubmitting(false); onBack?.(); }, 800);
  };

  return (
    <div className="flex min-h-[calc(100vh-3.5rem)] items-center justify-center px-4">
      <div className="w-full max-w-md flex flex-col gap-4 rounded-xl bg-card py-6 text-sm text-card-foreground ring-1 ring-foreground/10 shadow-sm">
        <div className="px-6 text-center">
          <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-full bg-primary/10">
            <span className="text-primary"><LucideIcon name="Lock" size={28} /></span>
          </div>
          <h2 className="text-2xl font-bold leading-snug">관리자 로그인</h2>
          <p className="mt-1 text-sm text-muted-foreground">
            TeleNews 관리 패널에 접근하려면 로그인이 필요합니다.
          </p>
        </div>

        <form className="px-6 space-y-4" onSubmit={submit}>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="lu">아이디</label>
            <div className="relative">
              <span className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground">
                <LucideIcon name="User" size={16} />
              </span>
              <input
                id="lu"
                value={u}
                onChange={(e) => setU(e.target.value)}
                placeholder="admin"
                className="h-9 w-full rounded-md border bg-background pl-9 pr-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="lp">비밀번호</label>
            <div className="relative">
              <span className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground">
                <LucideIcon name="Lock" size={16} />
              </span>
              <input
                id="lp"
                type="password"
                value={p}
                onChange={(e) => setP(e.target.value)}
                placeholder="••••••••"
                className="h-9 w-full rounded-md border bg-background pl-9 pr-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full inline-flex items-center justify-center h-9 rounded-lg bg-primary px-3 text-sm font-medium text-primary-foreground transition-all active:translate-y-px disabled:opacity-50"
          >
            {submitting ? "로그인 중..." : "로그인"}
          </button>

          <p className="text-center text-sm text-muted-foreground">
            계정이 없으신가요?{" "}
            <a href="#" className="text-primary hover:underline" onClick={(e) => e.preventDefault()}>회원가입</a>
          </p>
        </form>
      </div>
    </div>
  );
}

window.LoginPage = LoginPage;
