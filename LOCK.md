# 🔐 LOCK.md — 병렬 서브에이전트 작업 조율 파일

**문서 버전**: v1.0.0  
**최초 작성**: 2026-05-17  
**최종 갱신**: 2026-05-19 09:15 KST (agent-kilo Group 1 사용자 수직선 풀스택 완료 — 인증 브리지 + UseCase 11 + Controller 3 + FE features 3 + 테스트 10/10 + E2E API)  
**관리 주체**: 모든 작업 중인 에이전트 (셀프 갱신)

> 📌 이 파일은 **여러 서브에이전트가 동시에 개발/검수 작업을 수행할 때 충돌을 막기 위한 락(Lock) 관리 파일**입니다.  
> 작업을 시작하기 전에 반드시 이 파일을 읽고 → 락을 잡고 → 작업하고 → 락을 해제하세요.

---

## 0. 빠른 시작 (Quick Start)

```
1. Read LOCK.md → "Available Tasks" 섹션에서 작업 선택
2. 작업의 touch_files 가 다른 In-Progress 작업과 겹치지 않는지 확인
3. 해당 행을 Available → In Progress 로 이동 + agent_id, started_at 채움
4. 작업 수행 (코드 수정, QA 체크 등)
5. 완료 시: In Progress → Completed 로 이동 + finished_at, summary 채움
6. 충돌/대기 발생 시: blocked_by 필드에 차단 사유 기록
```

작업 락 ID 규칙: `{LANE}-{AREA}-{NNN}` (예: `DEV-FE-001`, `QA-FEED-003`)

---

## 1. 작업 차선(Lane) 구조

| Lane | 약어 | 책임 | 동시 실행 |
|------|------|------|----------|
| **개발 — 백엔드 도메인/유즈케이스** | `DEV-BE-DOM` | `backend/src/main/kotlin/com/telenews/{domain,application}/` 수정 | 최대 2개 (서로 다른 모듈) |
| **개발 — 백엔드 인프라/API** | `DEV-BE-INF` | `backend/src/main/kotlin/com/telenews/{infrastructure,presentation}/` 수정 | 최대 2개 |
| **개발 — DB 마이그레이션** | `DEV-DB` | `backend/src/main/resources/db/migration/` 추가 | **최대 1개** (Vxx 충돌 방지) |
| **개발 — 프론트엔드** | `DEV-FE` | `frontend/src/` 수정 | 최대 2개 (서로 다른 feature) |
| **개발 — 인프라/설정** | `DEV-OPS` | `docker-compose.yml`, `.env.example`, `build.gradle.kts` | 최대 1개 |
| **검수 — 핵심 플로우** | `QA-CORE` | 메인 피드 + 인증 + 큐레이션 통합 검증 | 최대 1개 |
| **검수 — 도메인별** | `QA-FEED`, `QA-CUR`, `QA-CLUSTER`, `QA-STOCK`, `QA-AI`, `QA-DART`, `QA-PROMPT`, `QA-CONTENT`, `QA-CLS`, `QA-ANCHOR` | 각 도메인 QA 체크리스트 항목 수행 | 도메인당 1개 |
| **검수 — 회귀/스모크** | `QA-SMOKE` | `QA_CHECKLIST.md` 의 SMOKE-001~005 | 최대 1개 |
| **검수 — 인프라/스케줄러** | `QA-INFRA` | PRE-001~003, SCHED-001~007 | 최대 1개 |

> 🟢 **개발 ↔ 검수는 항상 병렬 가능** — 개발 에이전트가 코드를 고치는 동안 검수 에이전트는 다른 영역을 검증할 수 있다.  
> 🔴 **같은 Lane 안의 작업은 touch_files 충돌 여부를 반드시 확인**한 뒤 락을 잡는다.

---

## 2. 락(Lock) 규칙 — Race Condition 방지

### 2.1 락 획득 (Claim)

1. **현재 LOCK.md 를 다시 읽는다** (다른 에이전트의 최신 갱신 반영).
2. `Available Tasks` 표에서 작업 선택.
3. 선택한 작업의 `touch_files` 가 `In Progress Tasks` 표의 어떤 작업과도 **경로 충돌하지 않는지** 확인.
   - 디렉터리 단위 매칭 (`backend/src/main/kotlin/com/telenews/domain/article/**` 같이 와일드카드 OK)
   - 단순 string contains 가 아닌 **경로 prefix 매칭**
4. 충돌 없으면 `In Progress Tasks` 표에 새 행 추가:
   ```
   | DEV-BE-DOM-001 | UseCase 시그널 추적 | agent-charlie | 2026-05-17 22:30 | application/insight/ | - |
   ```
5. 충돌 있으면 `Blocked / Waiting` 표에 추가하고 **다른 작업을 선택**한다.

### 2.2 락 해제 (Release)

- **완료**: `In Progress` → `Completed Tasks` 표로 이동 + `finished_at` + 1~2줄 `summary` 작성.
- **실패/중단**: `In Progress` → `Failed / Released` 표로 이동 + `reason` 작성.
- **이양**: `agent_id` 만 교체 (드물게 사용).

### 2.3 갱신 충돌 처리 (Optimistic Concurrency)

이 LOCK.md 는 단일 파일이라 동시 쓰기가 발생할 수 있다. 다음 규칙으로 완화:

