# RSS 뉴스 수집기 — 검증 문서 (QA 체크리스트)

**문서 버전**: v1.1.0  
**작성일**: 2026-03-13  
**최종 수정일**: 2026-03-13  
**대상 PRD**: `rss-news-collector-prd.md` (v1.1.0)  
**빌드 상태**: ✅ 백엔드 컴파일 성공 / ✅ 프론트엔드 빌드 성공  
**실제 수집 테스트**: ✅ 20개 소스 → 791건 수집 성공 (2026-03-13)

---

## 1. 빌드 검증

| # | 검증 항목 | 명령어 | 기대 결과 | 결과 |
|---|----------|--------|-----------|------|
| B-01 | 백엔드 컴파일 | `./gradlew compileKotlin -x detekt -x ktlintCheck` | BUILD SUCCESSFUL | ✅ |
| B-02 | 프론트엔드 빌드 | `npx next build` | ✓ Compiled successfully | ✅ |
| B-03 | Flyway 마이그레이션 | 서버 기동 시 자동 실행 | V1 ~ V4 모두 성공 | ✅ |
| B-04 | 시드 데이터 확인 | `SELECT COUNT(*) FROM channels WHERE source_type='NEWS_OUTLET'` | 20건 | ✅ |
| B-05 | 테마 시드 확인 | `SELECT COUNT(*) FROM themes` | 12건 (V3에서 생성) | ✅ |

---

## 2. 백엔드 API 검증

### 2.1 RSS URL 검증 API (F-001)

| # | 테스트 케이스 | HTTP 요청 | 기대 결과 | 결과 |
|---|-------------|-----------|-----------|------|
| A-01 | 유효한 RSS URL 검증 | `POST /api/v1/channels/validate-rss` `{"url": "https://rss.donga.com/total.xml"}` | `valid: true`, `title` 존재, `sampleItems` ≥ 1 | 🔲 |
| A-02 | 유효한 Atom URL 검증 | `POST /api/v1/channels/validate-rss` `{"url": "https://techcrunch.com/feed/"}` | `valid: true`, Atom 형식 파싱 성공 | 🔲 |
| A-03 | 잘못된 URL 검증 | `POST /api/v1/channels/validate-rss` `{"url": "https://example.com"}` | `valid: false`, `errorMessage` 존재 | 🔲 |
| A-04 | 빈 URL 검증 | `POST /api/v1/channels/validate-rss` `{}` | 400 Bad Request 또는 `valid: false` | 🔲 |
| A-05 | 접속 불가 URL 검증 | `POST /api/v1/channels/validate-rss` `{"url": "http://invalid-domain-99.xyz/rss"}` | `valid: false`, 타임아웃/연결 오류 메시지 | 🔲 |

### 2.2 RSS 소스 등록 API (F-002)

| # | 테스트 케이스 | HTTP 요청 | 기대 결과 | 결과 |
|---|-------------|-----------|-----------|------|
| A-06 | RSS 소스 등록 | `POST /api/v1/channels/news-outlets` | 201 Created, `sourceType: NEWS_OUTLET` | 🔲 |
| A-07 | 중복 RSS URL 등록 | 이미 등록된 `rssUrl`로 재등록 시도 | 409 Conflict 또는 에러 메시지 | 🔲 |
| A-08 | sourceType=NEWS_OUTLET 필터 | `GET /api/v1/channels?sourceType=NEWS_OUTLET` | NEWS_OUTLET 타입만 반환 | 🔲 |
| A-09 | 전체 소스 목록 조회 | `GET /api/v1/channels` | TELEGRAM + NEWS_OUTLET 모두 반환 | 🔲 |
| A-10 | 소스 비활성화 | `PATCH /api/v1/channels/{id}/deactivate` | `status: INACTIVE` | 🔲 |
| A-11 | 소스 활성화 | `PATCH /api/v1/channels/{id}/activate` | `status: ACTIVE` | 🔲 |
| A-12 | 소스 삭제 | `DELETE /api/v1/channels/{id}` | 204 No Content | 🔲 |

### 2.3 테마 관리 API (F-004)

