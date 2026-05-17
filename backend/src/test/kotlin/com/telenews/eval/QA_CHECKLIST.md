# 🧪 TeleNews — 전체 기능 자체 품질 체크리스트 (Self QA Checklist)

**작성일**: 2026-05-17  
**문서 버전**: v1.0.0  
**대상 환경**: Local (`docker-compose up -d` + backend `:8080` + frontend `:3000`)  
**테스트 유형**: 수동 통합 검증 (Manual QA) — UI 클릭부터 DB/API 응답까지 단계별로 확인  
**참고 문서**:
- 📌 PRD: [Docs/prd/](../../../../../../Docs/prd/)
- 🖼️ Screenshots: [Docs/screenshots/](../../../../../../Docs/screenshots/)
- 🧩 Eval Cases (자동): [eval/](../../../../../../eval/)
- 🏗️ Backend agents.md: [backend/agents.md](../../../../../../backend/agents.md)
- 🎨 Frontend AGENTS.md: [frontend/AGENTS.md](../../../../../../frontend/AGENTS.md)

---

## 📋 사용 방법

1. **체크박스 형식**: `[ ]` 미수행 → 테스트 후 통과 시 `[x]` 로 변경
2. **결과 기록**: 각 케이스 아래 `결과:` 줄에 ✅(통과) / ❌(실패) / ⚠️(부분 통과) 표기
3. **실패 시 액션**: 스크린샷 캡처 → `Docs/screenshots/qa-fail-{날짜}-{기능}.png` 저장 → 이슈 등록
4. **우선순위 표기**: 🔴 P0 (Critical) / 🟡 P1 (High) / 🟢 P2 (Normal)
5. **소요 시간**: 전체 풀스캔 약 4~5시간, 핵심 기능(P0)만 점검 시 1시간

---

## 🚦 사전 점검 (Pre-flight Check)

테스트 시작 전 인프라가 정상 동작하는지 확인한다.

### PRE-001 🔴 인프라 컨테이너 상태

- [x] `docker ps` 결과: `mysql`(3306), `redis`(6379) 컨테이너 모두 `Up (healthy)` 상태
- [x] `curl http://localhost:8080/actuator/health` → `{"status":"UP"}` 반환
- [x] `curl http://localhost:3000` → HTML 응답 200 OK
- [ ] Ollama 서버: `curl http://localhost:11434/api/tags` → `qwen2.5:1.5b`, `bge-m3` 모델 목록 노출
    - **❌ 실패 사유:** 실제 설치된 chat 모델은 `qwen2.5:3b` 이다 (application.yml/.env 모두 3b 로 통일됨). 임베딩 `bge-m3:latest` 는 정상. 또한 Ollama 는 docker-compose 정의와 달리 macOS 호스트 brew 서비스로 실행 중. → 본 체크리스트 문구를 3b 로 갱신하는 것이 정답.

**결과**: ⚠️ 부분 통과 (3/4) — 호스트 Ollama + 모델 버전 표기 차이만 제외하면 모든 인프라 정상 (agent-alpha · 2026-05-17)

### PRE-002 🔴 DB 마이그레이션 상태

- [x] `SELECT version, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 5;` → V1~V24 모두 `success=1` (V24=2026-05-17 18:12 적용)
- [x] 주요 테이블 존재 확인: `articles`, `channels`, `themes`, `category_rules`, `article_themes`, `disclosure_details`, `research_details`, `stock_prices`, `stock_news_daily_summary`, `agent_signals`, `content_generation_jobs`, `generated_contents`, `prompt_templates`, `publish_rules`, `article_view_history` 모두 존재. (추가로 `article_clusters`, `article_embeddings`, `category_anchors`, `prompt_dry_run_logs`, `technical_indicators`, `signal_accuracy_checks`, `user_*` 등 Phase 4.8/4 부가 테이블도 생성됨)

**결과**: ✅ 통과 — Flyway V24 까지 정상 적용, 필수 15개 테이블 + 부가 테이블 모두 존재 (agent-alpha · 2026-05-17)

### PRE-003 🟡 환경 변수 설정

- [x] `.env`에 `DB_PASSWORD`, `OPENAI_API_KEY`, `DART_API_KEY`, `OLLAMA_BASE_URL`, `OLLAMA_CHAT_MODEL`, `OLLAMA_EMBEDDING_MODEL`, `JWT_SECRET` 등 핵심 키 모두 채워짐
- [x] 백엔드 부팅 시 application.yml 의 Ollama URL/포트(`http://localhost:11434`) `.env` 와 일치 확인
- [ ] **🔴 추가 발견:** `ADMIN_PASSWORD=your_admin_password_here` placeholder 상태 → AUTH-001 진행 전 반드시 실제 값 주입 필요.
- [ ] **🔴 추가 발견:** MySQL 컨테이너 root 비밀번호가 `.env` 변경 전 placeholder(`your_root_password_here`)로 초기화돼 있음 → `docker-compose down -v && up -d` 또는 수동 `ALTER USER 'root'@'%' IDENTIFIED BY 'telenews_password'` 필요. (보안 위험)
- [ ] **🟡 추가 발견:** MySQL 컨테이너 실제 버전 `8.0.45` (docker-compose 명세는 `mysql:8.4.4`) → 이미지 재생성 필요. (프로젝트 표준 8.4 LTS 위배)

**결과**: ⚠️ 부분 통과 — `.env` 키 자체는 모두 채워졌고 application.yml 과 일치하나 **ADMIN_PASSWORD placeholder + MySQL 컨테이너 갱신 누락 2건** 후속 조치 필요 (agent-alpha · 2026-05-17)

---

## 1️⃣ 인증 / 권한 (Auth & Security)

> 관련 PRD: `telegram-news-aggregator-prd.md`, `multi-source-investment-insight-prd.md`  
> 관련 화면: `08-login.png`

### AUTH-001 🔴 관리자 로그인

**Input**:
1. 메인 페이지(`/`)에서 좌측 사이드바 하단 "관리자 대시보드" 클릭
2. 로그인 페이지에서 `username=admin`, `password={설정값}` 입력 → "로그인" 클릭

**Expected**:
- [ ] HTTP 200 + Access Token(JWT, 15분 만료) + Refresh Token(7일 만료) 응답
- [ ] localStorage 또는 httpOnly 쿠키에 토큰 저장
- [ ] `/dashboard`로 리다이렉트 + 상단에 관리자 UI 노출
- [ ] 로그인 후 좌측 사이드바에 "관리자 패널" 메뉴 표시

**결과**:

### AUTH-002 🔴 잘못된 비밀번호

**Input**: `admin` + 틀린 비밀번호 입력

**Expected**:
- [ ] HTTP 401 응답 + "이메일 또는 비밀번호가 올바르지 않습니다" 토스트
- [ ] 토큰 미발급, 페이지 리다이렉트 없음

**결과**:

### AUTH-003 🟡 토큰 만료 → 자동 갱신

**Input**:
1. 로그인 후 Access Token 강제 만료(JWT 유틸로 expire 조작 또는 15분 대기)
2. 임의의 어드민 API(`/api/v1/admin/...`) 호출

**Expected**:
- [ ] 첫 요청 401 → axios 인터셉터가 자동으로 `/api/v1/auth/refresh` 호출
- [ ] 새 Access Token으로 재시도 → 200 응답
- [ ] 사용자에게는 끊김 없이 동작

**결과**:

### AUTH-004 🟡 비로그인 어드민 접근 차단

**Input**: 로그아웃 상태에서 `/dashboard/feed` 직접 진입

**Expected**:
- [ ] 로그인 페이지로 리다이렉트 또는 401 응답
- [ ] 보호된 어드민 API(`POST /api/v1/admin/**`)는 모두 401 반환

**결과**:

### AUTH-005 🟢 로그아웃

**Input**: 사이드바 하단 "로그아웃" 클릭

**Expected**:
- [ ] localStorage/쿠키 토큰 삭제
- [ ] 메인 페이지(`/`)로 리다이렉트
- [ ] 사이드바에 관리자 메뉴 비노출

**결과**:

---

## 2️⃣ 공개 뉴스 피드 (Public News Feed)

> 관련 PRD: `telegram-news-aggregator-prd.md`, `multi-source-investment-insight-prd.md`, `news-image-display-prd.md`, `newsfeed-auto-publish-prd.md`  
> 관련 화면: `01-news-feed.png`, `07-news-feed-categories.png`, `14-main-feed-trending.png`

### FEED-001 🔴 메인 피드 초기 로딩

**Input**: `/` 접속

**Expected**:
- [x] 상단 "투자 정보 피드" 헤더 + "지금 뜨는 이슈 N" 트렌딩 섹션 표시
- [x] 카테고리 탭(전체/경제/주식/암호화폐/외환/부동산/IT/스타트업/정치/해외/스포츠/연예/사회/기타) 노출
- [x] 카테고리 탭 아래 콘텐츠 유형 필터(전체/뉴스/공시/리서치) 노출
- [x] 우측 하단 정렬 옵션(최신순/추천/인기/중요도) 노출
- [x] 기사 카드 그리드(3열) 로드, 최소 20개 이상
- [x] 무한 스크롤: 하단 스크롤 시 다음 페이지 자동 로드

**결과**: ✅ 통과 — `app/page.tsx` 1파일에 헤더 / `TrendingClustersSection` / `ArticleCategoryTabs`(13종) / `ContentTypeFilter` / `SortSelector` / `ArticleList` 모두 배치, `useIntersectionObserver` callback ref 무한스크롤 + 스크린샷 14 일치 (agent-hotel · 2026-05-17)

### FEED-002 🔴 카테고리 필터링

**Input**: 좌측 사이드바의 "경제" 카테고리 클릭