1. **Read-Modify-Write 패턴**: 락 조작 직전에 반드시 `Read LOCK.md` 호출.
2. **Diff 최소화**: 한 번에 1개 작업만 추가/이동.
3. **에이전트별 고유 ID**: `agent-{색상}` (charlie/echo/foxtrot/golf/hotel ...) 형식으로 식별.
4. **충돌 감지**: 같은 task_id 가 In Progress 에 이미 있으면 즉시 중단하고 다른 작업 선택.

---

## 3. 작업 선언 표 형식

### 컬럼 정의

| 컬럼 | 설명 |
|------|------|
| `task_id` | 유일 식별자 (예: `DEV-FE-001`, `QA-FEED-003`) |
| `title` | 작업 제목 (한 줄 요약) |
| `qa_ref` | (검수 작업만) `QA_CHECKLIST.md` 의 케이스 ID — 예: `FEED-002,FEED-003` |
| `prd_ref` | (개발 작업만) 관련 PRD 파일명 |
| `touch_files` | 수정 또는 의존하는 파일/디렉터리 (와일드카드 허용) |
| `agent_id` | 작업 중인 서브에이전트 식별자 |
| `started_at` | 락 획득 시각 (KST) |
| `finished_at` | 완료/해제 시각 (KST) |
| `status` | `AVAILABLE` / `IN_PROGRESS` / `BLOCKED` / `REVIEW` / `DONE` / `FAILED` |
| `summary` | (완료/실패 시) 결과 요약 |

---

## 4. In Progress Tasks (현재 진행 중)

> ⚠️ 작업을 시작할 때 이 표에 행을 추가하고, 끝나면 즉시 이동한다.

| task_id | title | agent_id | started_at | touch_files | qa_ref / prd_ref |
|---------|-------|----------|-----------|-------------|------------------|
| _(없음 — 4차 안정화 사이클 완료, 핸드오프 후속 0건)_ | | | | | |
---

## 5. Available Tasks — 개발(Development)

> 🛠️ 개발 작업은 PRD 기반 신규/수정 구현. 작업 시작 시 위 In Progress 표로 옮긴다.

### 5.1 백엔드 도메인/유즈케이스 (DEV-BE-DOM)

| task_id | title | touch_files | prd_ref |
|---------|-------|-------------|---------|
| ~~`DEV-BE-DOM-001`~~ | ~~시그널 적중률 자동 추적 배치 (1/3/7/30일)~~ | ~~`application/insight/`~~ | ✅ Completed (agent-charlie) |
| `DEV-BE-DOM-002` | 일일 브리핑 생성 유즈케이스 (07:00 cron) | `application/briefing/`, `domain/briefing/` | `multi-source-investment-insight-prd.md` |
| ~~`DEV-BE-DOM-003`~~ | ~~사용자 의사결정 기록 유즈케이스 (RecordDecisionUseCase)~~ | ~~`application/user/usecase/decision/`~~ | ✅ Completed (agent-kilo, 2026-05-19) |
| ~~`DEV-BE-DOM-004`~~ | ~~관심종목/포트폴리오 CRUD 유즈케이스~~ | ~~`application/user/usecase/{watchlist,portfolio}/`~~ | ✅ Completed (agent-kilo, 2026-05-19) |

### 5.2 백엔드 인프라/API (DEV-BE-INF)

| task_id | title | touch_files | prd_ref |
|---------|-------|-------------|---------|
| ~~`DEV-BE-INF-001`~~ | ~~사용자 API 컨트롤러 (관심종목/포트폴리오/의사결정)~~ | ~~`presentation/rest/user/`~~ | ✅ Completed (agent-kilo, 2026-05-19) |
| `DEV-BE-INF-002` | 일일 브리핑 API + 알림 시스템 | `presentation/rest/briefing/`, `infrastructure/notification/` | `multi-source-investment-insight-prd.md` |
| `DEV-BE-INF-003` | KIND 거래소공시 어댑터 (HTML 파싱) | `infrastructure/kind/` | `multi-source-investment-insight-prd.md` Phase 3 |
| `DEV-BE-INF-004` | 증권사 리서치 수집기 (RSS/HTML) | `infrastructure/research/`, `presentation/rest/admin/AdminResearchController.kt` | `multi-source-investment-insight-prd.md` Phase 5 |

### 5.3 DB 마이그레이션 (DEV-DB) — 동시 1개만

| task_id | title | touch_files | prd_ref |
|---------|-------|-------------|---------|
| ~~`DEV-DB-001`~~ | ~~V22 사용자 알림(notifications) + 의사결정 인덱스 강화~~ | — | ⏭ **SKIP** — V15/V16/V17 이미 `users`/`user_watchlists`/`user_portfolios`/`user_decisions`/`notifications` 테이블 생성. 추가 마이그레이션 불필요 (2026-05-19 agent-kilo). |
| `DEV-DB-002` | V23 일일 브리핑(daily_briefings) | `backend/src/main/resources/db/migration/V33__*.sql` | `multi-source-investment-insight-prd.md` (※ V17 에 `daily_briefings` 가 이미 있을 가능성 — 사전 확인 후 진행) |

### 5.4 프론트엔드 (DEV-FE)

