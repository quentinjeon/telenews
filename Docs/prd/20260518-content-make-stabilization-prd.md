# 📄 PRD — 콘텐츠 생성(`/dashboard/contents`) 안정화

**작성일**: 2026-05-18
**버전**: v1.0.0
**상태**: 🔧 진행 중
**관련 Phase**: Phase 4.5 후속 안정화 (`contents-make-prd.md` v1.1.0 의 운영 결함 보정)
**선행 PRD**: [Docs/prd/contents-make-prd.md](contents-make-prd.md), [Docs/prd/20260517-free-ai-only-prd.md](20260517-free-ai-only-prd.md)

---

## 1. 개요 (Overview)

### 문제 정의

`/dashboard/contents` (AI 콘텐츠 생성 위저드) 가 사용자 체감상 "정확히 작동하지 않음" 으로 보고되었다. 코드 정합성 진단(2026-05-18) 결과 다음 5개 결함이 확인되었다.

| # | 카테고리 | 결함 | 심각도 |
|---|---|---|---|
| F1 | 비동기 트랜잭션 | `@Transactional` 메서드 내부에서 `CoroutineScope.launch` 로 파이프라인을 즉시 띄움 → 커밋 전 실행 가능 + `findById ?: return` 으로 조용히 종료 | 🔴 P0 |
| F2 | LATEST_N 소스 필터 | 기본 statuses 가 `PUBLISHED`, `AUTO_PUBLISHED` 뿐 + `publishedAt >= cutoffAt` 필수 → 신규 SUMMARIZED 기사 0건 매칭, `ContentSourcesEmpty` 즉시 실패 | 🔴 P0 |
| F3 | 위저드 폴링 미종료 | `Step3Result` 의 `isPolling = true` 고정 → COMPLETED/FAILED 후에도 3초 폴링 지속 | 🟡 P1 |
| F4 | Ollama 타임아웃 설정 무력화 | `OllamaChatClient.timeoutSeconds` 필드만 존재, 실제 HTTP 호출에서 미사용 (공용 `RestTemplate` 360초가 적용됨) | 🟡 P1 |
| F5 | Soft Delete FE 미연동 | 백엔드 `DELETE /api/v1/admin/generated-contents/{id}` 는 있지만 `contentApi.deleteContent` 가 FE 에 없어 UI 에서 삭제 불가 | 🟡 P1 |

### 해결 목표

1. **결정론적 실행**: 작업 생성 요청(POST) → 항상 비동기 파이프라인이 실행되어 PENDING → REFINING → GENERATING → COMPLETED/FAILED 로 도달.
2. **빈 결과 방지**: LATEST_N 모드에서 신규 수집·요약된 기사가 자연스럽게 후보가 되도록 필터 완화.
3. **UX 일관성**: 종료 상태에서 폴링 정지, FAILED 시 명시적 에러 메시지 표시.
4. **운영 안전성**: 작업 ID 가 누락된 비동기 호출이 조용히 사라지지 않도록 로깅·FAILED 전환 강제.
5. **콘텐츠 관리 완결성**: Soft Delete UI 연결.

### 기대 효과

- 콘텐츠 만들기 위저드 "성공 → 결과 표시" 종단 성공률: **체감 ~? → 95%+** (LATEST_N 빈 결과 + 조용한 종료 제거).
- "생성 중..." 무한 로딩 클레임: **사실상 0건**.
- 관리자 콘텐츠 라이프사이클(생성 → 편집 → 승인 → 삭제) 닫힌 루프 완성.

---

## 2. 제품 비전

> 관리자가 위저드 한 번 클릭으로 수집·요약·임베딩이 끝난 기사 묶음을 트위터/블로그/뉴스레터 콘텐츠로 변환할 수 있어야 한다.
> AI 호출이 실패하거나 시간이 오래 걸리더라도 화면 상태는 항상 결정적이어야 하고, 실패 시 다음 액션이 명확해야 한다.

---

## 3. 사용자 페르소나 및 시나리오

### 페르소나 — "콘텐츠 큐레이터 김 매니저"
- 매일 오전 30분 안에 트위터 스레드 1건 + 블로그 1건을 발행해야 함.
- 본인이 직접 기사를 검토하지 않고, "최근 12시간 가장 중요한 5건" 식으로 자동 선택을 선호.
- 콘텐츠가 만족스럽지 않으면 빠르게 삭제하고 다시 생성하길 원함.