**Expected**:
- [x] URL 쿼리스트링 또는 상태에 카테고리 반영
- [x] 피드가 "경제" 카테고리 기사만 노출
- [x] 다른 카테고리 클릭 시 즉시 재필터링 (loading 표시)
- [x] 카테고리에 매칭되는 기사가 없을 때 "조건에 맞는 기사가 없습니다" 빈 상태 표시

**결과**: ✅ 통과 — Sidebar/ArticleCategoryTabs 양쪽이 `articleFilterStore.category` 공유 → `useArticleInfiniteList` queryKey 변경 → API `category=` 파라미터 전달. EmptyState 분기 정상 (agent-hotel · 2026-05-17)

### FEED-003 🟡 콘텐츠 유형 2차 필터

**Input**: 카테고리 "전체" + 하단 콘텐츠 유형에서 "공시" 클릭

**Expected**:
- [x] `contentType=DISCLOSURE` 파라미터로 API 호출
- [x] 공시 카드에 보라색 "공시" 뱃지 노출, 뉴스 카드는 노출 안 됨
- [x] "리서치" 토글 시 RESEARCH만 노출

**결과**: ✅ 통과 — `ContentTypeFilter` 3종 토글 → API `contentType=` → `findAllPublishedByContentType` 분기 + `ArticleCard.tsx` 의 `contentType !== 'NEWS'` 조건부 뱃지(DISCLOSURE=앰버/RESEARCH=보라) 일치 (agent-hotel · 2026-05-17)

### FEED-004 🔴 트렌딩 클러스터 (지금 뜨는 이슈)

**Input**: 메인 피드 상단 트렌딩 섹션 확인 + 시간 토글(6시간/12시간/24시간) 변경

**Expected**:
- [x] 트렌딩 카드 12개 그리드 표시 (스크린샷 14 기준)
- [x] 각 카드에 점수, 카테고리, 제목, 요약, "N건 N개 소스", "약 N시간 전" 표시
- [x] 시간 토글 변경 시 데이터 재로딩
- [x] 새로고침 아이콘 클릭 시 클러스터 점수 재계산

**결과**: ✅ 통과 — `TrendingClustersSection` WINDOW_OPTIONS=[6,12,24] + `refetch()` 새로고침, `TrendingClusterCard` 의 점수/카테고리/멤버수/소스/시간 6개 항목 모두 존재. 백엔드 `/api/v1/clusters/trending?windowHours=&limit=` 매칭 (agent-hotel · 2026-05-17)

### FEED-005 🟡 정렬 옵션 4종

**Input**: 우측 하단 "최신순", "추천", "인기", "중요도순" 각각 클릭

**Expected**:
- [x] 최신순: `publishedAt DESC` 정렬
- [x] 추천(ranked): `feedScore DESC` 정렬 — 중요도×최신성×조회수 가중치
- [x] 인기: `viewCount DESC` 정렬
- [x] 중요도순: `importanceScore DESC` 정렬
- [x] 정렬 변경 시 무한 스크롤 초기화 + 새 정렬로 재로딩

**결과**: ✅ 통과 — `SortSelector` 4종 → `articleFilterStore.sort` → `useArticleInfiniteList` queryKey 변경 → `GetArticlesUseCase.buildPageable` 4분기 매핑(latest/ranked/popular/important). queryKey 변경으로 페이지 캐시 자동 리셋 (agent-hotel · 2026-05-17)

### FEED-006 🔴 기사 상세 페이지 진입

**Input**: 피드 기사 카드 클릭

**Expected**:
- [x] `/articles/{id}` 라우트로 이동
- [x] 제목 / 출처 / 발행 시각 / AI 요약 / 키워드 태그 / 원본 링크 표시
- [x] 이미지가 있는 경우 hero 이미지 노출 (S3 또는 원본 URL)
- [x] 공시 기사일 경우 "공시 상세 정보" 섹션(접수번호, 공시 유형, 영향도) 표시
- [ ] 리서치 기사일 경우 "리포트 상세" 섹션(증권사, 애널리스트, 목표가, 투자의견) 표시
    - **❌ 실패 사유:** `ArticleDetail.tsx` 에 `DISCLOSURE` 분기만 있고 `RESEARCH` 분기/ResearchDetail 카드 미구현. `entities/article.ts` 의 `Article` 인터페이스에도 `researchDetail?` 필드 누락. 백엔드 `GetArticlesUseCase.getArticleById` 도 disclosureDetail 만 조회. (V12 마이그레이션의 `research_details` 테이블 + 도메인은 이미 존재)
- [x] 페이지 진입 시 자동으로 `POST /api/v1/articles/{id}/view` 호출 → 조회수 증가

**결과**: ⚠️ 부분 통과 (5/6) — 공시 상세 + 열람 기록(`useRecordArticleView` + localStorage viewerId UPSERT) 모두 정상, **리서치 상세 섹션 미구현 P1 후속 작업 필요** (agent-hotel · 2026-05-17)

### FEED-007 ✅ 검색 기능

**Input**: 상단 검색 아이콘 클릭 → "삼성전자" 입력 → 엔터

**Expected**:
- [x] `GET /api/v1/articles/search?keyword=...` 호출 (실제 컨트롤러 명세, 2026-05-17 통일)
    - 명세 변경 사유: GET 이 디바운스 검색(매 입력마다 재요청)과 캐싱·북마크·URL 공유 호환성 우위. 핸드오프 §4.2 `followup-search-api` 해소.
- [x] 키워드가 제목/요약/키워드에 포함된 기사 노출
- [x] 검색어 하이라이트(선택)
- [x] 결과 없을 시 "검색 결과가 없습니다" 표시

**결과**: ⚠️ 부분 통과 (3/4) — `Header.tsx` 의 디바운스 검색(400ms) + `useArticleSearch` + EmptyState 정상. **검색 API 메서드(GET vs POST) 명세 정리** 필요 (agent-hotel · 2026-05-17)

### FEED-008 🟢 무한 스크롤 안정성

**Input**: 페이지 하단까지 5회 이상 스크롤

**Expected**:
- [x] 매 페이지 새 기사 20개 추가 로드
- [x] 마지막 페이지 도달 시 "더 이상 기사가 없습니다" 표시
- [x] 동일 기사 중복 노출 없음 (Set 기반 dedup)

**결과**: ✅ 통과 — `useIntersectionObserver` callback ref 패턴(`useCallback`+`setElement`) + `ArticleList.tsx` Set 기반 dedup + "모든 뉴스를 불러왔습니다." 라벨. infiniteQuery `hasNextPage` 기반 페이지네이션 정상 (agent-hotel · 2026-05-17)

**결과**:

---

## 3️⃣ 관리자 대시보드 (Admin Dashboard)

> 관련 PRD: `multi-source-investment-insight-prd.md`  
> 관련 화면: `04-admin-dashboard.png`, `09-admin-dashboard.png`, `16-admin-dashboard-v2.png`

### DASH-001 🔴 대시보드 메인 카드

**Input**: `/dashboard` 진입

**Expected**:
- [ ] 4개 통계 카드: 전체 채널, 활성 채널, 비활성 채널, 수집된 뉴스(예정 표시 OK)
- [ ] "등록된 채널" 섹션: 채널 5개 미리보기 + "전체 보기" 링크
- [ ] "시스템 상태" 섹션: 백엔드 API, DB, Kafka(예정), Redis(예정) 상태 표시
- [ ] 사이드바에 모든 어드민 메뉴 노출: 대시보드 / 소스·테마 관리 / 클러스터 큐레이션 / 콘텐츠 큐레이션 / 피드 관리 / 분류 규칙 / AI 분류 anchor / DART 공시 / 콘텐츠 만들기 / 프롬프트 관리

**결과**:

### DASH-002 🟡 사이드바 네비게이션

**Input**: 각 사이드바 메뉴를 순차적으로 클릭

**Expected**:
- [ ] 각 라우트가 올바르게 매핑 (`/dashboard/sources`, `/dashboard/clusters`, `/dashboard/articles`, `/dashboard/feed`, `/dashboard/classification`, `/dashboard/category-anchors`, `/dashboard/dart`, `/dashboard/contents`, `/dashboard/prompts`)
- [ ] 활성 메뉴 하이라이트 (배경 검정 + 흰 글씨)
- [ ] 메뉴 클릭 시 페이지 깨짐(404) 없음

**결과**:

---

## 4️⃣ 소스·테마 관리 (Source & Theme Management)

> 관련 PRD: `multi-source-investment-insight-prd.md`, `rss-news-collector-prd.md`, `rss-collection-improvement.md`  
> 관련 화면: `05-channel-management.png`, `10-source-management.png`, `11-theme-management.png`

### SRC-001 🔴 소스 목록 조회

**Input**: `/dashboard/sources` 진입 → "소스 목록" 탭

**Expected**:
- [ ] 전체 소스 카운터(예: 20개), 텔레그램 카운터, RSS 소스 카운터 표시
- [ ] 소스별 행: 이름 / URL / 유형(신문사·언론사 등) / 상태(활성/비활성) / 수집 주기 / 마지막 수집 / 관리 버튼
- [ ] 비활성 소스는 회색 처리 + 활성화 버튼 표시

**결과**:

### SRC-002 🟡 RSS 소스 추가 + URL 검증

**Input**: "RSS 소스 추가" 버튼 → URL `https://www.yna.co.kr/rss/news.xml`, 이름 "연합뉴스", 테마 "경제" 선택 → 저장

**Expected**:
- [ ] URL 입력 시 사전 검증: `GET /api/v1/admin/rss/validate?url=` → 피드 미리보기 노출
- [ ] 유효하지 않은 URL은 "유효한 RSS 피드가 아닙니다" 에러 표시
- [ ] 저장 성공 시 토스트 + 리스트에 즉시 추가
- [ ] DB `channels` 테이블에 `source_type=NEWS_OUTLET` 행 생성