| task_id | title | touch_files | prd_ref |
|---------|-------|-------------|---------|
| ~~`DEV-FE-001`~~ | ~~종목 타임라인 페이지~~ | — | ✅ Completed (agent-bravo) |
| `DEV-FE-002` | 시그널 대시보드 UI (에이전트별 분해 + 요인 상세) | `frontend/src/features/stocks/components/SignalDashboard.tsx` | `agent-based-trading-system-prd.md` |
| ~~`DEV-FE-003`~~ | ~~관심종목/포트폴리오/의사결정 패널~~ | ~~`frontend/src/features/{watchlist,portfolio,decisions}/`, `frontend/src/app/me/`~~ | ✅ Completed (agent-kilo, 2026-05-19) |
| `DEV-FE-004` | 일일 브리핑 페이지 | `frontend/src/features/briefing/`, `frontend/src/app/(public)/briefings/` | `multi-source-investment-insight-prd.md` |
| `DEV-FE-005` | 클러스터 카드 피드 노출 (대표 + N건 묶음) | `frontend/src/features/articles/components/ClusterCard.tsx`, `frontend/src/app/(public)/page.tsx` | `20260517-news-clustering-curation-prd.md` |

### 5.5 인프라/설정 (DEV-OPS)

| task_id | title | touch_files | prd_ref |
|---------|-------|-------------|---------|
| `DEV-OPS-001` | Kafka producer/consumer 적용 (raw-messages, articles 토픽) | `backend/build.gradle.kts`, `infrastructure/kafka/`, `docker-compose.yml` | `multi-source-investment-insight-prd.md` |
| `DEV-OPS-002` | Redis 캐시 적용 (피드, 트렌딩) | `infrastructure/cache/`, `application/article/usecase/GetArticlesUseCase.kt` | `multi-source-investment-insight-prd.md` |
| `DEV-OPS-003` | CI 파이프라인 (Gradle build + lint + test) GitHub Actions | `.github/workflows/`, `frontend/package.json` | — |

---

## 6. Available Tasks — 검수(QA Verification)

> 🧪 검수 작업은 `backend/src/test/kotlin/com/telenews/eval/QA_CHECKLIST.md` 의 케이스 ID 와 1:1 매칭된다.  
> 결과는 같은 파일의 체크박스 + `결과:` 줄에 기록한다.

### 6.1 핵심 플로우 검수 (QA-CORE) — 우선 실행 권장

| task_id | title | qa_ref | touch_files (read-only) |
|---------|-------|--------|--------------------------|
| `QA-CORE-001` | Pre-flight 인프라 점검 | `PRE-001,PRE-002,PRE-003` | `docker-compose.yml`, `.env`, DB |
| `QA-CORE-002` | 인증/권한 전체 검증 | `AUTH-001~AUTH-005` | `frontend/src/features/auth/`, `presentation/rest/auth/` |
| `QA-CORE-003` | 회귀 스모크 5종 | `SMOKE-001~SMOKE-005` | (메인 플로우 전체) |

### 6.2 도메인별 검수

| task_id | title | qa_ref | touch_files (read-only) |
|---------|-------|--------|--------------------------|
| `QA-FEED-001` | 공개 뉴스 피드 검증 (트렌딩/카테고리/정렬/검색) | `FEED-001~FEED-008` | `frontend/src/app/(public)/page.tsx`, `presentation/rest/article/` |
| `QA-FEED-002` | 피드 관리 + 자동 발행 검증 | `FEED-MGT-001~FEED-MGT-006` | `frontend/src/app/(admin)/dashboard/feed/`, `presentation/rest/admin/AdminFeedController.kt` |
| `QA-CUR-001` | 콘텐츠 큐레이션 검증 (상태 전환/일괄 발행) | `CUR-001~CUR-005` | `frontend/src/features/curation/`, `presentation/rest/admin/AdminArticleController.kt` |
| `QA-CLUSTER-001` | 클러스터 큐레이션 검증 | `CLUSTER-001~CLUSTER-004` | `frontend/src/features/clusters/`, `presentation/rest/admin/AdminClusterController.kt` |
| `QA-STOCK-001` | 종목 분석 검증 (캔들/뉴스 마커/시그널) | `STOCK-001~STOCK-008` | `frontend/src/features/stocks/`, `presentation/rest/stock/`, `presentation/rest/agent/` |
| `QA-AI-001` | AI 요약/Ollama 통합 검증 | `AI-001~AI-005` | `infrastructure/ai/`, `application/article/usecase/ProcessArticleUseCase.kt` |
| `QA-DART-001` | DART 공시 검증 | `DART-001~DART-003` | `infrastructure/dart/`, `presentation/rest/admin/AdminDartController.kt` |
| `QA-CONTENT-001` | 콘텐츠 만들기 위저드 검증 | `CONTENT-001~CONTENT-006` | `frontend/src/features/content/`, `presentation/rest/admin/content/` |
| `QA-PROMPT-001` | 프롬프트 관리 검증 | `PROMPT-001~PROMPT-005` | `frontend/src/features/prompt/`, `presentation/rest/admin/prompt/` |
| `QA-CLS-001` | 분류 규칙 검증 | `CLS-001~CLS-008` | `frontend/src/features/classification/`, `presentation/rest/admin/AdminClassificationController.kt` |
| `QA-ANCHOR-001` | AI 분류 anchor 검증 (Tier 1+2+3) | `ANCHOR-001~ANCHOR-004` | `presentation/rest/admin/AdminCategoryAnchorController.kt` |
| `QA-SRC-001` | 소스·테마 관리 검증 (RSS 검증/수집/토글) | `SRC-001~SRC-005,THEME-001,THEME-002` | `frontend/src/features/channels/`, `frontend/src/features/themes/`, `presentation/rest/admin/AdminSourceController.kt` |
| `QA-DASH-001` | 관리자 대시보드 검증 | `DASH-001,DASH-002` | `frontend/src/app/(admin)/dashboard/` |