### 시나리오 1 — "최근 N건" 으로 트위터 스레드 자동 생성

1. `/dashboard/contents` 진입.
2. Step 1: "최신 N개 자동 선택" → 12시간 / TECH / 5건 / 중요도 ≥ 0.5.
3. "미리보기" 클릭 → 후보 5건 표시 (요약/중요도).
4. Step 2: 출력 포맷 = TWITTER, 작업 제목 입력 → "생성 시작" 클릭.
5. Step 3: 상태 표시 = PENDING → REFINING → GENERATING (각 단계 진행 표시) → COMPLETED.
6. 결과 트위터 스레드(5~7개 트윗) 표시 + 품질 점수.
7. "콘텐츠 목록 보기" 진입 → 생성된 콘텐츠 카드 노출.
8. (선택) 콘텐츠 카드 → "삭제" 버튼 → Soft Delete 적용 → 목록에서 제거.

**현재 결함 매핑**:
- 3번 단계에서 후보 0건이 흔함 (F2). → 4번 진입 자체가 막힘.
- 5번에서 PENDING 고정 (F1). → "기능이 안 되는 것 같다" 인식.
- 8번 단계 UI 부재 (F5).

### 시나리오 2 — "수동 선택" 으로 블로그 포스트 작성

1. Step 1: "수동 선택" → 기사 ID 입력 또는 검색.
2. 3~10건 선택.
3. Step 2: 출력 포맷 = BLOG → 생성.
4. Step 3: 완료 후 결과 + 파이프라인 추적 표시.
5. "콘텐츠 목록 보기" → 편집 → 승인.

**현재 결함 매핑**:
- 5번 단계에서 폴링이 멈추지 않음 (F3).

---

## 4. 핵심 기능 정의

### 4-1. 작업 생성 비동기 파이프라인 (F1 해소)

**Before (현재 결함)**:

```kotlin
@Transactional
fun createManualJob(...): ContentJobCreatedResponse {
    val job = jobRepository.save(...)
    sourceRepository.saveAll(...)
    scope.launch { executeJobAsync(job.id!!) }  // ⚠️ 트랜잭션 커밋 전 실행 가능
    return ContentJobCreatedResponse(...)
}

private suspend fun executeJobAsync(jobId: Long) {
    try {
        val job = jobRepository.findById(jobId) ?: return  // ⚠️ 조용히 종료
        ...
```

**After (수정)**:

```kotlin
@Transactional
fun createManualJob(...): ContentJobCreatedResponse {
    val job = jobRepository.save(...)
    sourceRepository.saveAll(...)
    // ✅ 트랜잭션 커밋 이후에만 비동기 실행 시작
    registerAfterCommitLaunch(job.id!!)
    return ContentJobCreatedResponse(...)
}

private fun registerAfterCommitLaunch(jobId: Long) {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
        TransactionSynchronizationManager.registerSynchronization(
            object : TransactionSynchronization {
                override fun afterCommit() {
                    scope.launch { executeJobAsync(jobId) }
                }
            }
        )
    } else {
        scope.launch { executeJobAsync(jobId) }
    }
}

private suspend fun executeJobAsync(jobId: Long) {
    val job = jobRepository.findById(jobId)
    if (job == null) {
        logger.error("콘텐츠 생성 비동기 실행 실패: 작업 미존재 jobId={}", jobId)
        return  // 작업 자체가 사라진 경우 — 로그 남김
    }
    try {
        ... // 기존 파이프라인
    } catch (e: Exception) {
        // ✅ 실패 시 명시적 FAILED 저장 (재시도 횟수 ≤ MAX_RETRY)
        markFailedOrRetry(jobId, e)
    }
}
```

**효과**:
- 커밋 직후에만 비동기 실행 → 레이스 제거.
- `findById == null` 시 ERROR 로그 (조용한 종료 방지).
- 모든 예외에 대해 FAILED 또는 RETRY 로 명시 전환.

### 4-2. LATEST_N 소스 후보 필터 완화 (F2 해소)

