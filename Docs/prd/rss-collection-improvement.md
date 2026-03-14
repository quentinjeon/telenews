# RSS 수집 로직 개선 — PRD

**버전**: v1.0.0  
**작성일**: 2026-03-14  
**상태**: Draft  
**선행 PRD**: [비동기 RSS 수집](async-rss-collection.md)

---

## 1. Problem — 현재 문제 분석

### 1.1 "0건 수집" 문제 (핵심)

관리자가 "📥 수집하기" 버튼을 누르면 **"0건 수집, 0건 중복 스킵"**이 즉시 표시되는 현상이 반복 발생한다.

#### 근본 원인: `needsScraping()` 필터

수동 수집과 자동 스케줄러가 **동일한 수집 간격 체크 로직**을 공유한다:

```kotlin
// Channel.kt — needsScraping()
fun needsScraping(): Boolean {
    if (status != ChannelStatus.ACTIVE) return false
    val lastScraped = lastScrapedAt ?: return true
    return Instant.now().epochSecond - lastScraped.epochSecond >= scrapeIntervalSeconds
}
```

```kotlin
// CollectRssFeedsUseCase.kt — 수집 시작
val rssSources = channelRepository.findActiveBySourceType(SourceType.NEWS_OUTLET)
    .filter { it.needsScraping() }  // ← 이 필터가 수동 수집도 적용됨!
```

#### 발생 시나리오

```
시나리오 1: 서버 시작 직후
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
T+0s    : 백엔드 서버 시작
T+20s   : 스케줄러 자동 수집 트리거 (initialDelay=20s)
          → 15개 활성 소스 전부 수집 → lastScrapedAt 갱신
T+30s   : 관리자 "수집하기" 클릭
          → needsScraping() 체크 → 모든 소스가 10초 전에 수집됨
          → 0개 소스 대상 → "0건 수집" 즉시 표시

시나리오 2: 수동 수집 연속 클릭
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
T+0     : 관리자 "수집하기" 클릭 → 15개 소스 수집 (28건 신규)
T+30s   : 관리자 다시 "수집하기" 클릭
          → needsScraping() 체크 → 모든 소스 < 600초 전 수집
          → "0건 수집"

시나리오 3: 스케줄러와 수동 수집 타이밍 충돌
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
T+0     : 스케줄러 자동 수집 (6개 소스만 주기 경과)
          → 6개 수집, 9개 skip
T+3분   : 관리자 "수집하기" 클릭
          → 9개 소스는 아직 주기 미경과 → skip
          → 6개 소스도 3분 전에 수집됨 → skip
          → "0건 수집"
```

### 1.2 스케줄러 간격 불일치

| 설정 | 값 | 의미 |
|------|-----|------|
| `scheduleRssCollection` fixedDelay | 43,200,000 ms | **12시간**마다 자동 수집 |
| 소스별 `scrapeIntervalSeconds` | 600초 (10분) ~ 900초 (15분) | 소스별 수집 주기 |

스케줄러는 12시간마다 실행되지만, 소스별 수집 주기는 10~15분이다.  
→ 스케줄러가 실행될 때는 항상 모든 소스가 주기를 초과한 상태  
→ **소스별 수집 주기 설정이 사실상 무의미** (12시간 간격이 지배적)  
→ 서버 시작 직후 `initialDelay=20s`에 의한 첫 수집이 가장 중요한 수집 시점

### 1.3 비활성 소스 5개 방치

| ID | 소스 | 상태 | RSS URL | HTTP 상태 |
|----|------|------|---------|-----------|
| 6 | 중앙일보 | INACTIVE | `rss.joins.com/joins_news_list.xml` | 200 ✅ |
| 10 | 이데일리 | INACTIVE | `edaily.co.kr/rss/all.xml` | 200 ✅ |
| 11 | 서울경제 | INACTIVE | `sedaily.com/RSS/CM.xml` | 404 ❌ |
| 12 | SBS 뉴스 | INACTIVE | `news.sbs.co.kr/...RSSREADER` | 404 ❌ |
| 20 | Reuters Business | INACTIVE | `reutersagency.com/feed/...` | 404 ❌ |