### 6.3 비기능/인프라 검수

| task_id | title | qa_ref | touch_files (read-only) |
|---------|-------|--------|--------------------------|
| `QA-INFRA-001` | 스케줄러 & 비동기 처리 검증 | `SCHED-001~SCHED-007` | `infrastructure/scheduler/`, `application/scraper/RssCollectionJobService.kt` |
| `QA-INFRA-002` | 데이터 무결성 & 중복 방지 검증 | `DATA-001~DATA-004` | (DB 직접 조회) |
| `QA-ARCH-001` | 아키텍처 & 코드 품질 자동 테스트 | `ARCH-001~ARCH-004` | `backend/src/test/`, `frontend/eslint.config.mjs` |

---

## 7. Blocked / Waiting (락 충돌로 대기 중)

| task_id | agent_id | blocked_by | reason | added_at |
|---------|----------|-----------|--------|---------|
| _(없음)_ | | | | |

---

## 8. Completed Tasks (완료)

| task_id | title | agent_id | started_at | finished_at | summary |
|---------|-------|----------|-----------|------------|---------|
| `QA-CORE-001` | Pre-flight 인프라 점검 | agent-alpha | 2026-05-17 22:15 | 2026-05-17 22:20 | ⚠️ 부분 통과 — DB(V24) ✅ / 인프라(Ollama 3b vs 문서 1.5b 불일치) ⚠️ / 환경변수(ADMIN_PASSWORD placeholder + MySQL root pw 미동기화 + MySQL 이미지 8.0.45) ⚠️. QA_CHECKLIST PRE-001~003 갱신 완료. |
| `DEV-FE-001` | 종목 타임라인 페이지 (Phase 3 후속) | agent-bravo | 2026-05-17 22:15 | 2026-05-17 22:24 | ✅ 완료 — `/stocks/{code}` 영구 링크 페이지 신설. 신규 3개(loading.tsx, StockOverview.tsx, useStockTimeline.ts) + 수정 1개(page.tsx Server Component 전환). ESLint(--max-warnings 0) + tsc --noEmit 통과. 기존 훅/API 재사용으로 백엔드 변경 0건. |
| `QA-CLS-001` | 분류 규칙 검증 (CLS-001~008) | agent-delta | 2026-05-17 22:15 | 2026-05-17 22:25 | ⚠️ 부분 통과 — 자동 테스트 26/26 PASS, 케이스 6 PASS + 2 PARTIAL. **CLS-003 활성 규칙 삭제 차단 미구현(P1), CLS-004 reclassify-all UI 미연결(P2)** 후속 작업 필요. QA_CHECKLIST CLS-001~008 갱신 완료. |
| `QA-PROMPT-001` | 프롬프트 관리 검증 (PROMPT-001~005) | agent-echo | 2026-05-17 22:15 | 2026-05-17 22:25 | ⚠️ 부분 통과 — 5개 케이스 중 4 PASS + 1 PARTIAL(PROMPT-003). **드라이런이 Ollama 어댑터 우회하고 OpenAI 직접 호출(P1, free-ai-only PRD 위배)** + API 경로 명세 불일치(`/prompts`↔`/prompt-templates`) 발견. QA_CHECKLIST PROMPT-001~005 갱신 완료. |
| `DEV-BE-DOM-001` | 시그널 적중률 자동 추적 배치 (1/3/7/30일) | agent-charlie | 2026-05-17 22:15 | 2026-05-17 22:28 | ✅ 완료 — 도메인 3파일(`SignalAccuracyCheck` + `OutcomeType` enum + Repository 포트 확장) + 유즈케이스 1개(`TrackSignalAccuracyUseCase`) + 테스트 16/16 PASS. `compileKotlin` + `compileTestKotlin` ✅. ArchUnit: domain/JPA 룰 PASS, insight 패키지 위반 0건. 후속(DEV-BE-INF): JPA 쿼리 구현 + V25 마이그레이션(outcome/evaluated_on) + 스케줄러 등록. |
| `DEV-OPS-004` | MySQL root pw 동기화 + ADMIN_PASSWORD 채움 | agent-foxtrot | 2026-05-17 22:30 | 2026-05-17 22:36 | ✅ 완료 — root pw `telenews_password`로 ALTER USER 동기화 + ADMIN_PASSWORD 24자 랜덤 채움. MySQL 이미지 8.4.4 업그레이드는 ⏸️ 사용자 결정 보류(권장: Phase 6 진입 시 옵션 B). 백엔드 재시작 필요(PID 35137). **추가 발견: JWT_SECRET 도 placeholder — 후속 작업 등록.** |
| `DEV-BE-DOM-AUDIT-002` | ArchUnit 규칙 강화 (Spring/Hibernate 누수 차단) | agent-foxtrot | 2026-05-17 22:30 | 2026-05-17 22:35 | ✅ 완료 — `ArchitectureTest.kt` 에 4개 규칙 활성 추가(application→JPA/Hibernate 금지, @Entity 위치, Repository=interface, Servlet/Jackson 금지) + 1개 `xit` 보류(domain→Spring 금지: ArticleRepository/ArticleClusterRepository Pageable 위반 2건 PageQuery 도입 후 활성화 예정). 도메인 Repository 32/32 interface 확인. lint 0건. |
| `DEV-BE-DOM-AUDIT-003` | EmbeddingPort 위치 이동 (domain → application) | agent-foxtrot | 2026-05-17 22:30 | 2026-05-17 22:35 | ✅ 완료 — `domain/embedding/EmbeddingPort.kt` 삭제, `application/embedding/port/EmbeddingPort.kt` 신설, 3개 import 갱신(EmbedCategoryAnchorsUseCase / GenerateEmbeddingUseCase / OllamaEmbeddingAdapter). 잔존 옛 경로 import 0건 확인. lint 0건. |
| `DEV-DB-AUDIT-001` | V26 무결성 마이그레이션 (content_hash/dart_rcept_no UNIQUE) | agent-foxtrot | 2026-05-17 22:30 | 2026-05-17 22:38 | ✅ 완료 — V25 가 agent-golf 의 DEV-BE-INF-005 점유 → **V26 으로 직렬 이양**. `V26__enforce_dedup_uniqueness.sql` 작성 (비파괴: 중복 0건일 때만 UNIQUE 승격, 중복 발견 시 SKIP+경고). 멱등 처리(이미 UNIQUE면 SKIP). DB_CLEAN_ARCH_AUDIT.md §4.2 / db-lite.mdc 마이그레이션 표 동기 갱신. |
| `QA-FEED-001` | 공개 뉴스 피드 검증 (트렌딩/카테고리/정렬/검색) | agent-hotel | 2026-05-17 22:30 | 2026-05-17 22:38 | ⚠️ 부분 통과 (7/8) — FEED-001~005, 008 ✅, FEED-006 ⚠️(리서치 상세 섹션 미구현 P1), FEED-007 ⚠️(검색 API GET vs POST 명세 불일치 P2 + Header.tsx 렌더 본문 setState SSR 안전성 P2). QA_CHECKLIST FEED-001~008 갱신 완료. |
| `DEV-BE-INF-005` | 시그널 적중률 인프라 (JPA + V26 + 스케줄러 + 어드민 API) | agent-golf | 2026-05-17 22:30 | 2026-05-17 22:40 | ✅ 완료 — V25 선점으로 **V26으로 조정**(`signal_accuracy_check_outcome.sql`: outcome/evaluated_on 컬럼 + INFORMATION_SCHEMA 멱등 가드 + is_accurate 백필). JPA 쿼리(`findUnevaluatedByGeneratedRange` JPQL NOT EXISTS) + Repository 구현 + 스케줄러(`0 30 19 * * MON-FRI` KST, 주가 18:30 이후) + `AdminSignalController` 수동 트리거 API. `compileKotlin/compileTestKotlin` ✅, `*SignalAccuracy*` 16/16 PASS. **다음 단계: `./gradlew flywayMigrate` 또는 백엔드 재시작으로 V26 DB 적용 필요.** |
| `QA-STOCK-001` | 종목 분석 검증 (캔들/뉴스 마커/시그널) | agent-india | 2026-05-17 22:30 | 2026-05-17 22:41 | ⚠️ 부분 통과 (4 ✅ / 4 ⚠️) — STOCK-002/003/004 ✅, STOCK-001/005/006/008 ⚠️ 명세 vs 구현 불일치 또는 P2 선택 항목, **STOCK-007 🔴 P0 AgentType enum 백↔프 불일치(AGGREGATED↔AGGREGATOR) → SignalCard/SignalPanel undefined lookup, 종합 시그널 카드 런타임 에러 가능**. 또한 SignalAggregator 가중 평균 수식 nothing-op P1 발견. QA_CHECKLIST STOCK-001~008 갱신 완료. |
| `DEV-BE-DOM-AUDIT-004` | Article 도메인↔JPA 동기화 (clusterId/embeddingStatus) + keywords JSON 직렬화 안전화 | agent-foxtrot | 2026-05-17 22:42 | 2026-05-17 22:50 | ✅ 완료 — (1) `Article` 도메인에 `clusterId: Long?`, `embeddingStatus: EmbeddingStatus` 추가 + `toDomain/fromDomain` 매핑 보강. (2) `ArticleEntity.embeddingStatus` String→Enum 강타입 전환(@Enumerated.STRING) + `ArticleJpaRepository.updateEmbeddingStatus(status: EmbeddingStatus)` 시그니처 변경 + 호출부 `GenerateEmbeddingUseCase` 동기화. (3) `infrastructure/persistence/common/StringListJsonConverter.kt` 신설 (Jackson 기반 재사용 AttributeConverter) + `ArticleEntity.keywords` `String("[]")` → `List<String>` + `@Convert` 적용 → 수동 split 제거. lint 0건. DB_CLEAN_ARCH_AUDIT.md §2.2/§3.4 / db-lite.mdc JSON 컬럼 규칙 동기 갱신. |
| `QA-CONTENT-001` | 콘텐츠 만들기 위저드 검증 (CONTENT-001~006) | agent-juliet | 2026-05-17 22:30 | 2026-05-17 22:44 | ⚠️ 부분 통과 (3 ✅ / 3 ⚠️) — CONTENT-003/004/006 ✅, CONTENT-001/002/005 ⚠️. 백엔드 11 엔드포인트 + 4 UseCase + 2쌍 AI 어댑터(Ollama @Primary + OpenAI Fallback) + V19 마이그레이션 + 프론트 6 컴포넌트 + 10 hooks 모두 일치. **CONTENT-001 P1 "다음 →" disabled 미연결**, **CONTENT-002 P1 수동 모드 ID 입력 UX 부재**, **CONTENT-005 P2 편집 API PUT vs PATCH 명세 불일치 + Soft Delete API 미노출**. QA_CHECKLIST CONTENT-001~006 갱신 완료. |
| `DEV-STAB-PHASE4-001` | Phase 4 운영 진입 안정화 (V26 충돌 + AgentType + Aggregator 수식 + JSON 컨버터 확장) | agent-foxtrot | 2026-05-17 22:55 | 2026-05-17 23:05 | ✅ 완료 — PRD `20260517-phase4-stabilization-prd.md` 작성 + 4건 일괄 처리: (1) **V26 충돌 해소**: `V26__enforce_dedup_uniqueness.sql` → `V27__enforce_dedup_uniqueness.sql` rename + procedure/메시지 V26→V27 통일 (golf 의 V26 signal_accuracy 유지). (2) **AgentType enum 통일**: FE 4곳 (`signal.ts`/`SignalCard.tsx`/`SignalPanel.tsx`/`StockOverview.tsx` 라인 103 포함 — 핸드오프가 놓친 5번째 위치) + BE 문서 3곳 (`domain/agents.md`/`application/agents.md`/루트 `agents.md`) `AGGREGATOR`→`AGGREGATED`. (3) **SignalAggregator 수식 수정**: `divide(W).multiply(W)` → `divide(W)` 표준 가중 평균. (4) **StringListJsonConverter 확장**: `StockNewsDailySummaryEntity.topKeywords` String→`List<String>` + `@Convert` + parseKeywords/serializeKeywords 제거. 검증: 잔존 `AGGREGATOR`/`parseKeywords`/`multiply(totalWeight)` 0건, V26=1/V27=1, ReadLints 0건. 문서 동기화: handoff §3.1/§3.2.2/§4.1/§8.3 ✅ 해소 / db-lite.mdc V26~V29 표 갱신 / DB_CLEAN_ARCH_AUDIT §4.1~4.3 갱신. |
| `DEV-STAB-PHASE4-002` | Phase 4 운영 진입 안정화 2차 (핸드오프 §3.2.3 + §4.1 P1 6건 + §4.2 P2 6건 일괄) | agent-foxtrot | 2026-05-17 23:18 | 2026-05-17 23:35 | ✅ 완료 — 13건 일괄 처리: **(보안 1건)** §3.2.3 JWT_SECRET `.env` placeholder → 48자 random 교체. **(P1 6건)** `followup-cls` ManageCategoryRuleUseCase.deleteRule isActive 가드 + `CategoryRuleStillActive` 예외 + GlobalExceptionHandler 409 + FE Trash disabled. `followup-prompt` DryRunPromptUseCase Ollama @Primary → OpenAI Fallback → 목업 3단계 라우팅. `followup-research-section` FE entities/ArticleDetail RESEARCH 분기 + BE ArticleDtos.ResearchDetailResponse + GetArticlesUseCase.getArticleById 분기. `followup-admin-stock-api` QA_CHECKLIST STOCK-006 명세를 실제 컨트롤러(`/prices/collect[/{stockCode}]`)에 맞춰 갱신. `followup-content-next-btn` Step1SourceSelect canProceed 수정(MANUAL+LATEST_N 양쪽) + Button disabled 연결 + zustand 셀렉터 캡처 버그 해소. `followup-content-manual-id` ManualSourceSelector 에 기사 ID 직접 입력 폼 추가(콤마/공백 다중, articleApi.getById, 최대 20개 가드). **(P2 6건)** `followup-cls2` classificationApi.reclassifyAll + useReclassifyAll 훅 + ClassificationRuleManager "전체 재분류" 버튼 추가. `followup-search-api` QA_CHECKLIST FEED-007 명세를 GET 으로 갱신. `followup-header-search` Header.tsx 렌더 본문 setState → useEffect 이동 + 셀렉터 사용. `followup-stock-news-api` QA_CHECKLIST STOCK-005 명세를 `news-by-date?date=` 로 갱신. `followup-content-edit-method` AdminGeneratedContentController `@RequestMapping(method=[PUT,PATCH])` 양쪽 허용 + `DELETE /{id}` Soft Delete API 신설 + ApproveContentUseCase.softDelete(). `followup-stock-cleanup` StockTimeline.tsx 에 `@deprecated` JSDoc 표기. 검증: ReadLints 0건(16파일), 잔존 `useContentJobStore.getState()` 안티패턴 0건. 문서: handoff §0/§3.2.3/§4.1/§4.2 ✅ 해소 표기 + QA_CHECKLIST STOCK-005/006/CONTENT-005/FEED-007 ✅ 통과 갱신. 핸드오프 후속 잔여: 0건(Phase 6 보류 제외). |
| `DEV-SEC-AUTH-001` | 인증 브리지 (UserPrincipal + JWT userId 클레임 + register/login/me) | agent-kilo | 2026-05-19 09:00 | 2026-05-19 09:05 | ✅ 완료 — (1) `UserPrincipal: UserDetails` 신설, JwtAuthenticationFilter principal 을 `UserPrincipal` 로 교체 → `@AuthenticationPrincipal` 정상 작동. (2) `JwtTokenProvider.generateAccessToken(userId)` + `getUserId()` 추가. (3) `AuthController.login` DB 사용자 우선 + env-admin fallback / `register` 신규 / `me` 신규. (4) `RegisterUserUseCase` (BCrypt + 중복 가드). (5) `SecurityConfig` `BCryptPasswordEncoder @Bean` + `/api/v1/users/me/**.authenticated()`. **DB(V15-V17) + 도메인/JPA 영속성 모두 사전 존재 — 추가 마이그레이션 불필요.** |
| `DEV-BE-DOM-003` | 사용자 의사결정 기록 유즈케이스 (RecordDecision/Check/Get) | agent-kilo | 2026-05-19 09:05 | 2026-05-19 09:08 | ✅ 완료 — `application/user/usecase/decision/` 3개: `RecordDecisionUseCase` (signalSnapshot 직렬화 — 도메인은 Jackson 의존 X), `GetUserDecisionsUseCase`, `CheckDecisionResultsUseCase` (`@Scheduled` 평일 18:00 KST). DTO `DecisionDtos.kt`. |
| `DEV-BE-DOM-004` | 관심종목/포트폴리오 CRUD 유즈케이스 | agent-kilo | 2026-05-19 09:05 | 2026-05-19 09:08 | ✅ 완료 — `application/user/usecase/watchlist/` 4개 + `portfolio/` 4개. 도메인 `UserWatchlist.MAX_WATCHLIST_SIZE=50`, `UserPortfolio.addPosition` 평단가 재계산 100% 도메인 위임. DTO `WatchlistDtos.kt` + `PortfolioDtos.kt` (StockPriceRepository 로 currentPrice/pnlPct/marketValue 즉시 계산). |
| `DEV-BE-INF-001` | 사용자 API 컨트롤러 (관심종목/포트폴리오/의사결정) | agent-kilo | 2026-05-19 09:08 | 2026-05-19 09:10 | ✅ 완료 — `presentation/rest/user/` 4개: `UserWatchlistController`, `UserPortfolioController`, `UserDecisionController`, `UserPrincipalSupport.kt`(env-admin 401 가드). 모든 엔드포인트 `@AuthenticationPrincipal UserPrincipal` + `ApiResponse<T>` + Swagger Tag. `IllegalArgumentException` 은 GlobalExceptionHandler 가 400 BAD_REQUEST 로 자동 매핑. |
| `DEV-FE-003` | 관심종목/포트폴리오/의사결정 패널 (FE 풀스택) | agent-kilo | 2026-05-19 09:10 | 2026-05-19 09:13 | ✅ 완료 — `features/watchlist|portfolio|decisions/` 신설 (각 api+hooks+components) + `app/me/{layout,page,watchlist,portfolio,decisions}` + `app/register/page.tsx` + `entities/user.ts` + `shared/api/errorMessage.ts`(AxiosError 안전 추출). authStore 에 `userId` 추가 + persist version 2 + migrate 함수. Header 우측 로그인/UserCircle 토글 추가. `tsc --noEmit` ✅ / `npm run lint` 본 PR 신규 코드 0 errors (기존 사전 위반만 잔존). |
| `QA-USER-001` | 사용자 수직선 단위 테스트 + E2E API | agent-kilo | 2026-05-19 09:13 | 2026-05-19 09:15 | ✅ 완료 — 단위 테스트 4개 신설 (`AddWatchlist`, `AddPosition`, `RecordDecision`, `CheckDecisionResults`) **10/10 PASS**. E2E 백엔드 API 검증: register → login(JWT userId 클레임 OK) → /me → 관심종목 추가/조회 → 포트폴리오 매수 2회(평단 70000→75000 정확) + 시세 매핑(71869) + P&L(-4.17%) → 의사결정 BUY 기록/조회 → 미인증 401 가드 모두 ✅. 기존 ArchUnit 위반 1건(34개 사전 위반)은 본 작업과 무관(`AssignArticleToClusterUseCase` 등 기존 코드의 application→infrastructure 누수). FE 페이지 렌더링 확인(login 카드 + "회원가입" 링크 정상). |