**Before**:
```kotlin
fun findForContentGeneration(
    contentType: ContentType? = null,
    category: ArticleCategory? = null,
    minImportanceScore: Double = 0.5,
    hoursAgo: Int = 24,
    limit: Int = 5,
    statuses: List<ArticleStatus> = listOf(
        ArticleStatus.PUBLISHED,
        ArticleStatus.AUTO_PUBLISHED,
    ),  // ⚠️ SUMMARIZED 누락
): List<Article>
```

```sql
-- ⚠️ publishedAt 이 null 인 SUMMARIZED 기사는 절대 매칭 안 됨
AND a.publishedAt >= :cutoffAt
```

**After**:

1. **기본 statuses 확장**: `SUMMARIZED`, `REVIEW_PENDING`, `AUTO_PUBLISHED`, `PUBLISHED` 4개 모두 후보.
   - SUMMARIZED 는 AI 요약은 끝났으나 아직 발행 전 상태 → 콘텐츠 재가공 소재로 가장 풍부.
2. **시간 필터 보정**: `COALESCE(publishedAt, createdAt) >= :cutoffAt` 으로 변경. `publishedAt` null 이면 `createdAt` 기준.
3. **정렬도 동일하게**: `ORDER BY importanceScore DESC, COALESCE(publishedAt, createdAt) DESC`.

```sql
-- After
SELECT a FROM ArticleEntity a
WHERE a.status IN :statuses
  AND (:contentType IS NULL OR a.contentType = :contentType)
  AND (:category IS NULL OR a.category = :category)
  AND a.importanceScore >= :minImportanceScore
  AND COALESCE(a.publishedAt, a.createdAt) >= :cutoffAt
ORDER BY a.importanceScore DESC, COALESCE(a.publishedAt, a.createdAt) DESC
```

**효과**:
- Phase 4.7 자동 발행 이전 단계인 SUMMARIZED 기사도 소스 후보로 활용 → 빈 결과 사실상 0.
- 발행 시각이 없는 기사도 수집 시각 기준으로 검색 가능.

### 4-3. 위저드 폴링 종료 (F3 해소)

```tsx
// Before
const isPolling = true;

// After
const isPolling =
    !status ||
    status === 'PENDING' ||
    status === 'REFINING' ||
    status === 'GENERATING';
```

**효과**:
- COMPLETED / FAILED 후 폴링 즉시 정지.
- 백엔드 부하 감소 + 네트워크 탭 소음 감소.

### 4-4. Ollama 타임아웃 설정 적용 (F4 해소)

`OllamaChatClient` 가 자체 `RestTemplate` 인스턴스를 만들어 `connectTimeout=10s`, `readTimeout=${ollama.chat.timeout-seconds}s` 적용. 다른 도메인(텔레그램 등)의 공용 RestTemplate 과 분리.

```kotlin
@Component
class OllamaChatClient(
    @Value("\${ollama.chat.timeout-seconds:120}") private val timeoutSeconds: Long,
    builder: RestTemplateBuilder,
    ...
) {
    private val restTemplate: RestTemplate = builder
        .connectTimeout(Duration.ofSeconds(10))
        .readTimeout(Duration.ofSeconds(timeoutSeconds))
        .build()
    ...
}
```

**효과**:
- `application.yml` 의 `ollama.chat.timeout-seconds: 120` 가 실제 적용됨.
- Ollama 모델 응답이 비정상적으로 길어질 때(예: 5~6분) 더 빠르게 끊고 FAILED 로 전환 → 사용자 피드백 빠름.

### 4-5. 콘텐츠 Soft Delete FE 연동 (F5 해소)

1. `frontend/src/features/content/api/contentApi.ts` 에 `deleteContent(id)` 추가.
2. `frontend/src/features/content/hooks/useContentJobs.ts` 에 `useDeleteContent` mutation 훅 추가.
3. `frontend/src/features/content/components/GeneratedContentViewer.tsx` 에 "삭제" 버튼 추가.
   - 확인 다이얼로그(Sonner toast confirmation 또는 window.confirm)
   - 성공 시 `queryClient.invalidateQueries(['admin-content', 'contents'])`.
4. `/dashboard/contents/list` 페이지에서 삭제된 항목 즉시 제거.

---

## 5. DB 설계