| # | 테스트 케이스 | HTTP 요청 | 기대 결과 | 결과 |
|---|-------------|-----------|-----------|------|
| A-13 | 전체 테마 조회 | `GET /api/v1/admin/themes` | 테마 목록 반환 (≥ 12건) | 🔲 |
| A-14 | 활성 테마만 조회 | `GET /api/v1/admin/themes?activeOnly=true` | `is_active=true`인 것만 반환 | 🔲 |
| A-15 | 테마 생성 | `POST /api/v1/admin/themes` `{"name": "신규 테마", "slug": "new-theme"}` | 201 Created | 🔲 |
| A-16 | 중복 테마명 생성 | 이미 존재하는 `name`으로 생성 시도 | 에러 (중복) | 🔲 |
| A-17 | 테마 수정 | `PUT /api/v1/admin/themes/{id}` | 수정 반영 확인 | 🔲 |
| A-18 | 테마 활성/비활성 토글 | `PATCH /api/v1/admin/themes/{id}/toggle` | `isActive` 반전 | 🔲 |
| A-19 | 테마 삭제 | `DELETE /api/v1/admin/themes/{id}` | 204 No Content | 🔲 |

### 2.4 소스-테마 매핑 API (F-005)

| # | 테스트 케이스 | HTTP 요청 | 기대 결과 | 결과 |
|---|-------------|-----------|-----------|------|
| A-20 | 소스에 매핑된 테마 조회 | `GET /api/v1/admin/themes/source/{sourceId}` | 매핑된 테마 목록 반환 | 🔲 |
| A-21 | 소스에 테마 할당 | `PUT /api/v1/admin/themes/source/{sourceId}` `{"themeIds": [1,2,3]}` | 200 OK, 매핑 교체 | 🔲 |
| A-22 | 빈 테마 할당 (매핑 제거) | `PUT /api/v1/admin/themes/source/{sourceId}` `{"themeIds": []}` | 기존 매핑 모두 제거 | 🔲 |

### 2.5 RSS 피드 수집 API (F-003)

| # | 테스트 케이스 | HTTP 요청 | 기대 결과 | 결과 |
|---|-------------|-----------|-----------|------|
| A-23 | 수동 RSS 전체 수집 | `POST /api/v1/admin/rss/collect` | `totalCollected ≥ 0`, `errors` 배열 | ✅ 791건 수집 |
| A-24 | 수집 후 아티클 생성 확인 | `GET /api/v1/admin/articles/by-status?status=DRAFT` | 수집된 아티클 존재 | ✅ draftCount=791 |
| A-25 | 중복 URL 스킵 확인 | 동일 소스 재수집 | `totalSkipped > 0` (이전에 수집된 URL 스킵) | ✅ 24건 중복 스킵 |

### 2.6 큐레이션 워크플로우 API

| # | 테스트 케이스 | HTTP 요청 | 기대 결과 | 결과 |
|---|-------------|-----------|-----------|------|
| A-26 | 큐레이션 통계 조회 | `GET /api/v1/admin/articles/stats` | `draft`, `reviewPending`, `published` 등 카운트 | 🔲 |
| A-27 | 큐레이션 대기 목록 | `GET /api/v1/admin/articles/curation` | 페이지네이션된 아티클 목록 | 🔲 |
| A-28 | 검토 시작 | `PATCH /api/v1/admin/articles/{id}/review` `{"reviewer": "admin"}` | `status: IN_REVIEW` | 🔲 |
| A-29 | 아티클 발행 | `PATCH /api/v1/admin/articles/{id}/publish` | `status: PUBLISHED`, `publishedAt` 설정 | 🔲 |
| A-30 | 아티클 반려 | `PATCH /api/v1/admin/articles/{id}/reject` `{"reason": "...", "reviewer": "admin"}` | `status: REJECTED` | 🔲 |
| A-31 | 아티클 보류 | `PATCH /api/v1/admin/articles/{id}/hold` `{"note": "추가 확인 필요"}` | `status: ON_HOLD` | 🔲 |
| A-32 | 일괄 발행 | `POST /api/v1/admin/articles/batch-publish` `{"articleIds": [1,2,3]}` | 모든 아티클 `PUBLISHED` | 🔲 |
| A-33 | 아티클 편집 | `PATCH /api/v1/admin/articles/{id}/edit` `{"title": "수정된 제목"}` | 제목 수정 반영 | 🔲 |
| A-34 | 편집자 노트 수정 | `PATCH /api/v1/admin/articles/{id}/note` `{"note": "메모"}` | `editorNote` 반영 | 🔲 |