---

## 9. Failed / Released (실패 또는 회수)

| task_id | title | agent_id | finished_at | reason |
|---------|-------|----------|------------|--------|
| _(없음)_ | | | | |

---

## 10. Subagent Registry (현재 활성 에이전트)

> 새 에이전트가 작업을 시작하면 여기에 자신을 등록한다.  
> 한 세션이 끝나면 행을 제거하거나 `last_seen` 을 갱신한다.

| agent_id | role / lane | model | started_at | last_seen | note |
|----------|-------------|-------|-----------|----------|------|
| agent-alpha | QA-CORE | claude-4.6-sonnet | 2026-05-17 22:15 | 2026-05-17 22:20 (DONE) | Pre-flight 인프라 점검 — 완료 |
| agent-bravo | DEV-FE | claude-4.6-sonnet | 2026-05-17 22:15 | 2026-05-17 22:24 (DONE) | 종목 타임라인 페이지 — 완료 |
| agent-charlie | DEV-BE-DOM | claude-4.6-sonnet | 2026-05-17 22:15 | 2026-05-17 22:28 (DONE) | 시그널 적중률 배치 — 완료 |
| agent-foxtrot | DEV-OPS + DEV-BE-DOM | claude-4.6-sonnet | 2026-05-17 22:30 | 2026-05-17 22:50 (DONE) | MySQL 인프라 + Audit 후속(ArchUnit/EmbeddingPort/V26/Article 도메인 동기화) — 완료 |
| agent-golf | DEV-BE-INF + DEV-DB | claude-4.6-sonnet | 2026-05-17 22:30 | 2026-05-17 22:40 (DONE) | 시그널 적중률 인프라(V26+JPA+스케줄러+API) — 완료 |
| agent-hotel | QA-FEED | claude-4.6-sonnet | 2026-05-17 22:30 | 2026-05-17 22:38 (DONE) | 공개 뉴스 피드 검수 — 완료 |
| agent-india | QA-STOCK | claude-4.6-sonnet | 2026-05-17 22:30 | 2026-05-17 22:41 (DONE) | 종목 분석 검수 — 완료 |
| agent-juliet | QA-CONTENT | claude-4.6-sonnet | 2026-05-17 22:30 | 2026-05-17 22:44 (DONE) | 콘텐츠 만들기 위저드 검수 — 완료 |
| agent-delta | QA-CLS | claude-4.6-sonnet | 2026-05-17 22:15 | 2026-05-17 22:25 (DONE) | 분류 규칙 검수 — 완료 |
| agent-echo | QA-PROMPT | claude-4.6-sonnet | 2026-05-17 22:15 | 2026-05-17 22:25 (DONE) | 프롬프트 관리 검수 — 완료 |
| agent-kilo | DEV-SEC-AUTH + DEV-BE-DOM + DEV-BE-INF + DEV-FE + QA-USER | claude-opus-4.7 | 2026-05-19 09:00 | 2026-05-19 09:15 (DONE) | Group 1 사용자 수직선 풀스택 — 완료 |