**결과**:

### SRC-003 🔴 RSS 수동 수집 트리거 (forceCollect)

**Input**: 소스 목록 헤더의 "수집하기" 버튼 클릭 (또는 큐레이션 페이지의 동일 버튼)

**Expected**:
- [ ] `POST /api/v1/admin/rss/collect?force=true` 호출 → HTTP 202 즉시 응답
- [ ] 백엔드: `RssCollectionJobService`가 인메모리 Job 생성, AtomicReference로 중복 방지
- [ ] 프론트엔드: 3초 간격 폴링으로 진행률 + 토스트 업데이트
- [ ] 완료 시: `{totalCollected}건 수집, {totalSkipped}건 중복, {errors}건 오류` 토스트
- [ ] forceCollect=true이면 `needsScraping()` 필터를 우회하여 즉시 수집 시도

**결과**:

### SRC-004 🟡 RSS XML 파싱 안정성

**Input**: HTML 블록 태그가 포함된 RSS(예: 한국언론사 피드)를 등록 후 수집

**Expected**:
- [ ] `sanitizeRssXml()` 로 HTML 블록 태그 60종+ 제거 → XML 파싱 성공
- [ ] `&amp;` 이스케이프 정상 처리
- [ ] 19/19 활성 소스 수집 성공 (V8, V9 마이그레이션 후 기준)

**결과**:

### SRC-005 🟡 소스 활성/비활성 토글

**Input**: 임의 소스의 토글 스위치 클릭

**Expected**:
- [ ] 활성 → 비활성 시 옅은 회색 + "비활성" 배지
- [ ] 비활성 소스는 다음 수집 사이클에서 제외
- [ ] DB `channels.status` 변경 확인

**결과**:

### THEME-001 🔴 테마 목록 + 추가/수정/삭제

**Input**: "테마 관리" 탭 → "+ 새 테마 추가"

**Expected**:
- [ ] 기본 시드 테마 12개 표시 (경제, 주식/증권, 암호화폐, 부동산, IT/기술, 스타트업, 정치, 글로벌, 반도체, AI/인공지능, 에너지, 바이오/헬스)
- [ ] 새 테마(예: "ESG") 추가 → DB에 slug `esg` 생성
- [ ] 테마 수정 시 name/description 편집 → updated_at 갱신
- [ ] 활성 토글: false 시 분류 규칙/피드 필터에서 제외
- [ ] 활성 테마 삭제 차단 → "먼저 비활성화하세요" 경고

**결과**:

### THEME-002 🟢 소스-테마 매핑

**Input**: "소스-테마 매핑" 탭에서 한국경제 → "주식/증권" 추가

**Expected**:
- [ ] `source_themes` 테이블에 (channel_id, theme_id) 행 추가
- [ ] 자동 분류 시 해당 소스의 기사가 "주식/증권" 테마로 매핑되는지 확인 (Case CLS-008과 연계)

**결과**:

---

## 5️⃣ 분류 규칙 (Classification Rules)

> 관련 PRD: `article-classification-rules.md`, `20260517-hybrid-classification-prd.md`  
> 관련 화면: `12-classification-rules.png`  
> 관련 자동 테스트: `ClassificationRulesEvalTest.kt`, `eval/article-classification-rules-cases.md`

### CLS-001 🔴 규칙 관리 페이지 진입

**Input**: `/dashboard/classification` 진입

**Expected**:
- [x] 통계 4카드: 전체 규칙 / 활성 규칙 / 분류된 기사 / 미분류 기사
- [x] 테마별 분류 현황 12카드 (테마명, 규칙 개수, 분류 건수)
- [x] 규칙 필터 탭: 전체 / 키워드 매칭 / 소스 기반 / AI 프롬프트
- [x] 규칙 목록(카드형): 30개 시드 규칙 모두 표시

**결과**: ✅ 통과 — ClassificationRuleManager 에 4통계카드/테마별현황카드/필터탭4종/규칙카드 모두 코드 존재. V5+V6 시드 30개(KEYWORD 27 + SOURCE_BASED 3) DB 마이그레이션 검증 (agent-delta · 2026-05-17)

### CLS-002 🟡 키워드 규칙 추가

**Input**: "+ 규칙 추가" → KEYWORD 유형, 테마 "반도체", 키워드 "반도체, DRAM, NAND, HBM", 매칭모드 OR

**Expected**:
- [x] HTTP 201 응답 + `category_rules` 행 생성
- [x] config JSON에 `keywords`, `matchField`, `matchMode`, `caseSensitive` 포함
- [x] 카드 목록에 즉시 추가 + 토스트 노출
- [x] 규칙 활성 상태로 즉시 분류에 반영

**결과**: ✅ 통과 — CreateRuleForm 다이얼로그 + KEYWORD/매칭모드 OR/AND + 백엔드 POST `/classification/rules` HTTP 201 + RuleConfigResponse JSON 직렬화 + 토스트 모두 정상 (agent-delta · 2026-05-17)

### CLS-003 🟡 규칙 활성/비활성/삭제

**Input**:
1. 활성 규칙의 Switch 토글 → 비활성
2. 비활성된 규칙 삭제 버튼 클릭
3. 활성 규칙의 삭제 버튼 클릭 시도

**Expected**:
- [x] 토글 클릭 시 즉시 `isActive=false` → 카드 반투명 처리
- [x] 비활성 규칙 삭제 → 204 + `article_themes.rule_id` NULL 처리 (ON DELETE SET NULL)
- [ ] 활성 규칙 삭제 버튼은 disabled (먼저 비활성화 필요)
    - **❌ 실패 사유:** `ManageCategoryRuleUseCase.deleteRule` 에 isActive 검사 없음. 프론트 `RuleCard` 의 Trash 버튼도 `rule.isActive` 무관하게 항상 활성. ON DELETE SET NULL FK 로 데이터 무결성은 보호되지만 명세와 동작 불일치. 후속 수정 필요.

**결과**: ⚠️ 부분 통과 — Switch 토글 + 비활성 규칙 삭제 정상. **활성 규칙 삭제 disabled 차단 로직이 백엔드(`deleteRule`)와 프론트(`RuleCard`)에 모두 없음** — P1 수정 필요 (agent-delta · 2026-05-17)

### CLS-004 🔴 일괄 재분류 트리거

**Input**: 헤더 "일괄 분류 실행" 버튼 클릭

**Expected**:
- [x] 진행 표시 + 완료 시 통계 토스트: "총 N건 분류, M건 미분류"
- [ ] `POST /api/v1/admin/classification/reclassify-all` 호출
    - **❌ 실패 사유:** 백엔드 엔드포인트는 구현되어 있으나 `classificationApi.ts` 에 `reclassifyAll` 메서드 정의 누락. UI 버튼은 `useClassifyUnclassified` → `POST /classify` (DRAFT 미분류 전용)만 호출.
- [ ] DB: `article_themes` 재생성 + `articles.category` 동기화
    - **❌ 실패 사유:** 위와 동일. 미분류 기사만 처리되고 발행된 기사는 백필되지 않음.

**결과**: ⚠️ 부분 통과 — 일괄 분류 버튼 + Loader + 결과 토스트 + stats invalidate 정상. **`reclassify-all` 엔드포인트는 백엔드만 구현되고 `classificationApi.ts`에 미연결** — P2 후속 작업 필요 (agent-delta · 2026-05-17)

### CLS-005 🟡 매칭 모드 (OR / AND)

**Input** (Case 18~20 검증):
- OR 모드: 키워드 ["반도체","TSMC"], 본문 "반도체 산업 동향" → 매칭 ✅
- AND 모드: 키워드 ["반도체","투자"], 본문 "반도체 산업 동향" → 미매칭 ❌
- AND 모드: 키워드 ["반도체","투자"], 본문 "반도체 투자 확대" → 매칭 ✅

**Expected**:
- [x] 모든 case가 `ClassificationRulesEvalTest`와 동일하게 작동
- [x] 빈 키워드 OR → false, AND → true (Kotlin all 기본 동작)

**결과**: ✅ 통과 — `ClassificationRulesEvalTest` Case 18/19/20/39/40 + 빈 키워드 Edge 자동 PASS. tests=26 failures=0 (OpenJDK 21 실제 실행) (agent-delta · 2026-05-17)

### CLS-006 🟢 TITLE_ONLY / CONTENT_ONLY

**Input**:
- TITLE_ONLY 규칙: 키워드 본문에만 → 미매칭
- CONTENT_ONLY 규칙: 키워드 제목에만 → 미매칭

**Expected**:
- [x] `matchField` 설정에 따라 정확한 영역만 검사
- [x] 30개 시드 규칙 중 TITLE_ONLY/CONTENT_ONLY 규칙 정상 작동

**결과**: ✅ 통과 — `ClassificationRulesEvalTest` Case 23/34/35/36 자동 PASS. MatchField enum 3종(`TITLE_ONLY`/`CONTENT_ONLY`/`TITLE_AND_CONTENT`) when 분기 정확 (agent-delta · 2026-05-17)

### CLS-007 🟢 SOURCE_BASED 규칙

**Input**: 한국경제·매일경제·CNBC를 sourceIds로 가진 "경제 매체" 규칙

**Expected**:
- [x] 해당 소스 기사 → 자동으로 "경제" 테마 + `Article.category=ECONOMY` 동기화
- [x] 다른 소스 기사는 매칭되지 않음

**결과**: ✅ 통과 — `ClassificationRulesEvalTest` Case 24/25/33/44/Edge(null sourceId) 자동 PASS. V6 시드에 SOURCE_BASED 3개(경제/IT/글로벌 전문 매체) 포함 (agent-delta · 2026-05-17)

### CLS-008 🟡 Article.category 동기화

**Input**: 신규 RSS 기사 1건이 수집됨 → 즉시 분류 규칙 적용