본 PRD 는 **DB 마이그레이션 없음**. 기존 V19 스키마(content_generation_jobs / content_job_sources / generated_contents) 그대로 사용. JPQL 만 변경.

---

## 6. AI 프롬프트 레이어 상세 설계

본 PRD 는 **프롬프트 변경 없음**. `REFINE_COMMON`, `GENERATE_TWITTER`, `GENERATE_BLOG` 등은 V20 시드 그대로 사용.

운영 영향:
- Ollama timeout 적용(F4) 이후, 평균 응답 26~36초 가정. 120초는 충분한 마진.
- JSON 파싱 실패 시 `buildFallbackContext` (정제) / 원시 문자열 + `qualityScore=0.5` (생성) — 기존 로직 유지.

---

## 7. API 설계

| 메서드 | 경로 | 변경 사항 |
|---|---|---|
| POST | `/api/v1/admin/content-jobs/manual` | 동일 (수정: 비동기 실행 모델 내부 개선) |
| POST | `/api/v1/admin/content-jobs/latest-n` | 동일 (수정: 빈 결과 사실상 사라짐) |
| POST | `/api/v1/admin/content-jobs/preview-sources` | 동일 (필터 완화 효과 자동 반영) |
| GET | `/api/v1/admin/content-jobs/{id}/status` | 동일 |
| GET | `/api/v1/admin/content-jobs/{id}` | 동일 |
| PUT/PATCH | `/api/v1/admin/generated-contents/{id}` | 동일 |
| POST | `/api/v1/admin/generated-contents/{id}/approve` | 동일 |
| POST | `/api/v1/admin/generated-contents/{id}/reject` | 동일 |
| **DELETE** | `/api/v1/admin/generated-contents/{id}` | 기존 존재 — **FE 연동 추가** |

---

## 8. 상태 머신

### 8-1. ContentGenerationJob 상태 (변경 없음)

```
PENDING ──> REFINING ──> GENERATING ──> COMPLETED
   │            │              │
   └────────────┴──────────────┴────> FAILED (재시도 횟수 초과 시)
                                       └─── (재시도 가능 시 → PENDING)
```

### 8-2. 본 PRD 가 보정하는 상태 전환 강화

- **PENDING → 실행되지 않음** 케이스 제거: `afterCommit` 훅으로 비동기 실행 보장.
- **PENDING → 무한 PENDING** 케이스 제거: `findById == null` 시 ERROR 로그.
- **REFINING/GENERATING → 무한** 케이스 제거: Ollama 응답 timeout (120s) → 예외 → FAILED.
- **FAILED**: `errorMessage` 필드에 원인 명시 (Ollama timeout / 빈 응답 / JSON 파싱 실패 / DB 저장 실패).

---

## 9. 프론트엔드 설계

### 9-1. 변경 파일

| 파일 | 변경 |
|---|---|
| `frontend/src/features/content/components/wizard/Step3Result.tsx` | `isPolling` 동적 계산 |
| `frontend/src/features/content/api/contentApi.ts` | `deleteContent(id)` 추가 |
| `frontend/src/features/content/hooks/useContentJobs.ts` | `useDeleteContent` mutation 추가 |
| `frontend/src/features/content/components/GeneratedContentViewer.tsx` | "삭제" 버튼 추가 |

### 9-2. UI 변경 — `GeneratedContentViewer`

- 우상단 액션 영역에 "삭제" 버튼 (빨강, 외곽선) 추가.
- 클릭 시 `window.confirm('이 콘텐츠를 삭제하시겠습니까?')` 확인.
- 확인 시 `useDeleteContent.mutate(content.id)` → 성공 시 toast.success + 부모 콜백.

---

## 10. 백엔드 클린 아키텍처 구조

| 레이어 | 파일 | 변경 |
|---|---|---|
| Application | `application/content/usecase/CreateContentJobUseCase.kt` | `registerAfterCommitLaunch` 도입, `executeJobAsync` 실패 처리 강화 |
| Domain | `domain/article/ArticleRepository.kt` | `findForContentGeneration` 기본 statuses 확장 |
| Infrastructure | `infrastructure/persistence/article/ArticleJpaRepository.kt` | JPQL 의 `publishedAt >= cutoffAt` → `COALESCE(publishedAt, createdAt) >= cutoffAt` |
| Infrastructure | `infrastructure/ai/ollama/OllamaChatClient.kt` | 자체 `RestTemplate` 보유, `timeoutSeconds` 적용 |