- 중앙일보, 이데일리: RSS 정상 작동 → **활성화 가능**
- 서울경제, SBS 뉴스, Reuters: RSS URL 404 → **URL 교체 또는 삭제 필요**

### 1.4 중복 기사 문제

현재 중복 체크는 `originalUrl` 기반이다:

```kotlin
if (articleRepository.existsByOriginalUrl(item.link)) {
    skipped++
    continue
}
```

실측 결과:
- 첫 수집: 15개 소스, 28건 신규, 307건 중복 → **중복률 91.6%**
- 재수집: RSS 피드 내용이 동일하므로 100% 중복

이는 정상 동작이지만, 관리자에게 **"중복 건수도 0건"**으로 표시될 때가 문제다.  
(소스가 `needsScraping()` 필터에 의해 아예 처리되지 않으면 중복 체크 자체가 발생하지 않음)

### 1.5 수집 결과 표시의 문제

현재 수집 결과 토스트:
```
✅ RSS 수집 완료: 0건 수집, 0건 중복 스킵
```

문제점:
1. **왜 0건인지 이유를 알 수 없음** — 소스가 없는지, 중복인지, 에러인지
2. **처리된 소스 수가 표시되지 않음** — 15개 중 몇 개가 실행됐는지 모름
3. **"0건 수집"이 즉시 나오고 "수집 중"이 뒤에 나오는 토스트 순서 문제** (별도 수정 완료)

---

## 2. User — 대상 사용자

- **관리자 (Admin)**: 뉴스 큐레이션 담당자
  - 대시보드에서 RSS 수집을 수동으로 트리거
  - 수집 결과를 확인하고 새 기사를 큐레이션
  - 수집 상태와 오류를 모니터링

---

## 3. Goal — 개선 목표

### 3.1 수동 수집 시 `needsScraping()` 무시

관리자가 "수집하기"를 클릭하면 **수집 간격과 무관하게 모든 활성 소스**에서 즉시 수집을 실행한다.

### 3.2 스케줄러 간격 현실화

자동 스케줄러 실행 간격을 소스별 `scrapeIntervalSeconds`와 정렬하여 **실질적인 자동 수집 주기**를 제공한다.

### 3.3 수집 결과 상세 표시

수집 결과에 다음 정보를 포함하여 관리자가 상황을 파악할 수 있게 한다:
- 처리된 소스 수 / 전체 활성 소스 수
- 건너뛴 소스 수 (수집 간격 미경과)
- 신규 수집 건수
- 중복 건수
- 오류 건수 및 오류 상세

### 3.4 비활성 소스 정리

- RSS URL이 정상인 소스 → 활성화
- RSS URL이 404인 소스 → URL 갱신 또는 비활성 유지 (관리자 알림)

---

## 4. Functional Requirements — 기능 요구사항

### FR-01: 수동 수집 시 전체 소스 강제 수집

- `CollectRssFeedsUseCase`에 `forceCollect` 파라미터 추가
- 수동 수집(`POST /api/v1/admin/rss/collect`) 호출 시 `forceCollect=true`
- 자동 스케줄러 호출 시 `forceCollect=false` (기존 `needsScraping()` 체크 유지)
- `forceCollect=true`이면 활성 소스 전체를 대상으로 수집 (수집 간격 무시)
- 중복 기사는 `originalUrl` 기반으로 여전히 건너뜀 (신규 기사만 저장)

### FR-02: 수집 결과 상세 응답

`CollectionResult` 데이터 클래스 확장:

```
CollectionResult:
  totalActiveSources: Int        # 전체 활성 소스 수
  sourcesProcessed: Int          # 실제 수집 실행한 소스 수
  sourcesSkipped: Int            # needsScraping() 미충족으로 건너뛴 소스 수
  totalCollected: Int            # 신규 수집 기사 수
  totalSkipped: Int              # 중복 건너뛴 기사 수
  errors: List<String>           # 오류 상세
  isForceCollect: Boolean        # 강제 수집 여부
```

### FR-03: 스케줄러 간격 현실화

- 스케줄러 기본 간격: `43,200,000ms (12시간)` → **`600,000ms (10분)`**으로 변경
- 소스별 `scrapeIntervalSeconds` 값에 의해 자동으로 수집 대상 선별
- 서버 시작 시 `initialDelay=30000` (30초) 유지

### FR-04: 프론트엔드 수집 결과 상세 표시

토스트 메시지 개선:

```
# 성공 (신규 기사 있음)
✅ RSS 수집 완료
15개 소스 처리, 28건 신규 수집, 307건 중복

# 성공 (신규 기사 없음)
✅ RSS 수집 완료
15개 소스 처리, 신규 기사 없음 (307건 중복)

# 부분 성공 (일부 오류)
⚠️ RSS 수집 완료 (오류 2건)
13개 소스 처리, 5건 수집, 2개 소스 오류

# 이전 방식 — 0건 수집 (이제 발생하지 않음)
# ✅ RSS 수집 완료: 0건 수집, 0건 중복 스킵  ← 제거
```

### FR-05: 비활성 소스 헬스체크

- 관리자 대시보드에서 **비활성 소스 목록** 표시
- 각 소스의 RSS URL 접근 가능 여부 (HTTP 상태 코드) 표시
- 관리자가 비활성 소스를 활성화/URL 수정/삭제할 수 있는 액션 제공

---

## 5. Non-Functional Requirements — 비기능 요구사항

| 항목 | 요구사항 |
|------|----------|
| 성능 | 수동 수집 시 전체 15개 소스를 2분 이내에 완료 |
| 안정성 | 단일 소스 실패가 전체 수집을 중단시키지 않음 (기존 유지) |
| 동시성 | 수동 수집과 자동 수집이 동시에 실행되지 않음 (기존 CAS 로직 유지) |
| 확장성 | 소스가 50개로 늘어나도 10분 이내 완료 |
| 모니터링 | 수집 로그에 소스별 소요 시간, 에러 상세 기록 |

---

## 6. Data Flow — 수집 흐름 (개선 후)

```
┌─────────────────────────────────────────────────────────────────┐
│  관리자 클릭: "수집하기"                                          │
│  POST /api/v1/admin/rss/collect?force=true                      │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│  RssCollectionJobService.startCollection(forceCollect=true)     │
│  - CAS: IDLE/COMPLETED/FAILED → RUNNING                        │
│  - 이미 RUNNING → 409 Conflict                                  │
└────────────────────────┬────────────────────────────────────────┘
                         │ @Async
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│  CollectRssFeedsUseCase.collectFromAllActiveSourcesWithProgress │
│                                                                 │
│  if (forceCollect)                                              │
│    → 전체 활성 소스 (needsScraping 체크 스킵)                      │
│  else                                                           │
│    → needsScraping() == true인 소스만                             │
│                                                                 │
│  각 소스별:                                                      │
│    1. RSS HTTP GET (timeout 30s)                                │
│    2. XML 파싱 (RSS 2.0 / Atom)                                 │
│    3. 기사별 중복 체크 (originalUrl)                               │
│    4. 신규 기사 저장 (DRAFT)                                      │
│    5. 분류 규칙 적용 (classifyArticleByRules)                     │
│    6. lastScrapedAt 갱신                                         │
│    7. 진행 상황 콜백 → Job 상태 업데이트                            │
│                                                                 │
│  결과: CollectionResult (상세)                                    │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│  프론트엔드 폴링: GET /api/v1/admin/rss/collect/status          │
│  - RUNNING: 스피너 토스트 유지 (진행 상황 표시)                    │
│  - COMPLETED: 상세 결과 토스트                                    │
│  - FAILED: 에러 토스트                                           │
└─────────────────────────────────────────────────────────────────┘
```