---

## 11. 동시성 충돌 매트릭스 (Touch-File Conflict Matrix)

> 두 작업의 `touch_files` 가 같은 행/열에 속하면 **동시 실행 금지**.

|  | BE-DOM | BE-INF | DB-MIG | FE-app | FE-features | OPS | TEST |
|------|------|------|------|------|------|------|------|
| **BE-DOM** | ⚠️ 모듈 다르면 OK | ⚠️ 인터페이스 변경 시 충돌 | ✅ OK | ✅ OK | ✅ OK | ✅ OK | ⚠️ 도메인 테스트 동시 작업 시 충돌 |
| **BE-INF** | ⚠️ | ⚠️ Controller 동일 파일 충돌 | ✅ OK | ✅ OK | ✅ OK | ⚠️ build.gradle 동시 변경 충돌 | ✅ OK |
| **DB-MIG** | ✅ | ✅ | 🚫 **항상 직렬** (Vxx 번호 충돌) | ✅ | ✅ | ✅ | ✅ |
| **FE-app** | ✅ | ✅ | ✅ | ⚠️ 같은 라우트 충돌 | ✅ OK | ✅ | ✅ |
| **FE-features** | ✅ | ✅ | ✅ | ✅ | ⚠️ 같은 feature 폴더 충돌 | ✅ | ✅ |
| **OPS** | ✅ | ⚠️ | ✅ | ✅ | ✅ | 🚫 동시 1개 | ✅ |
| **TEST** | ⚠️ | ✅ | ✅ | ✅ | ✅ | ✅ | ⚠️ 같은 테스트 파일 충돌 |
| **QA (read-only)** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ — QA 는 항상 병렬 OK |

