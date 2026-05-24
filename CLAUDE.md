# CLAUDE.md

이 프로젝트(openclaw-news / TeleNews)에서 작업하는 Claude를 위한 운영 규칙.

## 비공개 배포 정책 (Private Demo Only)

이 서비스는 **현재 비공개 데모 단계**다. 외부 공개·검색 노출·소셜 미리보기를 모두 차단해야 한다.

### Vercel 배포

- **호스팅**: Vercel 프로젝트 `frontend` (orgId `team_2VqZsbeR85vs4cvTVKW8n9WA`, projectId `prj_HgEzepabTktbtq9tUB2KYCAlhl5h`)
- **Git 자동 배포**: **해제됨**. main 푸시해도 자동 배포 안 됨. 다시 켜려면 `vercel git connect`.
- **Production 배포 금지**: `vercel --prod` 절대 실행하지 말 것. Production은 공개 URL이라 보호 안 됨.
- **Preview 배포만 사용**: `cd frontend && vercel` (플래그 없이). Preview URL은 Vercel Authentication으로 자동 보호 (HTTP 401).
- **팀원 공유**: Vercel 팀 `zerotoanother-gmailcoms-projects`에 멤버로 초대된 사람만 로그인 후 접근 가능.

### 봇·SEO 차단 (앱 레벨, defense in depth)

Vercel의 인증 보호가 1차 방어선이지만 앱 레벨에서도 막아둔다. **이 설정을 임의로 되돌리지 말 것**:

- `frontend/src/app/robots.ts` — `User-Agent: * / Disallow: /`
- `frontend/src/app/sitemap.ts` — 빈 배열 반환
- `frontend/src/app/layout.tsx` — `metadata.robots`에 noindex/nofollow/noarchive/nosnippet/noimageindex
- `frontend/next.config.ts` — 전 경로에 `X-Robots-Tag: noindex, nofollow, noarchive, nosnippet, noimageindex` 헤더
- `frontend/public/ads.txt` — 삭제됨 (광고 네트워크 시그널 제거)
- 페이지별 `openGraph`/`twitter`/`alternates.canonical`/JSON-LD — 모두 제거됨

**서비스를 공개로 전환할 때**까지 위 항목은 그대로 유지. 공개 전환 시 한 번에 되돌리는 작업이 필요하므로, 별도 PR로 묶어서 처리할 것.

### 새 페이지·기능 추가 시

- 새 페이지에 `openGraph`, `twitter`, `alternates.canonical`, JSON-LD 등 **SEO 메타데이터 추가 금지**.
- 새 페이지 metadata는 `title` 정도만 설정. `robots`는 루트 layout에서 상속되므로 따로 안 써도 됨.
- `public/`에 `ads.txt`, `robots.txt`, `sitemap.xml` 등 SEO 관련 정적 파일 만들지 말 것.