---

## 7. Implementation Guide — 구현 가이드

### 7.1 백엔드 변경

#### 7.1.1 `CollectRssFeedsUseCase` 수정

```kotlin
// forceCollect 파라미터 추가
fun collectFromAllActiveSourcesWithProgress(
    onProgress: ((RssCollectionProgress) -> Unit)?,
    forceCollect: Boolean = false,  // 추가
): CollectionResult {
    val allActiveSources = channelRepository.findActiveBySourceType(SourceType.NEWS_OUTLET)
    val rssSources = if (forceCollect) {
        allActiveSources  // 수동 수집: 전체 활성 소스
    } else {
        allActiveSources.filter { it.needsScraping() }  // 자동 수집: 주기 체크
    }
    val skippedSources = allActiveSources.size - rssSources.size
    // ...
}
```

#### 7.1.2 `RssCollectionJobService` 수정

```kotlin
fun startCollection(forceCollect: Boolean = false): String? {
    // ... 기존 CAS 로직 ...
    asyncExecutor.executeCollectionAsync(jobId, currentJob, forceCollect)
    return jobId
}
```

#### 7.1.3 `RssCollectionAsyncExecutor` 수정

```kotlin
@Async("rssCollectionExecutor")
fun executeCollectionAsync(
    jobId: String,
    currentJob: AtomicReference<RssCollectionJob>,
    forceCollect: Boolean,
) {
    val result = collectRssFeedsUseCase.collectFromAllActiveSourcesWithProgress(
        { progress -> /* ... */ },
        forceCollect,
    )
    // ...
}
```

#### 7.1.4 `AdminRssController` 수정

```kotlin
@PostMapping("/collect")
fun triggerCollection(
    @RequestParam(defaultValue = "true") force: Boolean,
): ResponseEntity<ApiResponse<RssCollectionJob>> {
    val jobId = rssCollectionJobService.startCollection(forceCollect = force)
    // ...
}
```

#### 7.1.5 `ScrapingScheduler` 수정

```kotlin
@Scheduled(fixedDelayString = "\${rss.collection.interval-ms:600000}", initialDelay = 30000)
fun scheduleRssCollection() {
    rssCollectionJobService.startCollection(forceCollect = false)
    // ...
}
```

#### 7.1.6 `CollectionResult` 확장

```kotlin
data class CollectionResult(
    val totalActiveSources: Int,    // 추가
    val sourcesProcessed: Int,
    val sourcesSkipped: Int,        // 추가
    val totalCollected: Int,
    val totalSkipped: Int,
    val errors: List<String>,
    val isForceCollect: Boolean,    // 추가
)
```

### 7.2 프론트엔드 변경

#### 7.2.1 `useCuration.ts` — 토스트 메시지 개선

```typescript
// 수집 결과에 따라 토스트 메시지 분기
const result = job.result;
if (result.totalCollected > 0) {
  toast.success(`RSS 수집 완료`, {
    description: `${result.sourcesProcessed}개 소스 처리, ${result.totalCollected}건 신규, ${result.totalSkipped}건 중복`,
    id: toastId,
  });
} else if (result.sourcesProcessed > 0) {
  toast.success(`RSS 수집 완료 (신규 없음)`, {
    description: `${result.sourcesProcessed}개 소스 처리, ${result.totalSkipped}건 중복`,
    id: toastId,
  });
} else {
  toast.info(`수집 대상 소스 없음`, {
    description: `모든 소스가 최근 수집됨 (다음 수집까지 대기)`,
    id: toastId,
  });
}
```