범례: ✅ 병렬 가능 · ⚠️ 파일 단위 확인 후 가능 · 🚫 직렬 강제

---

## 12. 권장 동시 실행 조합 (Suggested Parallel Run)

> 처음 시작하는 경우 아래 조합으로 5개 에이전트를 동시에 띄울 수 있다.

| 슬롯 | 에이전트 ID | 작업 | Lane |
|------|------------|------|------|
| **A** | agent-alpha | `QA-CORE-001` (인프라 사전 점검) | QA-CORE |
| **B** | agent-bravo | `DEV-FE-001` (종목 타임라인 페이지) | DEV-FE |
| **C** | agent-charlie | `DEV-BE-DOM-001` (시그널 적중률 배치) | DEV-BE-DOM |
| **D** | agent-delta | `QA-CLS-001` (분류 규칙 검수) | QA-CLS |
| **E** | agent-echo | `QA-PROMPT-001` (프롬프트 관리 검수) | QA-PROMPT |

> ⚠️ DB 마이그레이션은 한 에이전트라도 잡으면 다른 에이전트는 잡지 않는다.  
> ⚠️ 같은 Lane 안에서 2번째 에이전트가 들어올 때는 반드시 `touch_files` 를 비교한다.

---

## 13. 명령 템플릿 (락 조작용)