---

## 3. 프론트엔드 UI 검증

### 3.1 관리자 대시보드 라우팅

| # | 검증 항목 | URL | 기대 결과 | 결과 |
|---|----------|-----|-----------|------|
| F-01 | 대시보드 홈 | `/dashboard` | 대시보드 레이아웃 정상 표시 | 🔲 |
| F-02 | 소스·테마 관리 (통합) | `/dashboard/channels` | 5개 탭(소스목록/텔레그램/RSS/테마관리/소스-테마매핑) | 🔲 |
| F-03 | 테마 관리 리다이렉트 | `/dashboard/themes` | `/dashboard/channels`로 리다이렉트 | 🔲 |
| F-04 | 큐레이션 | `/dashboard/curation` | 큐레이션 대기열 + 소스명 배지 표시 | 🔲 |
| F-05 | Sidebar 네비게이션 | 사이드바 클릭 | "소스·테마 관리" + "뉴스 큐레이션" 2개 메뉴 | 🔲 |

### 3.2 RSS 소스 등록 UI

| # | 검증 항목 | 액션 | 기대 결과 | 결과 |
|---|----------|------|-----------|------|
| F-06 | RSS 소스 추가 다이얼로그 | "RSS 소스 추가" 버튼 클릭 | `AddRssSourceDialog` 표시 | 🔲 |
| F-07 | RSS URL 입력 + 검증 | URL 입력 후 "검증" 클릭 | 검증 결과 미리보기 (피드 제목, 기사 수, 샘플 3건) | 🔲 |
| F-08 | 유효한 URL 검증 성공 시 | 검증 성공 후 | 등록 버튼 활성화, 소스명 자동 채움 | 🔲 |
| F-09 | 잘못된 URL 검증 | 비 RSS URL 검증 시도 | 에러 메시지 표시, 등록 버튼 비활성 | 🔲 |
| F-10 | 소스 등록 완료 | 폼 작성 후 등록 | 채널 목록에 새 소스 표시 | 🔲 |

### 3.3 채널/소스 관리 테이블

| # | 검증 항목 | 액션 | 기대 결과 | 결과 |
|---|----------|------|-----------|------|
| F-11 | sourceType 탭 필터 | "전체/텔레그램/신문사" 탭 전환 | 해당 타입만 필터링 | 🔲 |
| F-12 | 소스 아이콘 구분 | 소스 목록 확인 | 텔레그램/RSS 아이콘 구분 표시 | 🔲 |
| F-13 | 테마 뱃지 표시 | 소스 행 확인 | 매핑된 테마 뱃지 표시 | 🔲 |
| F-14 | 소스 활성/비활성 | 상태 토글 버튼 | 상태 즉시 변경 반영 | 🔲 |

### 3.4 테마 관리 UI

| # | 검증 항목 | 액션 | 기대 결과 | 결과 |
|---|----------|------|-----------|------|
| F-15 | 테마 목록 표시 | 페이지 접속 | 모든 테마 카드/리스트 표시 | 🔲 |
| F-16 | 테마 생성 다이얼로그 | "새 테마" 버튼 클릭 | 생성 폼 표시 (이름, slug, 설명, 색상, 아이콘) | 🔲 |
| F-17 | 테마 수정 | 편집 버튼 클릭 | 기존 정보 로드 + 수정 가능 | 🔲 |
| F-18 | 테마 활성/비활성 토글 | 토글 클릭 | `isActive` 변경 반영 | 🔲 |
| F-19 | 테마 삭제 | 삭제 버튼 → 확인 | 테마 제거 + 목록 새로고침 | 🔲 |
| F-20 | 소스-테마 할당 | 할당 다이얼로그 | 체크박스로 테마 선택 → 저장 | 🔲 |
| F-21 | 테마별 소스 목록 | 테마 클릭 | 해당 테마에 매핑된 소스 표시 | 🔲 |

### 3.5 큐레이션 UI