#### 7.2.2 `curationApi.ts` — force 파라미터 전달

```typescript
collectRss: () =>
  apiClient.post('/api/v1/admin/rss/collect?force=true'),
```

---

## 8. Current State — 현재 상태 (실측 데이터)

### 8.1 소스 현황 (2026-03-14)

| 구분 | 소스 수 | 수집 간격 | 수집된 기사 수 |
|------|---------|----------|-------------|
| 활성 한국 | 7개 | 600~900초 | 2,260건 |
| 활성 해외 | 8개 | 600~900초 | 395건 |
| 비활성 | 5개 | — | 0건 |
| **합계** | **20개** | — | **2,655건** |

### 8.2 활성 소스 상세

| ID | 소스 | 수집 간격 | 누적 기사 수 |
|----|------|----------|------------|
| 5 | 조선일보 | 900초 (15분) | 737건 |
| 1 | 연합뉴스 | 600초 (10분) | 576건 |
| 7 | 동아일보 | 900초 (15분) | 231건 |
| 3 | 한국경제 | 600초 (10분) | 212건 |
| 4 | 매일경제 | 600초 (10분) | 192건 |
| 8 | 경향신문 | 900초 (15분) | 142건 |
| 2 | 연합뉴스 경제 | 600초 (10분) | 119건 |
| 14 | BBC News | 900초 (15분) | 100건 |
| 17 | NYT Business | 900초 (15분) | 71건 |
| 13 | CNBC | 600초 (10분) | 66건 |
| 9 | 전자신문 | 600초 (10분) | 51건 |
| 15 | BBC Business | 600초 (10분) | 51건 |
| 16 | CNN | 900초 (15분) | 50건 |
| 18 | TechCrunch | 600초 (10분) | 35건 |
| 19 | The Verge | 600초 (10분) | 22건 |

### 8.3 스케줄러 실행 이력

| 시각 | 이벤트 | 처리 소스 | 결과 |
|------|--------|----------|------|
| 14:36:15 | 자동 스케줄러 (서버 시작 20초 후) | 15개 | 2건 신규, 473건 중복 |
| 14:41:17 | 수동 "수집하기" 클릭 | 6개 | 28건 신규, 307건 중복 |
| 14:41:35 | 수동 "수집하기" 재클릭 (18초 후) | **0개** | **0건 수집** ← 문제 |

### 8.4 "0건 수집" 재현 증거

```json
// 두 번째 수동 수집 결과 (18초 후 재클릭)
{
  "status": "COMPLETED",
  "startedAt": "2026-03-14T05:41:35.064Z",
  "completedAt": "2026-03-14T05:41:35.072Z",  // 8ms만에 완료!
  "progress": {
    "totalSources": 0,
    "processedSources": 0
  },
  "result": {
    "sourcesProcessed": 0,
    "totalCollected": 0,
    "totalSkipped": 0,
    "errors": []
  }
}
```

→ `needsScraping()` 필터에 의해 **모든 소스가 건너뛰어져** Job이 8ms 만에 완료됨

---

## 9. Success Criteria — 성공 기준

| 기준 | 현재 | 개선 후 |
|------|------|---------|
| 수동 수집 시 처리 소스 수 | 0~6개 (타이밍 의존) | 항상 15개 (전체 활성 소스) |
| 수동 수집 결과 표시 | "0건 수집" (이유 불명) | "15개 소스 처리, N건 신규, M건 중복" |
| 자동 수집 주기 | 12시간 (실질적으로 1일 1~2회) | 10분마다 체크 (주기 경과 소스만 수집) |
| 비활성 소스 상태 | 방치 | RSS URL 헬스체크 + 관리자 알림 |

---

## 10. Risk & Mitigation — 위험 요소