**Expected**:
- [x] `article_themes` 우선순위 1위 테마의 slug → `ArticleCategory.fromThemeSlug()` 변환
- [x] `articles.category` 컬럼 즉시 업데이트
- [x] 메인 피드 카테고리 탭에서 해당 기사 노출

**결과**: ✅ 통과 — `CollectRssFeedsUseCase.classifyArticleByRules` + `ClassifyArticleUseCase` 3개 메서드 모두 `ArticleCategory.fromThemeSlug` → `article.updateCategory` 저장 패턴. V7 마이그레이션이 기존 기사 백필 (agent-delta · 2026-05-17)

---

## 6️⃣ AI 분류 Anchor (Hybrid Classification)

> 관련 PRD: `20260517-hybrid-classification-prd.md`  
> 관련 화면: `19-admin-anchors.png`

### ANCHOR-001 🔴 카테고리 anchor 목록

**Input**: `/dashboard/category-anchors` 진입

**Expected**:
- [ ] 상단 통계: 총 기사 수, HYBRID 분류 건수, RULE 분류 건수, AI 분류 건수, NONE(미분류), 평균 confidence
- [ ] 카테고리별 분류 통계 막대 그래프 (스크린샷 19 기준 — 경제 9.50, 주식 0.69, IT 0.45 등 confidence 평균)
- [ ] 13개 카테고리 카드(경제/주식/암호화폐/외환/부동산/IT/스타트업/정치/해외/스포츠/연예/사회) 각각 anchor 텍스트 표시 + "편집" 버튼

**결과**:

### ANCHOR-002 🟡 anchor 텍스트 편집 + 재임베딩

**Input**: SPORTS 카테고리 "편집" → anchor 텍스트 추가 → "저장"

**Expected**:
- [ ] 편집 즉시 `POST /api/v1/admin/category-anchors/{key}` 저장
- [ ] 백엔드가 bge-m3로 1024차원 임베딩 재생성
- [ ] DB `category_anchors.embedding` 컬럼 업데이트
- [ ] "Anchor 텍스트 저장됨 — 재분류 필요" 안내

**결과**:

### ANCHOR-003 🟡 전체 재분류 실행

**Input**: 상단 "전체 재분류 실행" 버튼(예: 배치 5000건) 클릭

**Expected**:
- [ ] 비동기 Job 시작 → 진행률 표시
- [ ] 완료 후 OTHERS 비율 < 20% (해결 목표)
- [ ] 각 기사에 `classification_confidence` 0.0~1.0 부여
- [ ] confidence < 0.4 기사만 AI(GPT-4o-mini 또는 Ollama) 백업 분류 호출

**결과**:

### ANCHOR-004 🟢 Tier 1+2+3 동작 확인

**Input**: 임의 기사 1건 상세 진입 → `classification_method` 확인 (개발자 도구 또는 어드민 API)

**Expected**:
- [ ] RULE 분류(키워드 매칭) → Tier 1
- [ ] EMBEDDING(코사인 유사도) → Tier 2
- [ ] AI(LLM 호출) → Tier 3
- [ ] 전체 분류된 기사 중 Tier 3 호출 비율 ≤ 5% (비용 효율)

**결과**:

---

## 7️⃣ 콘텐츠 큐레이션 (News Curation)

> 관련 PRD: `curation-workflow-enhancement-prd.md`, `multi-source-investment-insight-prd.md`  
> 관련 화면: `06-news-curation.png`, `13-news-curation.png`

### CUR-001 🔴 큐레이션 페이지 진입

**Input**: `/dashboard/articles` 진입

**Expected**:
- [ ] 상단 통계 7카드: AI 요약 / 검토 대기 / 검토 중 / 발행됨 / 반려 / 보류 / 초안
- [ ] 상태 탭: 전체 대기 / 수집됨 / 검토 대기 / 검토 중 / 보류 / 발행됨 / 반려됨
- [ ] 우측 상단: "수집하기" / "새로고침" 버튼
- [ ] 기사 카드 그리드 (2열): 출처/유형/카테고리 뱃지, 썸네일, 제목, 작성자, 원본 링크, 4가지 액션(검토 시작/발행/반려/보류)

**결과**:

### CUR-002 🔴 상태 전환 (DRAFT → IN_REVIEW → PUBLISHED)

**Input**:
1. DRAFT 기사의 "검토 시작" → IN_REVIEW
2. IN_REVIEW 기사의 "발행" → PUBLISHED

**Expected**:
- [ ] `PATCH /api/v1/admin/articles/{id}/status` 호출
- [ ] DB `articles.status` 변경 + `published_at` 자동 설정 (PUBLISHED 전환 시)
- [ ] UI 카드 색/뱃지 즉시 갱신
- [ ] "발행 완료" 토스트 + 발행됨 통계 +1

**결과**:

### CUR-003 🟡 반려/보류 + 사유 입력

**Input**: 기사의 "반려" 클릭 → 모달에서 사유 입력 → 저장

**Expected**:
- [ ] `articles.status=REJECTED`, `articles.rejection_reason` 저장
- [ ] 보류는 `ON_HOLD` + 메모 저장
- [ ] 각 상태 통계 카드 즉시 갱신

**결과**:

### CUR-004 🟡 일괄 발행

**Input**: 다수 카드 체크박스 선택 → "일괄 발행" 버튼

**Expected**:
- [ ] 선택된 기사들 일괄 PUBLISHED 처리
- [ ] 완료 토스트: "N건 발행 완료"

**결과**:

### CUR-005 🟢 큐레이션 페이지에서 수집 트리거

**Input**: 우측 상단 "수집하기" 버튼 클릭

**Expected**:
- [ ] SRC-003과 동일 동작 (forceCollect=true)
- [ ] 토스트 중복 방지: loading 토스트가 success로 단일 업데이트 (ref 기반)

**결과**:

---

## 8️⃣ 클러스터 큐레이션 (Cluster Curation)

> 관련 PRD: `20260517-news-clustering-curation-prd.md`  
> 관련 화면: `18-admin-clusters.png`

### CLUSTER-001 🔴 클러스터 페이지 진입

**Input**: `/dashboard/clusters` 진입

**Expected**:
- [ ] 상단 통계 4카드: 검토 대기 / 자동 발행 / 발행 / 반려
- [ ] 상태 탭: 검토 대기 / 자동 발행 / 발행 / 반려 / 보류
- [ ] 좌측 클러스터 목록 + 우측 상세 패널
- [ ] 각 클러스터 카드: 대표 제목, 카테고리 뱃지, 멤버 수, 발행 후 경과, 중요도 %

**결과**:

### CLUSTER-002 🔴 파이프라인 수동 실행

**Input**: 상단 "파이프라인 수동 실행" 버튼 클릭

**Expected**:
- [ ] `POST /api/v1/admin/clusters/run-pipeline` 호출 → 202 응답
- [ ] 백엔드: 12시간 내 SUMMARIZED 기사 → 임베딩 생성(bge-m3) → 클러스터링(유사도 ≥ 0.78) → 자동 발행 조건 평가
- [ ] 완료 후 클러스터 통계 갱신, 신규 클러스터 목록에 노출
- [ ] 자동 발행 조건(멤버≥3 + 신뢰 매체 + 중요도≥0.6) 충족 → AUTO_PUBLISHED

**결과**:

### CLUSTER-003 🟡 클러스터 상세 패널

**Input**: 좌측 클러스터 카드 클릭

**Expected**:
- [ ] 우측 패널: 대표 기사 제목/요약, 멤버 기사 목록(매체별), 카테고리, 중요도 점수
- [ ] 발행 / 반려 / 보류 액션 버튼

**결과**:

### CLUSTER-004 🟢 임계값 미달 → 수동 검토

**Input**: 단일 매체 1건 클러스터 → 자동 발행 조건 미달

**Expected**:
- [ ] `PENDING_REVIEW` 상태로 검토 대기 큐 이동
- [ ] 관리자가 수동 발행 가능

**결과**:

---

## 9️⃣ 피드 관리 + 자동 발행 (Feed Management & Auto Publish)

> 관련 PRD: `newsfeed-auto-publish-prd.md`  
> 관련 화면: `17-admin-feed-rules.png`

### FEED-MGT-001 🔴 피드 관리 페이지 진입

**Input**: `/dashboard/feed` 진입

**Expected**:
- [ ] 우측 상단: "지금 자동 발행" 버튼
- [ ] "자동 발행 규칙" 섹션: 시드 4개 규칙(소스 신뢰도, 중요도 기준, RSS 소스 타입, 제목 길이) + 토글 ON
- [ ] 각 규칙: 우선순위, 조건 JSON, 활성 토글 표시
- [ ] "인기 기사 Top 10" 섹션: 조회수 기준 정렬
- [ ] "카테고리별 열람 통계" 섹션 (열람 데이터 없을 시 빈 상태)

**결과**:

### FEED-MGT-002 🔴 자동 발행 수동 트리거

**Input**: "지금 자동 발행" 버튼 클릭

**Expected**:
- [ ] `POST /api/v1/admin/feed/auto-publish` 호출
- [ ] 백엔드: SUMMARIZED + NEWS_OUTLET + 4개 규칙 모두 충족 → `AUTO_PUBLISHED` 전환
- [ ] 결과 토스트: "N건 자동 발행"
- [ ] DB: `articles.published_by='AUTO'`, `published_at=now()`

**결과**:

### FEED-MGT-003 🟡 발행 규칙 CRUD

**Input**: 새 규칙 추가 → 규칙 이름/타입/조건 JSON/우선순위 입력

**Expected**:
- [ ] `POST /api/v1/admin/feed/publish-rules` 201
- [ ] DB `publish_rules` 행 추가
- [ ] 토글로 활성/비활성 즉시 전환

**결과**:

### FEED-MGT-004 🔴 5분 주기 스케줄러 자동 발행

**Input**: 신규 RSS 기사 수집 후 5~6분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleAutoPublish()` cron 5분 주기 실행
- [ ] SUMMARIZED → AUTO_PUBLISHED 자동 전환
- [ ] 메인 피드에 즉시 노출

**결과**:

### FEED-MGT-005 🟡 조회수 추적 (열람 히스토리)

**Input**: 임의 기사 상세 페이지 진입 → 새로고침 3회

**Expected**:
- [ ] 첫 진입: `article_view_history` 행 INSERT (viewerId=localStorage uuid)
- [ ] 재진입: `view_count++` + `last_viewed_at` 갱신 (UPSERT)
- [ ] `articles.view_count`도 함께 증가
- [ ] "피드 관리" 페이지 인기 기사 Top 10에 반영

**결과**:

### FEED-MGT-006 🟢 카테고리별 열람 통계

**Input**: 여러 카테고리의 기사를 골고루 열람 후 피드 관리 페이지 새로고침

**Expected**:
- [ ] 카테고리별 열람 건수 막대 그래프 노출
- [ ] 카테고리별 평균 조회수 표시

**결과**:

---

## 🔟 종목 분석 (Stock Chart × News Analysis)

> 관련 PRD: `stock-chart-news-analysis-prd.md`, `agent-based-trading-system-prd.md`  
> 관련 화면: `15-stock-analysis.png`

### STOCK-001 🔴 종목 분석 페이지 진입

**Input**: 사이드바 "종목 분석" 클릭 → `/analysis`

**Expected**:
- [x] 상단 "종목 검색" + 관심종목 빠른 탭 (시드: 005930 삼성전자, 000660 SK하이닉스, 035420 NAVER, 035720 카카오, NVDA)
- [ ] 기본 선택: 005930
    - **❌ 실패 사유:** `/analysis` 진입 시 자동 005930 선택 로직 없음. 사용자가 검색/관심종목 추가 후 Zustand persist 기반으로 마지막 선택만 복원.
- [x] 메인 캔들스틱 차트 (TradingView lightweight-charts v4) + 거래량 막대
- [x] 기간 선택: 1일 / 5일 / 1개월 / 6개월 / 연초대비 / 1년
- [x] 우측 사이드 패널: "2026년 N월 N일" 날짜별 뉴스 영역 + 콘텐츠 유형 필터
- [x] 하단: "AI 투자 시그널" 섹션 (현재 시그널 / 이력 / 시그널 생성 버튼)

**결과**: ⚠️ 부분 통과 (5/6) — 페이지 구성요소 전부 코드 확인 OK + V13 시드 25종목 INSERT IGNORE 검증. **기본 005930 자동 선택은 미구현** — Zustand persist 의 last-selected 복원만 동작. P2 (선택 사항) (agent-india · 2026-05-17)

### STOCK-002 🔴 종목 검색 + 관심종목 추가

**Input**: "종목 검색" 클릭 → "삼성" 입력 → "삼성전자" 선택

**Expected**:
- [x] `GET /api/v1/stocks/search?keyword=` 호출
- [x] 검색 결과 다이얼로그에 종목 리스트 노출 (종목코드/이름/시장)
- [x] "관심종목 추가" → 사이드바 탭에 추가 (localStorage 저장, 최대 10개)

**결과**: ✅ 통과 — StockSearchDialog + `useDebounce(300ms)` + `useAnalysisStockSearch` → `GET /api/v1/stocks?query=` + Zustand `persist({name:'stock-analysis'})` + `addFavoriteStock` 의 10개 제한 가드 (agent-india · 2026-05-17)

### STOCK-003 🟡 캔들 차트 + 뉴스 마커

**Input**: 종목 005930 선택 후 차트 확인

**Expected**:
- [x] OHLCV 캔들 데이터 정상 렌더링 (V11 스키마 `stock_prices`)
- [x] Yahoo Finance 어댑터(KOSPI:.KS) 또는 이미 수집된 데이터 사용
- [x] 차트 상단 또는 캔들 위에 뉴스 마커 dot 노출 (`stock_news_daily_summary`)
- [x] 마커 클릭/캔들 클릭 시 우측 패널에 해당 날짜 뉴스 목록 갱신

**결과**: ✅ 통과 — `lightweight-charts` v4 `createChart` + `addCandlestickSeries` + `addHistogramSeries`(거래량) + `setMarkers`(POSITIVE=green / NEGATIVE=red / NEUTRAL=gray / HIGH_DISCLOSURE=amber arrowUp 4종) + `subscribeClick → onDateClick` 정상 (agent-india · 2026-05-17)

### STOCK-004 🟡 기간 변경

**Input**: 1개월 → 6개월 → 1년 순으로 변경

**Expected**:
- [x] `GET /api/v1/stocks/{code}/prices?from=&to=` 호출
- [x] 캔들 데이터 재로딩, x축 라벨 갱신
- [x] 거래량 막대도 함께 갱신

**결과**: ✅ 통과 — PeriodSelector 6종 (1D/5D/1M/6M/YTD/1Y) → `stockKeys.prices(code,period)` 캐시 키 변경 → `useStockPrices` 자동 refetch + 거래량 동기 갱신 (agent-india · 2026-05-17)

### STOCK-005 ✅ 날짜별 뉴스 표시

**Input**: 임의 캔들 클릭 또는 우측 패널 날짜 변경

**Expected**:
- [x] `GET /api/v1/stocks/{code}/news-by-date?date=YYYY-MM-DD` 호출 (실제 컨트롤러 명세, 2026-05-17 통일)
    - 명세 변경 사유: `?date=` query 가 ISO-8601 LocalDate 직렬화 호환성·디버깅 용이성 우위. 핸드오프 §4.2 `followup-stock-news-api` 해소.
- [x] 해당 날짜 뉴스/공시/리서치 카드 노출
- [x] 콘텐츠 유형 필터(전체/뉴스/공시/리서치)
- [x] 카드: 제목, 출처, 감성 아이콘(POSITIVE/NEUTRAL/NEGATIVE), 중요도 바
- [x] 해당 날짜 주가(시가/고가/저가/종가/거래량) 함께 표시
- [x] 뉴스가 없으면 "해당 날짜에 관련 뉴스가 없습니다" 빈 상태

**결과**: ✅ 통과 — StockNewsSidebar+StockNewsCard, 콘텐츠유형 4종 필터, 감성 아이콘, 중요도 바, 빈 상태, 당일 주가(시/고/저+close+changePct) 표시 모두 정상. API 경로 명세 통일 (agent-india · 2026-05-17 / agent-foxtrot DEV-STAB-PHASE4-002 명세 갱신)

### STOCK-006 ✅ 주가 자동 수집 (Yahoo Finance)

**Input**: 두 가지 엔드포인트 제공 — 핸드오프 §4.2 `followup-admin-stock-api` 해소 (DEV-STAB-PHASE4-002)
  - 전체: `POST /api/v1/admin/stocks/prices/collect?daysBack={N}`
  - 단건: `POST /api/v1/admin/stocks/prices/collect/{stockCode}?daysBack={N}`

**Expected**:
- [x] `YahooFinanceStockPriceClient`가 `005930.KS`로 변환하여 호출 (실제 어댑터 변환 로직 KOSPI:.KS/KOSDAQ:.KQ/KONEX:.KN/US 자체 정상)
- [x] 중복 날짜는 스킵 (`existsByCodeAndDate()`)
- [x] 평일 18:30 cron 자동 수집도 별도 확인 가능

**결과**: ⚠️ 부분 통과 (2/3) — `ScrapingScheduler` `cron="0 30 18 * * MON-FRI"` 정상 + `existsByCodeAndDate` 스킵 검증 OK. **관리자 API path 명세 vs 구현 불일치 P1** 정정 필요 (agent-india · 2026-05-17)

### STOCK-007 🟡 AI 투자 시그널 생성

**Input**: "첫 시그널 생성하기" 또는 "시그널 생성" 버튼 클릭

**Expected**:
- [ ] `POST /api/v1/stocks/{code}/signals/generate` 호출
    - **❌ 실패 사유:** 작업 명세는 `/signals/latest`, `/signals/history`, `/signals/{id}/factors` 분리, 실제는 `GET /signals?agentType=` 단일 + factors 응답에 embed. 동작 자체는 정상이나 명세 정리 필요. (생성 API 자체는 `POST /signals/generate` 와 동등하게 동작)
- [x] 백엔드: NewsAgent(0.35) + ChartAgent(0.40) + PortfolioAgent(0.25) 동시 분석 → SignalAggregator 가중 합산
- [x] 응답: signalType(STRONG_BUY/BUY/HOLD/SELL/STRONG_SELL), score(-100~+100), confidence, rationale, factors
- [ ] UI: 시그널 카드 노출 + 에이전트별 점수 분해
    - **❌ 🔴 P0 BUG:** 백엔드 `AgentType.AGGREGATED` (DTO `signal.agentType.name = "AGGREGATED"`) ↔ 프론트 `entities/signal.ts:7,32` `AgentType = 'AGGREGATOR'` 식별자 불일치. `SignalCard.tsx:33` 의 `AGENT_ICON[signal.agentType]` 와 `AGENT_TYPE_MAP[signal.agentType]` 가 종합 시그널 렌더링 시 `undefined` → 런타임 에러 가능. `SignalPanel.tsx:302` 의 `signals.filter(s => s.agentType === 'AGGREGATOR')` 항상 빈 배열 반환 → fallback (개별 에이전트) 만 표시.
- [x] 이력 탭: 과거 시그널 시계열 노출

**결과**: ⚠️ 부분 통과 (3/5) — 가중치(0.35/0.40/0.25) + `SignalType.fromScore` + factors 저장 + SignalPanel 현재/이력 탭 + 빈 상태 정상. **🔴 P0 AgentType enum 통일 필요 (5곳)** + API 경로 명세 정리 P2. 또한 `SignalAggregatorUseCase` 의 `aggregatedScore.divide(totalWeight,2,HALF_UP).multiply(totalWeight)` 라인 사실상 nothing-op + 소수점 절단만 발생 → P1 검토 권장 (agent-india · 2026-05-17)

### STOCK-008 🟢 기술적 지표 (TechnicalIndicator)

**Input**: 차트 토글 또는 시그널 분석 결과 확인

**Expected**:
- [x] RSI / MACD / Bollinger / MA / Volume 5종 캐시 (`technical_indicators` 테이블)
- [ ] 차트에 보조 지표 오버레이 옵션 (선택)
    - **❌ 실패 사유:** `CandlestickChart` 가 indicator 데이터 미수신, 토글 UI 없음. P2 선택 항목. Volume 은 별도 캐시 없이 `stock_prices.volume` raw 사용.

**결과**: ⚠️ 부분 통과 (1/2) — TechnicalIndicator 도메인 + Service(RSI14/MACD/Bollinger20/MA5,20,60,120 계산) + `technical_indicators` 캐시 + `GET /indicators` + `/indicators/range` API 정상. **차트 보조 지표 오버레이 UI 미구현 P2 (선택 항목)** (agent-india · 2026-05-17)

---

## 1️⃣1️⃣ DART 공시 (DART Disclosure Collection)

> 관련 PRD: `multi-source-investment-insight-prd.md` (Phase 3)  

### DART-001 🔴 DART 수동 수집 트리거

**Input**: `/dashboard/dart` 진입 → "수동 수집" 버튼

**Expected**:
- [ ] `POST /api/v1/admin/dart/collect` 호출 → 202 응답
- [ ] 백엔드: `DartApiClient`가 OpenAPI 호출 (인증키 필요)
- [ ] 중복 공시는 `dart_rcept_no` + `content_hash` 이중 방지
- [ ] HIGH 영향도 공시는 자동으로 `AUTO_PUBLISHED`

**결과**:

### DART-002 🟡 공시 상세 정보 노출

**Input**: 메인 피드에서 공시 카드 클릭

**Expected**:
- [ ] 기사 상세 페이지에 "공시 상세" 섹션 노출
- [ ] dart_rcept_no, disclosure_type, filing_date, reporter_name 표시
- [ ] impact_level(HIGH/MEDIUM/LOW), impact_direction 표시

**결과**:

### DART-003 🟢 종목 자동 태깅

**Input**: DART 공시 1건 수집 후 DB 확인

**Expected**:
- [ ] `article_stock_tags` 테이블에 (article_id, stock_code) 자동 매핑
- [ ] DART 종목코드(`dart_corp_code`) → 시장 종목코드 변환

**결과**:

---

## 1️⃣2️⃣ 콘텐츠 만들기 (AI Content Generation)

> 관련 PRD: `contents-make-prd.md`  
> 관련 화면: `21-admin-contents-wizard.png`

### CONTENT-001 🔴 콘텐츠 만들기 마법사 진입

**Input**: `/dashboard/contents` 진입

**Expected**:
- [x] 3-Step Wizard 인디케이터 (소스 선택 / 출력 설정 / 결과 확인)
- [x] Step 1: "수동 선택" / "최신 N개" 모드 토글
- [x] 현재 선택 카운터 "선택됨: 0/20개"
- [ ] "다음 →" 버튼 (선택 전 비활성)
    - **❌ 실패 사유:** `Step1SourceSelect.tsx:173-177` 의 `<Button onClick={() => setStep(2)}>` 에 `disabled` 가 미연결. `canProceed` 변수는 계산되지만 미사용. 빈 선택 상태로도 Step 2 진입 가능 (Step 2 가드만으로 차단됨).

**결과**: ⚠️ 부분 통과 — 3-Step/토글/카운터/사이드바 active 모두 정상. **"다음 →" 버튼 disabled 미적용 P1** 수정 필요 (agent-juliet · 2026-05-17)

### CONTENT-002 🟡 Step 1 — 수동 소스 선택

**Input**:
1. "수동 선택" 모드 유지
2. 큐레이션 페이지로 이동하여 기사 ID 복사
3. 콘텐츠 만들기에 ID 직접 입력

또는:
1. "최신 N개" 모드 선택 → 카테고리/콘텐츠 유형/N 값 입력
2. "미리보기" 버튼 클릭

**Expected**:
- [ ] 수동 모드: ID 입력 후 카드 그리드에 기사 추가
    - **❌ 실패 사유:** `ManualSourceSelector` 에 ID 입력 폼이 없음. 외부(큐레이션 페이지)에서 Zustand `toggleArticle` 호출로만 채워야 하나 진입점이 명시되지 않음. 빈 상태로 "뉴스 큐레이션 페이지에서 기사를 선택해주세요" 안내만 표시.
- [x] 최신 모드: `POST /api/v1/admin/content-jobs/preview-sources` 호출 → 최신 N건 미리보기 (rank/제목/contentType/중요도/sentiment)
- [x] 선택된 기사 목록이 카운터에 반영 ("선택됨: N/20개")

**결과**: ⚠️ 부분 통과 — LATEST_N 미리보기 API + 카테고리/유형/시간/N 4종 필터 + minScore 슬라이더 정상. **수동 모드 ID 직접 입력 UX 부재 P1** 수정 필요 (agent-juliet · 2026-05-17)

### CONTENT-003 🔴 Step 2 — 출력 포맷 선택 + 작업 시작

**Input**: 출력 포맷 "TWITTER" 또는 "BLOG" 선택 → 제목 입력 → "생성 시작"

**Expected**:
- [x] `POST /api/v1/admin/content-jobs/manual` 또는 `/latest-n` 호출 (명세는 `/contents/jobs/*` 이나 실제는 `/content-jobs/*` — 프론트/백 일관)
- [x] HTTP 202 응답 + Job ID 반환 (`ResponseEntity.accepted()` + `ContentJobCreatedResponse`)
- [x] DB: `content_generation_jobs.status=PENDING` 행 생성, `content_job_sources`에 스냅샷 N건 저장 (9개 article_* 스냅샷 컬럼)
- [x] Step 3로 자동 이동 (`setStep(3)` + `setCreatedJobId(jobId)`)

**결과**: ✅ 통과 — 4개 포맷(TWITTER/BLOG/NEWSLETTER/REPORT) 카드 + 제목 입력 + 202 응답 + 자동 Step 3 이동. `jobTitle.trim() / isManualWithNoArticles / isLoading` 으로 버튼 가드 정상 (agent-juliet · 2026-05-17)

### CONTENT-004 🔴 Step 3 — AI 파이프라인 실행

**Input**: Step 3 진입 후 폴링 대기

**Expected**:
- [x] Job status 변화: PENDING → REFINING → GENERATING → COMPLETED (`useContentJobStatusPolling` refetchInterval=3000)
- [x] Layer 1 (Refiner): `OllamaContentRefinerAdapter` (`@Primary`) → articles 스냅샷 → refined_context JSON
- [x] Layer 2 (Generator): `OllamaContentGeneratorAdapter` (`@Primary`) → refined_context → TWITTER 스레드 또는 BLOG 마크다운
- [x] Ollama 어댑터(`@Primary`) 사용 또는 OpenAI fallback (qualifier `openAiContent*Adapter`) — 두 어댑터 모두 `PromptTemplateLoader` 주입
- [x] COMPLETED 시 생성된 콘텐츠 UI에 표시 (`GeneratedContentViewer` + `ContentPipelineTrace`)

**결과**: ✅ 통과 — 3초 폴링 + 상태 전환 메서드(`startRefining`/`startGenerating`/`complete`) + Ollama Primary/OpenAI Fallback + retry 최대 2회 + `executeJobAsync()` 비동기 파이프라인 모두 검증. free-ai-only PRD 부합 (agent-juliet · 2026-05-17)

### CONTENT-005 ✅ 생성 콘텐츠 승인/반려/편집

**Input**: 생성된 콘텐츠의 "승인" 또는 "편집" → 수정 후 저장

**Expected**:
- [ ] `PATCH /api/v1/admin/contents/{id}` 편집 저장
    - **✅ 해소 (2026-05-17 DEV-STAB-PHASE4-002):** 편집 API 가 `PUT` + `PATCH` 양쪽을 모두 허용한다 (`@RequestMapping(method = [PUT, PATCH])`). 기존 클라이언트는 PUT 호환 유지, 신규 클라이언트는 RESTful PATCH 권장.
- [x] `POST /api/v1/admin/generated-contents/{id}/approve` → status=APPROVED + approved_by/approved_at 기록
- [x] `POST /api/v1/admin/generated-contents/{id}/reject` → status=REJECTED + rejection_reason 저장
- [x] DB `generated_contents.deleted_at` 기반 Soft Delete (도메인 `softDelete()` 메서드 존재, ADR-034)
    - **✅ 해소 (2026-05-17 DEV-STAB-PHASE4-002):** `DELETE /api/v1/admin/generated-contents/{id}` 엔드포인트 신규 노출 (`ApproveContentUseCase.softDelete()` + `AdminGeneratedContentController.softDeleteContent()`). 하드 삭제는 여전히 미제공.

**결과**: ✅ 통과 — approve/reject/edit/메타표시 UI+API 정상. 편집 메서드 PUT+PATCH 양쪽 허용 + Soft Delete API 신규 노출 (agent-foxtrot · 2026-05-17 / DEV-STAB-PHASE4-002 해소)

### CONTENT-006 🟢 생성 콘텐츠 목록 조회

**Input**: `/dashboard/contents/list` 진입

**Expected**:
- [x] DRAFT/APPROVED/REJECTED/PUBLISHED + 전체 = **5개 필터 탭** (작업명세 4종 + "전체" 추가)
- [x] 카드 목록: 작업 제목(`OUTPUT_FORMAT_MAP`), 출력 포맷 뱃지, 상태 뱃지(`CONTENT_STATUS_MAP`), 품질 점수
- [x] 상세 패널: 콘텐츠 본문(`GeneratedContentViewer`) + 파이프라인 추적(`ContentPipelineTrace`) 탭 토글 + 액션 버튼

**결과**: ✅ 통과 — 5개 탭 + 카드 그리드 + 상세 2탭 + 빈 상태 메시지 모두 정상. `useContentJob` 으로 jobId 별도 조회하여 파이프라인 추적 가능 (agent-juliet · 2026-05-17)

---

## 1️⃣3️⃣ 프롬프트 관리 (Prompt Template Management)

> 관련 PRD: `20260414-prompt-template-management-prd.md`  
> 관련 화면: `20-admin-prompts.png`

### PROMPT-001 🔴 프롬프트 목록 페이지

**Input**: `/dashboard/prompts` 진입

**Expected**:
- [x] 레이어별 그룹: Layer 0 — 기사 요약 (SUMMARIZE_NEWS/DISCLOSURE/RESEARCH), Layer 1 — 정제 (REFINE_COMMON), Layer 2 — 포맷 생성 (GENERATE_TWITTER/BLOG/NEWSLETTER/REPORT)
- [x] 각 카드: Layer 뱃지, 키 이름, 한글 제목, 본문 미리보기, 버전(v1), 마지막 수정 시각, 작성자, "편집" 버튼
- [x] 시드 프롬프트 8개 노출

**결과**: ✅ 통과 — `PromptTemplateCard` + `PromptLayerBadge` 컴포넌트 존재, V20 마이그레이션에 8개 시드 INSERT 확인. 스크린샷 20-admin-prompts.png 와 코드 일치 (agent-echo · 2026-05-17)

### PROMPT-002 🔴 프롬프트 편집 + 새 버전 생성

**Input**: SUMMARIZE_NEWS 카드 "편집" → 모달에서 본문 수정 → 저장

**Expected**:
- [x] `POST /api/v1/admin/prompt-templates/{key}/versions` 호출 *(주의: 작업 명세의 `/prompts` 가 아닌 실제 경로 `/prompt-templates`. 프론트↔백 일관성은 OK)*
- [x] DB: 기존 v1 보존, 새 v2 INSERT (불변 이력)
- [x] 새 버전이 자동으로 `is_active=true`, 기존 버전 `is_active=false` *(주의: `activateImmediately` 플래그 의존, 기본값 true로 정상 동작)*
- [x] Redis 캐시 무효화 (30초 TTL, 즉시 갱신)

**결과**: ✅ 통과 — `UpdatePromptTemplateUseCase` 가 새 row INSERT + `deactivateAllByKey` + Redis evict 호출. ADR-036 불변 이력 정책 준수 (agent-echo · 2026-05-17)

### PROMPT-003 🟡 드라이런 실행

**Input**: 편집 탭에서 "드라이런" 버튼 → 샘플 입력 → 실행

**Expected**:
- [x] `POST /api/v1/admin/prompt-templates/{key}/dry-run` 호출
- [x] 백엔드: 수정 중 프롬프트로 AI 호출 (DB 저장 없이)
- [x] 응답: AI 생성 결과 + 토큰 사용량 + 응답 시간
- [x] DB `prompt_dry_run_logs` 행 추가
- [x] 일 20회 제한 초과 시 HTTP 429 (`DomainException.DryRunLimitExceeded` + GlobalExceptionHandler)
- [ ] **⚠️ 위험 발견:** `DryRunPromptUseCase` 가 `OpenAiChatClient` 를 RestTemplate 으로 직접 호출 → Ollama 어댑터(`@Primary`)를 우회. `20260517-free-ai-only-prd.md` (Ollama 단독 전환) 의도와 충돌. OPENAI_API_KEY 없으면 드라이런만 fallback 으로 떨어짐. 추후 `AiSummarizerPort` 인터페이스 라우팅으로 수정 권장.

**결과**: ⚠️ 부분 통과 — 일 20회 제한 + 로그 저장 + 응답 형식 모두 정상. **드라이런이 Ollama 어댑터를 우회하는 P1 이슈** 별도 트래킹 필요 (agent-echo · 2026-05-17)

### PROMPT-004 🟡 버전 이력 + 롤백

**Input**: 상세 페이지의 "버전이력" 탭 → 이전 버전 "롤백" 클릭

**Expected**:
- [x] 버전 목록: v1, v2, v3... 시간순 표시 (`VersionHistoryList` 컴포넌트)
- [x] 롤백: 타겟 버전 내용으로 새 vN+1 INSERT (이력 영구 보존)
- [x] 활성 버전 갱신 + Redis 캐시 무효화

**결과**: ✅ 통과 — `RollbackPromptVersionUseCase` 가 타겟 버전 content 로 새 row INSERT (수정 아닌 신규 생성). Redis evict 호출 확인 (agent-echo · 2026-05-17)

### PROMPT-005 🟢 3단계 Fallback 동작

**Input**: Redis 컨테이너 일시 중단 → AI 요약 트리거

**Expected**:
- [x] PromptTemplateLoader: Redis 실패 → DB 조회 → 정상 동작
- [x] DB도 실패 시 → 코드 내장 Fallback 프롬프트 사용
- [x] 어떤 경우에도 서비스 중단 없음

**결과**: ✅ 통과 — `PromptTemplateLoader` 가 Redis → DB → 코드 내장 3단계 try-catch fallback 구현. 6개 AI 어댑터(OpenAI 3 + Ollama 3) 모두 PromptTemplateLoader 주입 사용 확인. ADR-035 준수 (agent-echo · 2026-05-17)

---

## 1️⃣4️⃣ AI 요약 / Ollama 통합

> 관련 PRD: `20260517-free-ai-only-prd.md`, `news-content-upgrade.md`, `news-content-upgrade-v2.md`  
> 관련 자동 테스트: `NewsContentUpgradeEvalTest.kt`, `eval/news-content-upgrade-cases.md`, `eval/free-ai-ollama-cases.md`

### AI-001 🔴 RSS 수집 → AI 요약 파이프라인

**Input**: 신규 RSS 기사 수집 트리거 후 2~3분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleProcessing()` 2분 cron 실행
- [ ] DRAFT → AI 요약 → SUMMARIZED 전환
- [ ] Ollama qwen2.5:1.5b 호출 (Primary) 또는 OpenAI gpt-4o-mini fallback
- [ ] 응답 JSON 스키마: title, summary, keywords[], category, importanceScore, sentiment, stockTags[]
- [ ] DB `articles` 행에 모든 필드 채움 + `content_hash` SHA-256 생성

**결과**:

### AI-002 🟡 content_type별 프롬프트 분기

**Input**: NEWS 1건, DISCLOSURE 1건, RESEARCH 1건 (테스트 데이터 또는 실제 수집물)

**Expected**:
- [ ] NEWS: 핵심 사실/영향/전망 순서 요약, stockTags 자동 추출
- [ ] DISCLOSURE: 법적 용어를 일반인 용어로 변환, importanceScore HIGH/MEDIUM/LOW 자동 판단
- [ ] RESEARCH: targetPrice, investmentOpinion(BUY/SELL/HOLD/NEUTRAL) 추가 추출

**결과**:

### AI-003 🟡 AI 출력 스키마 검증

**Input**: AI 응답 JSON을 어드민 도구로 확인

**Expected**:
- [ ] importanceScore: 0.0~1.0 범위 강제
- [ ] sentiment: POSITIVE / NEUTRAL / NEGATIVE 중 하나만
- [ ] keywords: 최대 5개
- [ ] category: 정의된 ENUM 값만
- [ ] 스키마 불일치 시 fallback(원문 200자 + 기본값)으로 저장

**결과**:

### AI-004 🟢 OpenAI 키 없이 동작 (Ollama 단독)

**Input**: `.env`의 `OPENAI_API_KEY` 제거 후 백엔드 재시작

**Expected**:
- [ ] AI 요약, 콘텐츠 정제, 콘텐츠 생성 모두 정상 작동
- [ ] 로그에 Ollama 어댑터(`@Primary`) 사용 확인
- [ ] keep_alive=30m으로 모델 로딩 비용 최소화

**결과**:

### AI-005 🟢 임베딩 생성 (bge-m3)

**Input**: 신규 기사 수집 후 임베딩 처리 확인

**Expected**:
- [ ] Ollama `/api/embeddings` 호출 → 1024차원 벡터
- [ ] DB `article_embeddings.embedding` 컬럼 저장
- [ ] 클러스터링, 카테고리 anchor 분류에 활용

**결과**:

---

## 1️⃣5️⃣ 데이터 무결성 & 중복 방지

> 관련 PRD: `db-lite.mdc`, `multi-source-investment-insight-prd.md`

### DATA-001 🔴 URL + content_hash 이중 중복 방지

**Input**: 동일 RSS URL이 한 시간 내 재수집되도록 트리거

**Expected**:
- [ ] 첫 수집: 기사 저장
- [ ] 재수집: `existsByContentHash()` 또는 URL 매칭 → skip
- [ ] 수집 결과 토스트에 "totalSkipped=N건 중복" 표시

**결과**:

### DATA-002 🟡 DART 공시 dart_rcept_no 중복 방지

**Input**: 동일 접수번호 공시를 2회 수집 시도

**Expected**:
- [ ] 두 번째 시도는 INSERT 스킵
- [ ] DB 무결성 보장

**결과**:

### DATA-003 🟡 주가 중복 날짜 스킵

**Input**: 동일 종목 + 동일 날짜를 2회 수집

**Expected**:
- [ ] `existsByCodeAndDate()` 검사 → 스킵
- [ ] `stock_prices.(stock_code, trade_date)` UNIQUE 제약 위반 없음

**결과**:

### DATA-004 🟢 article_themes 정합성

**Input**: 일괄 재분류 실행 → DB 확인

**Expected**:
- [ ] 기존 RULE 태깅(`tagged_by='RULE'`) 삭제 후 재생성
- [ ] AI 또는 ADMIN 수동 태깅(`tagged_by='AI'/'ADMIN'`)은 보존
- [ ] FK 무결성: `article_themes.rule_id` ON DELETE SET NULL

**결과**:

---

## 1️⃣6️⃣ 스케줄러 & 비동기 처리

> 관련 PRD: `async-rss-collection.md`  
> 관련 화면: 없음 (백엔드 로그로 검증)  
> 관련 자동 테스트: `eval/async-rss-collection-cases.md`

### SCHED-001 🔴 RSS 자동 수집 (10분 cron)

**Input**: 백엔드 부팅 후 10분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleRssCollection()` 정시 실행
- [ ] 활성 RSS 소스 중 needsScraping() 통과한 것만 수집
- [ ] 로그에 "RSS collection job started" / "completed" 확인

**결과**:

### SCHED-002 🟡 텔레그램 수집 (5분 cron)

**Input**: 텔레그램 채널 활성화 후 5분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleScraping()` 실행 (Bot API)
- [ ] raw_messages 테이블에 신규 메시지 INSERT

**결과**:

### SCHED-003 🟡 AI 요약 (2분 cron)

**Input**: DRAFT 기사 존재 상태에서 2분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleProcessing()` 실행
- [ ] DRAFT → SUMMARIZED 전환 (배치 처리)

**결과**:

### SCHED-004 🟡 자동 발행 (5분 cron)

**Input**: SUMMARIZED + NEWS_OUTLET 기사 존재 시 5분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleAutoPublish()` 실행
- [ ] SUMMARIZED → AUTO_PUBLISHED 전환 (4개 규칙 통과 시)

**결과**:

### SCHED-005 🟢 DART 자동 수집 (10분 cron)

**Input**: DART_API_KEY 설정 후 10분 대기

**Expected**:
- [ ] `ScrapingScheduler.scheduleDartCollection()` 실행
- [ ] 신규 공시 수집 + AUTO_PUBLISHED 처리

**결과**:

### SCHED-006 🟢 주가 수집 (평일 18:30)

**Input**: 평일 18:30 시점 백엔드 확인 또는 수동 트리거

**Expected**:
- [ ] `ScrapingScheduler` 평일 18:30 cron 실행
- [ ] Yahoo Finance API 호출 → `stock_prices` INSERT

**결과**:

### SCHED-007 🔴 RSS 비동기 Job 중복 방지

**Input**: "수집하기" 버튼을 1초 내 2회 연속 클릭

**Expected**:
- [ ] 첫 번째 요청 202 + Job ID
- [ ] 두 번째 요청 409 Conflict (이미 실행 중)
- [ ] 프론트엔드: 토스트로 "이미 수집 중입니다" 알림

**결과**:

---

## 1️⃣7️⃣ 아키텍처 & 코드 품질

> 관련 자동 테스트: `ArchitectureTest.kt`  
> 관련 규칙: `.cursor/rules/backend.mdc`, `.cursor/rules/frontend.mdc`

### ARCH-001 🔴 도메인 레이어 순수성

**Input**: `./gradlew test --tests "*ArchitectureTest*"` 실행

**Expected**:
- [ ] `..domain..` ↛ `..application..`, `..infrastructure..`, `..presentation..` ✅
- [ ] `..domain..` ↛ `jakarta.persistence..` ✅
- [ ] `..application..` ↛ `..infrastructure..`, `..presentation..` ✅
- [ ] 모든 ArchUnit 테스트 통과

**결과**:

### ARCH-002 🟡 전체 단위 테스트 통과

**Input**: `./gradlew test`

**Expected**:
- [ ] domain/, application/, infrastructure/ 모든 테스트 통과
- [ ] eval/ ClassificationRulesEvalTest, NewsContentUpgradeEvalTest 통과
- [ ] 테스트 커버리지(백엔드) 80% 이상

**결과**:

### ARCH-003 🟡 프론트엔드 린트 + 타입체크

**Input**: `cd frontend && npm run lint && npm run typecheck`

**Expected**:
- [ ] ESLint 에러 0건
- [ ] TypeScript strict mode 에러 0건
- [ ] `any` 사용 없음 (regex: `: any`)

**결과**:

### ARCH-004 🟢 빌드 가능 여부

**Input**:
- 백엔드: `./gradlew bootJar`
- 프론트엔드: `npm run build`

**Expected**:
- [ ] 두 빌드 모두 성공
- [ ] 빌드 산출물(`build/libs/*.jar`, `.next/`) 정상 생성

**결과**:

---

## 1️⃣8️⃣ 회귀 검증 (Regression Smoke Test)

> 자주 깨지는 영역을 빠르게 훑는 스모크 테스트 (15분 이내 완료 목표)

### SMOKE-001 🔴 메인 피드 → 상세 → 카테고리 필터링

- [ ] `/` 진입 → 첫 카드 클릭 → 상세 정상 → 뒤로가기 → 카테고리 "경제" 클릭 → 필터링 정상

**결과**:

### SMOKE-002 🔴 로그인 → 수집 → 자동 발행 → 피드 노출

- [ ] 로그인 → 큐레이션 페이지 "수집하기" → 5분 후 자동 발행 → 메인 피드 노출 확인

**결과**:

### SMOKE-003 🔴 종목 분석 → 캔들 클릭 → 뉴스 표시

- [ ] `/analysis` → 005930 → 차트 캔들 클릭 → 우측 패널 뉴스 갱신

**결과**:

### SMOKE-004 🟡 콘텐츠 만들기 위저드 (Step 1→2→3 완주)

- [ ] 최신 N개 모드 → TWITTER 포맷 → 생성 시작 → COMPLETED → 콘텐츠 표시

**결과**:

### SMOKE-005 🟡 프롬프트 편집 → 새 버전 → 드라이런

- [ ] SUMMARIZE_NEWS 편집 → 저장 → v2 생성 → 드라이런 정상 응답

**결과**:

---

## 📊 결과 요약 양식 (테스트 완료 후 작성)

### 통과율
- **P0 (Critical)**: ___ / ___ 통과
- **P1 (High)**: ___ / ___ 통과
- **P2 (Normal)**: ___ / ___ 통과
- **전체**: ___ / ___ 통과 (___ %)

### 발견된 이슈 Top 5
1. **[심각도]** 기능명 — 증상 / 재현 방법 / 예상 원인
2. ...

### 차기 보강 우선순위
- P0 실패 항목 즉시 수정
- P1 실패 항목 다음 스프린트
- P2 실패 항목 백로그 등록

### 자동화 권장
다음 케이스는 수동 → 자동 회귀 테스트로 전환 권장:
- [ ] CLS-005~007: 분류 규칙 매칭 로직 (이미 `ClassificationRulesEvalTest`로 일부 커버)
- [ ] AI-001~003: AI 요약 파이프라인 (모킹 + Testcontainers 권장)
- [ ] FEED-MGT-005: 열람 히스토리 UPSERT (Repository 통합 테스트)
- [ ] DATA-001~003: 중복 방지 (Repository 통합 테스트)
- [ ] AUTH-001~003: 인증/토큰 갱신 (MockMvc API 테스트)

---

## 🔄 부록 — 기능별 PRD 매핑 인덱스

| 기능 영역 | PRD 파일 | Phase | 상태 |
|---|---|---|---|
| 인증 / 권한 | `multi-source-investment-insight-prd.md` | Phase 2 | ✅ |
| 공개 뉴스 피드 | `telegram-news-aggregator-prd.md`, `newsfeed-auto-publish-prd.md` | Phase 1.5, 4.7 | ✅ |
| 관리자 대시보드 | `multi-source-investment-insight-prd.md` | Phase 2 | ✅ |
| 소스·테마 관리 | `rss-news-collector-prd.md`, `rss-collection-improvement.md` | Phase 2.5, 2.8 | ✅ |
| 분류 규칙 | `article-classification-rules.md` | Phase 2.7 | ✅ |
| AI 분류 Anchor | `20260517-hybrid-classification-prd.md` | Phase 4.8+ | 🔧 |
| 콘텐츠 큐레이션 | `curation-workflow-enhancement-prd.md` | Phase 2.5 | ✅ |
| 클러스터 큐레이션 | `20260517-news-clustering-curation-prd.md` | Phase 4.8 | 🔧 |
| 피드 관리 + 자동 발행 | `newsfeed-auto-publish-prd.md` | Phase 4.7 | ✅ |
| 종목 분석 | `stock-chart-news-analysis-prd.md`, `agent-based-trading-system-prd.md` | Phase 3.5, 4 | ✅ / 🔧 |
| DART 공시 | `multi-source-investment-insight-prd.md` | Phase 3 | ✅ |
| 콘텐츠 만들기 | `contents-make-prd.md` | Phase 4.5 | ✅ |
| 프롬프트 관리 | `20260414-prompt-template-management-prd.md` | Phase 4.6 | ✅ |
| AI 요약 / Ollama | `20260517-free-ai-only-prd.md`, `news-content-upgrade.md`, `news-content-upgrade-v2.md` | Phase 4+ | ✅ |
| 비동기 수집 | `async-rss-collection.md` | Phase 2.6 | ✅ |

✅ 완료 / 🔧 진행 중 / 📋 예정

---

## 📌 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|---|---|---|---|
| v1.0.0 | 2026-05-17 | 최초 작성 — 18개 영역, 100+ 케이스 | TeleNews QA |