| # | 검증 항목 | 액션 | 기대 결과 | 결과 |
|---|----------|------|-----------|------|
| F-22 | 통계 카드 표시 | 큐레이션 페이지 접속 | 상태별 아티클 카운트 카드 표시 | 🔲 |
| F-23 | 아티클 카드 목록 | 큐레이션 페이지 접속 | 대기 중 아티클 카드 목록 표시 | 🔲 |
| F-24 | 발행 버튼 | 카드의 "발행" 클릭 | 아티클 상태 PUBLISHED로 변경 | 🔲 |
| F-25 | 반려 버튼 | 카드의 "반려" 클릭 | 사유 입력 → 상태 REJECTED | 🔲 |

---

## 4. DB 스키마 검증

| # | 검증 항목 | SQL | 기대 결과 | 결과 |
|---|----------|-----|-----------|------|
| D-01 | channels 테이블 확장 컬럼 | `DESCRIBE channels` | `source_type`, `rss_url`, `website_url`, `logo_url`, `reliability_score` 존재 | 🔲 |
| D-02 | articles 테이블 확장 컬럼 | `DESCRIBE articles` | `source_type`, `original_url`, `author`, `thumbnail_url`, `reviewed_by`, `reviewed_at`, `reject_reason`, `editor_note` 존재 | 🔲 |
| D-03 | themes 테이블 생성 | `DESCRIBE themes` | `id`, `name`, `slug`, `description`, `color`, `icon`, `display_order`, `is_active` | 🔲 |
| D-04 | source_themes 테이블 생성 | `DESCRIBE source_themes` | `source_id` FK → channels, `theme_id` FK → themes | 🔲 |
| D-05 | article_themes 테이블 생성 | `DESCRIBE article_themes` | `article_id` FK → articles, `theme_id` FK → themes | 🔲 |
| D-06 | stocks 테이블 생성 | `DESCRIBE stocks` | `code`, `name`, `market`, `sector`, `is_active` | 🔲 |
| D-07 | article_stock_tags 테이블 생성 | `DESCRIBE article_stock_tags` | `article_id` FK, `stock_id` FK, `relevance`, `tagged_by` | 🔲 |
| D-08 | 시드 데이터 — 한국 언론사 | `SELECT name FROM channels WHERE source_type='NEWS_OUTLET' AND rss_url LIKE '%kr%'` | 12건 (연합뉴스~SBS) | 🔲 |
| D-09 | 시드 데이터 — 해외 언론사 | `SELECT name FROM channels WHERE source_type='NEWS_OUTLET' AND rss_url NOT LIKE '%kr%'` | 8건 (CNBC~Reuters) | 🔲 |
| D-10 | 시드 데이터 — 소스-테마 매핑 | `SELECT COUNT(*) FROM source_themes` | 매핑 관계 존재 (≥ 20건) | 🔲 |

---

## 5. 스케줄러 / 자동 수집 검증

| # | 검증 항목 | 방법 | 기대 결과 | 결과 |
|---|----------|------|-----------|------|
| S-01 | RSS 수집 스케줄러 기동 | 서버 로그 확인 | `scheduleRssCollection` 10분 간격 실행 로그 | ✅ 서버 기동 20초 후 자동 실행 확인 |
| S-02 | 텔레그램 스크래핑 스케줄러 | 서버 로그 확인 | `scheduleScraping` 5분 간격 실행 로그 | 🔲 |
| S-03 | AI 처리 스케줄러 | 서버 로그 확인 | `scheduleProcessing` 2분 간격 실행 로그 | 🔲 |
| S-04 | RSS 수집 후 아티클 저장 | RSS 수집 후 DB 확인 | `articles` 테이블에 `source_type='NEWS_OUTLET'` 기사 존재 | ✅ 791건 저장 확인 |
| S-05 | 중복 수집 방지 | 동일 피드 재수집 | `original_url` 기반 중복 스킵 확인 | ✅ 2차 수집 시 중복 스킵 정상 |
| S-06 | needsScraping 로직 | 수집 간격 미만일 때 | 해당 소스 스킵 (수집하지 않음) | 🔲 |

---

## 6. 에러 처리 검증