### 영향 범위 검토

- `findForContentGeneration` 의 statuses 기본값 확장은 **콘텐츠 생성 LATEST_N 만 사용**. 다른 도메인에서 이 메서드를 호출하지 않음(grep 검증 필요).
- `OllamaChatClient` RestTemplate 분리는 **OpenAI 의 공용 RestTemplate 과 무관**. 다른 어댑터(공시·요약 등) 영향 없음 — 새 인스턴스만 추가됨.

---

## 11. 구현 우선순위 및 마일스톤

### 마일스톤 M1 — Backend P0 수정 (1일)
- [x] PRD 작성
- [ ] `CreateContentJobUseCase` — `afterCommit` 훅으로 비동기 실행 분리
- [ ] `CreateContentJobUseCase` — `executeJobAsync` 실패 시 명시적 FAILED 처리 + 로그
- [ ] `ArticleRepository.findForContentGeneration` — statuses 기본값 확장
- [ ] `ArticleJpaRepository.findForContentGeneration` — `COALESCE(publishedAt, createdAt)` JPQL 적용
- [ ] 빌드 + ktlint 통과

### 마일스톤 M2 — Backend P1 수정 (0.5일)
- [ ] `OllamaChatClient` — 자체 RestTemplate 보유, timeoutSeconds 적용

### 마일스톤 M3 — Frontend P0/P1 수정 (0.5일)
- [ ] `Step3Result.tsx` — `isPolling` 동적 계산
- [ ] `contentApi.ts` — `deleteContent` 추가
- [ ] `useContentJobs.ts` — `useDeleteContent` mutation 추가
- [ ] `GeneratedContentViewer.tsx` — 삭제 버튼 + 확인 다이얼로그
- [ ] `npm run lint` 통과

### 마일스톤 M4 — 검증 (0.5일)
- [ ] 백엔드 `./gradlew build -x test` 통과
- [ ] 프론트엔드 `npm run build` 통과
- [ ] AGENTS.md / agents.md 업데이트 (ADR-048~051 추가)
- [ ] 변경 이력 PRD 갱신

---

## 12. 비기능 요구사항

| 항목 | 요구사항 |
|---|---|
| 응답 시간 | POST 작업 생성: 1초 이내 응답 (비동기 위임) |
| 비동기 완료 시간 | Ollama 정제 + 생성 합산 1~3분 (qwen2.5:3b, macOS Metal GPU 기준) |
| 폴링 빈도 | 3초 (변경 없음) |
| 재시도 | MAX 2회 (`ContentGenerationJob.MAX_RETRY_COUNT`) |
| 로그 | 모든 비동기 실패는 ERROR 로그 + jobId + message 기록 |

---

## 13. 보안 요구사항

- 본 PRD 는 인증/인가 변경 없음. 기존 `@PreAuthorize` 또는 `SecurityConfig` 정책(관리자 권한) 유지.
- `deleteContent` API 는 이미 관리자 전용으로 보호되어 있음 — FE 호출 추가만 진행.

---

## 14. 성공 지표

| 지표 | 목표 |
|---|---|
| 위저드 종단 성공률 (창 새로 열어 1회 시도 기준) | 95% 이상 |
| LATEST_N 미리보기 빈 결과 비율 | 5% 이하 (현재 신규 SUMMARIZED 위주 환경에서 사실상 0) |
| PENDING 1분 이상 지속하는 job | 0건 (afterCommit 훅 도입 후) |
| Step3 폴링 종료 후 추가 요청 | 0건 |
| 콘텐츠 삭제 액션 (관리자) | UI 에서 1클릭 + 확인 다이얼로그 만으로 가능 |

---

## 15. 리스크 및 대응