| 위험 | 영향 | 완화 방안 |
|------|------|----------|
| 수동 강제 수집 시 모든 기사가 중복 | 불필요한 DB 조회 (성능) | 이미 `existsByOriginalUrl` 체크로 중복 방지됨. 성능 영향 미미 |
| 10분 자동 스케줄러가 서버 부하 | CPU/메모리 증가 | `needsScraping()` 체크로 실제 수집은 주기 경과 소스만. 대부분 즉시 완료 |
| 강제 수집 남발 | RSS 소스 차단 (rate limiting) | UI에 쿨다운 표시 (마지막 수집 N분 전), 최소 간격 30초 제한 |
| 소스별 HTTP 타임아웃 | 전체 수집 지연 | 기존 30초 타임아웃 + 에러 격리 (소스별 try-catch) 유지 |

---

## 11. Timeline — 구현 일정

| 단계 | 작업 | 예상 시간 |
|------|------|----------|
| 1 | 백엔드 `forceCollect` 파라미터 추가 (4개 파일) | 30분 |
| 2 | `CollectionResult` 확장 + 상세 응답 | 15분 |
| 3 | 스케줄러 간격 변경 (12시간 → 10분) | 5분 |
| 4 | 프론트엔드 토스트 메시지 개선 | 15분 |
| 5 | 비활성 소스 정리 (중앙일보, 이데일리 활성화) | 10분 |
| 6 | 테스트 + 검증 | 30분 |
| **합계** | | **~1시간 45분** |

---

## 12. Appendix — 부록

### A. 전체 수집 호출 경로

```
Frontend
├── CurationQueue.tsx → "📥 수집하기" 버튼
│   └── useCollectRss() → curationApi.collectRss()
│       └── POST /api/v1/admin/rss/collect
│
Backend
├── AdminRssController.triggerCollection()
│   └── RssCollectionJobService.startCollection()
│       ├── CAS: currentJob IDLE → RUNNING
│       └── RssCollectionAsyncExecutor.executeCollectionAsync() [@Async]
│           └── CollectRssFeedsUseCase.collectFromAllActiveSourcesWithProgress()
│               ├── channelRepository.findActiveBySourceType(NEWS_OUTLET)
│               ├── .filter { it.needsScraping() }  ← 핵심 필터 (수동 시 스킵해야 함)
│               └── for (source in rssSources):
│                   ├── HTTP GET rssUrl (30s timeout)
│                   ├── XML parse (RSS 2.0 / Atom)
│                   ├── for (item in items):
│                   │   ├── existsByOriginalUrl(link) → skip if exists
│                   │   ├── extractArticleContent(link) (15s timeout, optional)
│                   │   ├── articleRepository.save(article) [DRAFT]
│                   │   └── classifyArticleByRules(article)
│                   └── channelRepository.save(source.markScraped())
│
Scheduler (12시간마다)
└── ScrapingScheduler.scheduleRssCollection()
    └── rssCollectionJobService.startCollection()  // 동일 경로
```

### B. `needsScraping()` 판정 로직

```
needsScraping():
  status != ACTIVE        → false (비활성)
  lastScrapedAt == null   → true  (첫 수집)
  now - lastScrapedAt >= scrapeIntervalSeconds → true (주기 경과)
  otherwise               → false (아직 대기 중)
```

### C. 비활성 소스 RSS URL 헬스체크 결과 (2026-03-14)

| 소스 | RSS URL | HTTP 상태 | 권장 조치 |
|------|---------|-----------|----------|
| 중앙일보 | `rss.joins.com/joins_news_list.xml` | 200 | 활성화 |
| 이데일리 | `edaily.co.kr/rss/all.xml` | 200 | 활성화 |
| 서울경제 | `sedaily.com/RSS/CM.xml` | 404 | URL 갱신 또는 삭제 |
| SBS 뉴스 | `news.sbs.co.kr/...RSSREADER` | 404 | URL 갱신 또는 삭제 |
| Reuters | `reutersagency.com/feed/...` | 404 | URL 갱신 또는 삭제 |