| # | 검증 항목 | 상황 | 기대 결과 | 결과 |
|---|----------|------|-----------|------|
| E-01 | 존재하지 않는 채널 조회 | `GET /api/v1/channels/99999` | 404 Not Found | 🔲 |
| E-02 | 존재하지 않는 테마 조회 | `GET /api/v1/admin/themes/99999` | 404 Not Found | 🔲 |
| E-03 | 잘못된 상태 전이 | DRAFT → PUBLISH (요약 안된 아티클) | 400 Bad Request, 에러 메시지 | 🔲 |
| E-04 | 이미 발행된 아티클 재발행 | PUBLISHED 아티클 publish | 에러 (ArticleAlreadyPublished) | 🔲 |
| E-05 | RSS 소스 수집 실패 시 | 잘못된 URL 소스 수집 | 에러 로그 기록, 다른 소스 수집 계속 | ✅ 5개 실패해도 나머지 15개 정상 수집 |
| E-06 | 테마 중복 생성 | 동일 이름 테마 생성 | ThemeAlreadyExists 에러 | 🔲 |

---

## 7. 통합 시나리오 검증

### 시나리오 1: RSS 소스 등록 → 수집 → 큐레이션 → 발행 (전체 플로우)

| 단계 | 액션 | 기대 결과 | 결과 |
|------|------|-----------|------|
| 1 | 관리자 대시보드 접속 (`/dashboard/channels`) | 채널 관리 페이지 표시 | 🔲 |
| 2 | "RSS 소스 추가" → URL 입력 → 검증 | 피드 미리보기 표시 | 🔲 |
| 3 | 소스 등록 | 채널 목록에 새 소스 추가 | 🔲 |
| 4 | 테마 관리 → 소스에 테마 할당 | 소스-테마 매핑 완료 | 🔲 |
| 5 | 수동 RSS 수집 (`POST /api/v1/admin/rss/collect`) | 아티클 수집 완료 | 🔲 |
| 6 | 큐레이션 페이지 → 통계 확인 | DRAFT 카운트 증가 | 🔲 |
| 7 | 아티클 검토 시작 → 발행 | 상태 PUBLISHED, `publishedAt` 설정 | 🔲 |
| 8 | 뉴스피드에서 발행 아티클 확인 | 발행된 뉴스 표시 | 🔲 |

### 시나리오 2: 테마 관리 전체 플로우

| 단계 | 액션 | 기대 결과 | 결과 |
|------|------|-----------|------|
| 1 | 테마 관리 페이지 접속 | 기존 12개 테마 표시 | 🔲 |
| 2 | 새 테마 생성 ("ESG") | 목록에 추가 | 🔲 |
| 3 | 소스에 "ESG" 테마 할당 | 소스 상세에서 테마 뱃지 표시 | 🔲 |
| 4 | 테마 비활성화 | `isActive: false`, 필터에서 제외 | 🔲 |
| 5 | 테마 삭제 | 목록에서 제거, 매핑도 삭제 | 🔲 |

---

## 8. 등록된 RSS 소스 유효성 검증

> 아래는 Flyway V4 시드에 등록된 RSS URL의 실제 접속 가능 여부 검증입니다.
> 서버 기동 후 `POST /api/v1/channels/validate-rss`로 각각 검증합니다.

### 8.1 한국 언론사 RSS

| # | 언론사 | RSS URL | 유효? | 결과 |
|---|--------|---------|-------|------|
| R-01 | 연합뉴스 | `https://www.yna.co.kr/rss/news.xml` | ✅ | 정상 수집 |
| R-02 | 연합뉴스 경제 | `https://www.yna.co.kr/rss/economy.xml` | ✅ | 정상 수집 |
| R-03 | 한국경제 | `https://www.hankyung.com/feed/all-news` | ✅ | 정상 수집 |
| R-04 | 매일경제 | `https://www.mk.co.kr/rss/30000001/` | ✅ | 정상 수집 |
| R-05 | 조선일보 | `https://www.chosun.com/arc/outboundfeeds/rss/?outputType=xml` | ✅ | 정상 수집 |
| R-06 | 중앙일보 | `https://rss.joins.com/joins_news_list.xml` | ❌ | HTML 파싱 에러 (meta 태그 이슈) → 비활성화 |
| R-07 | 동아일보 | `https://rss.donga.com/total.xml` | ✅ | 정상 수집 |
| R-08 | 경향신문 | `https://www.khan.co.kr/rss/rssdata/total_news.xml` | ✅ | 정상 수집 |
| R-09 | 전자신문 | `https://rss.etnews.com/Section901.xml` | ✅ | 정상 수집 |
| R-10 | 이데일리 | `https://www.edaily.co.kr/rss/all.xml` | ❌ | HTML 파싱 에러 (async 속성 이슈) → 비활성화 |
| R-11 | 서울경제 | `https://www.sedaily.com/RSS/CM.xml` | ❌ | HTTP 404 → 비활성화 |
| R-12 | SBS 뉴스 | `https://news.sbs.co.kr/news/SSection.do?plink=RSSREADER` | ❌ | HTTP 404 → 비활성화 |