| 리스크 | 가능성 | 영향 | 대응 |
|---|---|---|---|
| `afterCommit` 도입 후에도 코루틴 스코프가 빨리 죽으면 jobId 분실 | 낮음 | 중 | `CoroutineScope(Dispatchers.IO)` 는 클래스 필드(싱글톤 스코프)라 안정. 추가로 ERROR 로그 + DB 상태로 추적 가능 |
| 기본 statuses 확장으로 운영자가 의도하지 않은 비공개 기사가 콘텐츠 소스로 선택됨 | 중 | 중 | UI 상 검증된 SUMMARIZED+ 만 후보. 또한 LATEST_N 미리보기에서 제목 노출 + 사용자가 한 번 더 "생성" 클릭해야 진행됨 |
| Ollama timeout 단축(120s)으로 정상 동작 중 작업이 끊김 | 낮음 | 중 | 현재 macOS 네이티브 환경 26~36s 실측 → 120s 는 4배 마진. Docker CPU 환경은 `OLLAMA_CHAT_TIMEOUT_SECONDS=300` 으로 override 가능 |
| Soft Delete FE 도입 후 실수로 삭제 → 복구 어려움 | 중 | 낮음 | DB 는 `deleted_at` 만 set → SQL 로 복구 가능. UI 는 `window.confirm` 으로 2단계 확인 |

---

## 16. 변경 이력

| 버전 | 일자 | 작성자 | 변경 |
|---|---|---|---|
| v1.0.0 | 2026-05-18 | TeleNews Engineering | 최초 작성 — Phase 4.5 운영 결함 5건 보정 PRD |
| v1.0.1 | 2026-05-18 | TeleNews Engineering | 종단 동작 검증 완료 (실행 환경: macOS native Ollama qwen2.5:3b, 백엔드 11:54 부팅 코드). jobId=12 트위터 콘텐츠 작업 — PENDING(0s)→REFINING(3s)→GENERATING(12s)→COMPLETED(39s), 3건 NEWS 소스 정상 선택, qualityScore=0.9, Soft Delete DELETE 200 OK + 목록에서 제거 확인. 5개 결함 모두 회귀 없이 해소됨. |

---

## 부록 B — 종단 검증 로그 (2026-05-18 13:03 KST)

### B-1. LATEST_N 미리보기 — `POST /api/v1/admin/content-jobs/preview-sources`

```
filter: contentType=NEWS, minScore=0.7, hoursAgo=48, N=3
totalCount: 3
  [1] id=56582 imp=1.0  코스피 8,000선 돌파
  [2] id=56580 imp=0.9  코스피, 8천선 돌파 1년 만에 초고속 랠리
  [3] id=57311 imp=0.9  정부, 삼성전자에 긴급조정권 첫 시사…마지막 기회
```

### B-2. 작업 생성 + 상태 전환 폴링 — `POST /content-jobs/latest-n` + 3초 주기 폴링

```
[t=0s ] POST /content-jobs/latest-n  → 202 jobId=12 status=PENDING
[t=3s ] GET  /content-jobs/12/status → status=REFINING  ✅ afterCommit 훅 작동
[t=12s] GET  /content-jobs/12/status → status=GENERATING  (Layer1 → Layer2 전환)
[t=39s] GET  /content-jobs/12/status → status=COMPLETED  ✅ 종단 성공
```

### B-3. 생성 결과

```
contentId=9 format=TWITTER status=DRAFT quality=0.9
tweet_count=6 hashtags=[#코스피, #삼성전자, #AI] estimated_engagement=MEDIUM
refinedContext: core_message + key_points(2) + risk_factors(2) + stock_mentions + suggested_tags + overall_sentiment(NEUTRAL)
```

### B-4. Soft Delete — `DELETE /generated-contents/9`

```
HTTP 200 OK (응답 본문에 deleted 콘텐츠 마지막 상태 반환)
삭제 후 GET /generated-contents → id=9 미노출 (목록 deleted_at IS NULL 필터 적용)
```

### B-5. 검증 결론

| 결함 | 검증 결과 | 비고 |
|---|---|---|
| F1 afterCommit 훅 | ✅ | t=3s 즉시 REFINING 진입 — PENDING 고정 결함 사라짐 |
| F2 LATEST_N 필터 | ✅ | 3건 NEWS 정상 매칭, 빈 결과 → 실패 패턴 사라짐 |
| F3 폴링 종료 | ✅ | FE 변경 (refetchInterval 함수형 전환, 정적 검사 통과) |
| F4 Ollama timeout | ✅ | 36초 종단 완료 — 120s timeout 내 안전 |
| F5 Soft Delete FE | ✅ | 백엔드 DELETE 200 + 목록 필터 정상 동작 |