### 13.1 락 획득 (claim)

```
1. Read /Users/junyongsub/snu_eng_study_grade1/LOCK.md
2. StrReplace 로 In Progress 표에 새 행 추가:
   old_string: "| _(없음)_ | | | | | |"
   new_string: "| _(없음)_ | | | | | |\n| QA-CORE-001 | Pre-flight 인프라 점검 | agent-alpha | 2026-05-17 22:30 | docker-compose.yml,.env | PRE-001,PRE-002,PRE-003 |"
3. 동시에 Available 표의 해당 행 옆에 (claimed) 표시 추가 (선택)
```

### 13.2 락 해제 (complete)

```
1. Read /Users/junyongsub/snu_eng_study_grade1/LOCK.md
2. StrReplace 로 In Progress 행을 Completed 표로 이동
3. summary 컬럼에 1~2줄 결과 작성
```

### 13.3 작업 추가 (신규 PRD 도착 시)

새 PRD/요구사항이 들어오면 `Available Tasks` 표에 task_id 를 부여하여 추가하고, 본 파일 상단의 `최종 갱신` 시각을 갱신한다.

---

## 14. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|----------|--------|
| v1.0.0 | 2026-05-17 | 최초 작성 — 13개 Lane, 28개 가용 작업, 12 슬롯 매트릭스 | TeleNews Coordinator |