### 8.2 해외 언론사 RSS

| # | 언론사 | RSS URL | 유효? | 결과 |
|---|--------|---------|-------|------|
| R-13 | CNBC | `https://www.cnbc.com/id/100003114/device/rss/rss.html` | ✅ | 정상 수집 |
| R-14 | BBC News | `http://feeds.bbci.co.uk/news/rss.xml` | ✅ | 정상 수집 |
| R-15 | BBC Business | `http://feeds.bbci.co.uk/news/business/rss.xml` | ✅ | 정상 수집 |
| R-16 | CNN | `http://rss.cnn.com/rss/edition.rss` | ✅ | 정상 수집 |
| R-17 | NYT Business | `https://rss.nytimes.com/services/xml/rss/nyt/Business.xml` | ✅ | 정상 수집 |
| R-18 | TechCrunch | `https://techcrunch.com/feed/` | ✅ | 정상 수집 (Atom 형식) |
| R-19 | The Verge | `https://www.theverge.com/rss/index.xml` | ✅ | 정상 수집 (Atom 형식, 10건) |
| R-20 | Reuters Business | `https://www.reutersagency.com/feed/?best-topics=business-finance` | ❌ | HTTP 404 → 비활성화 |

---

## 9. 검증 실행 방법

### 9.1 사전 준비

```bash
# 1. Docker (MySQL) 기동
cd /Users/junyongsub/snu_eng_study_grade1
docker-compose up -d

# 2. 백엔드 서버 기동
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
cd backend
./gradlew bootRun -x detekt -x ktlintCheck

# 3. 프론트엔드 개발 서버 기동
cd frontend
npm run dev
```

### 9.2 API 검증 도구

```bash
# Swagger UI (권장)
open http://localhost:8080/swagger-ui/index.html

# curl 예시 — RSS URL 검증
curl -X POST http://localhost:8080/api/v1/channels/validate-rss \
  -H "Content-Type: application/json" \
  -d '{"url": "https://rss.donga.com/total.xml"}'

# curl 예시 — 수동 RSS 전체 수집
curl -X POST http://localhost:8080/api/v1/admin/rss/collect

# curl 예시 — 큐레이션 통계
curl http://localhost:8080/api/v1/admin/articles/stats
```

### 9.3 프론트엔드 검증

```bash
# 관리자 대시보드
open http://localhost:3000/dashboard

# 채널/소스 관리
open http://localhost:3000/dashboard/channels

# 테마 관리
open http://localhost:3000/dashboard/themes

# 큐레이션
open http://localhost:3000/dashboard/curation
```

---

## 10. 알려진 제한사항 / 미구현

| 항목 | 설명 | 우선순위 |
|------|------|----------|
| RSS 소스 헬스체크 | 3회 연속 실패 시 자동 비활성화 | 중 |
| 테마별 뉴스피드 필터링 | 사용자 뉴스피드에서 테마 필터 | 높음 (M5) |
| 종목별 뉴스 필터링 | 주식 종목 기반 뉴스 필터 | 높음 (M6) |
| RSS 수집 병렬화 | 현재 순차 수집 → 병렬 수집 전환 | 낮음 |
| 피드 용량 제한 | 10MB 초과 응답 체크 미구현 | 낮음 |
| AI 자동 테마 분류 | 수집된 기사 → AI가 자동 테마 할당 | 중 |

---

## 변경 이력

| 버전 | 날짜 | 변경 내용 |
|------|------|-----------|
| v1.0.0 | 2026-03-13 | 최초 작성: 빌드/API/UI/DB/스케줄러/에러/통합 시나리오 체크리스트 |
| v1.1.0 | 2026-03-13 | 실제 수집 테스트 결과 반영 (791건), RSS 소스 유효성 검증 완료, UI 통합 메뉴 반영, 오류 소스 비활성화 |