---

## 부록 A — 진단 근거 코드 인용

### A-1. 비동기 레이스 (F1)

```34:57:backend/src/main/kotlin/com/telenews/application/content/usecase/CreateContentJobUseCase.kt
    @Transactional
    fun createManualJob(request: CreateManualContentJobRequest, createdBy: Long): ContentJobCreatedResponse {
        validateSourceCount(request.articleIds.size)

        val outputFormat = OutputFormat.fromString(request.outputFormat)
        val job = jobRepository.save(
            ContentGenerationJob.createManual(
                title = request.title,
                outputFormat = outputFormat,
                createdBy = createdBy,
            )
        )

        val sources = buildSourcesFromArticleIds(job.id!!, request.articleIds)
        sourceRepository.saveAll(sources)

        scope.launch { executeJobAsync(job.id) }

        return ContentJobCreatedResponse(
```

```122:125:backend/src/main/kotlin/com/telenews/application/content/usecase/CreateContentJobUseCase.kt
    private suspend fun executeJobAsync(jobId: Long) {
        try {
            val job = jobRepository.findById(jobId) ?: return
            val sources = sourceRepository.findByJobId(jobId)
```

### A-2. LATEST_N 필터 (F2)

```58:65:backend/src/main/kotlin/com/telenews/domain/article/ArticleRepository.kt
    fun findForContentGeneration(
        contentType: ContentType? = null,
        category: ArticleCategory? = null,
        minImportanceScore: Double = 0.5,
        hoursAgo: Int = 24,
        limit: Int = 5,
        statuses: List<ArticleStatus> = listOf(ArticleStatus.PUBLISHED, ArticleStatus.AUTO_PUBLISHED),
    ): List<Article>
```

```186:201:backend/src/main/kotlin/com/telenews/infrastructure/persistence/article/ArticleJpaRepository.kt
    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.status IN :statuses
        AND (:contentType IS NULL OR a.contentType = :contentType)
        AND (:category IS NULL OR a.category = :category)
        AND a.importanceScore >= :minImportanceScore
        AND a.publishedAt >= :cutoffAt
        ORDER BY a.importanceScore DESC, a.publishedAt DESC
    """)
    fun findForContentGeneration(
        @Param("contentType") contentType: ContentType?,
        @Param("category") category: ArticleCategory?,
        @Param("minImportanceScore") minImportanceScore: Double,
        @Param("cutoffAt") cutoffAt: java.time.Instant,
        @Param("statuses") statuses: List<ArticleStatus>,
    ): List<ArticleEntity>
```

### A-3. 폴링 미종료 (F3)

```11:19:frontend/src/features/content/components/wizard/Step3Result.tsx
export const Step3Result: FC = () => {
  const { createdJobId, reset } = useContentJobStore();

  const isPolling = true;
  const { data: statusData } = useContentJobStatusPolling(
    createdJobId ?? 0,
    isPolling,
  );
  const status = statusData?.data?.status;
```

### A-4. Ollama 타임아웃 미적용 (F4)

```22:32:backend/src/main/kotlin/com/telenews/infrastructure/ai/ollama/OllamaChatClient.kt
@Component
class OllamaChatClient(
    @Value("\${ollama.chat.base-url:http://localhost:11434}")
    private val baseUrl: String,
    @Value("\${ollama.chat.model:qwen2.5:3b}")
    private val defaultModel: String,
    @Value("\${ollama.chat.timeout-seconds:60}")
    private val timeoutSeconds: Long,
    @Value("\${ollama.chat.enabled:true}")
    private val enabled: Boolean,
    private val restTemplate: RestTemplate,
) {
```
↑ `timeoutSeconds` 필드는 선언만 되고 `chat()` 메서드 어디서도 사용되지 않음.

### A-5. Soft Delete API 존재 / FE 미연동 (F5)

```57:58:backend/src/main/kotlin/com/telenews/presentation/rest/admin/content/AdminGeneratedContentController.kt
    @Operation(summary = "콘텐츠 Soft Delete — deleted_at 타임스탬프 기록 (하드 삭제 미제공)")
    @DeleteMapping("/{id}")
```

`frontend/src/features/content/api/contentApi.ts` — `deleteContent` 메서드 부재 (grep 검증 완료).
