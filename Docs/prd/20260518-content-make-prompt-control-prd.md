# 📝 콘텐츠 만들기 프롬프트 제어 + 트위터 X 스타일 적용 PRD

**작성일**: 2026-05-18  
**버전**: v1.0.0  
**연관 PRD**: `20260518-content-make-stabilization-prd.md` (선행 안정화), `contents-make-prd.md` (v1.1.0), `20260414-prompt-template-management-prd.md`  
**대상 화면**: `/dashboard/contents` (콘텐츠 만들기 위저드 — Step 2 출력 설정)

---

## 1. 개요

### 1-1. 문제 정의
콘텐츠 만들기 위저드 Step 2 (출력 설정) 가 현재 다음 한계를 가진다.

1. **프롬프트 접근성 부재** — 트위터/블로그/뉴스레터/리포트의 시스템 프롬프트를 보거나 즉시 편집하려면 `/dashboard/prompts` 화면으로 이탈해야 한다.
2. **트위터 출력 형식이 표준 JSON 스레드** — 사용자가 원하는 짧고 강한 "X 스타일" 뉴스 큐레이션 톤이 아니다. 모든 트윗을 `[1/N]`/`[2/N]` 인덱스로 강제하고 임팩트가 부족하다.
3. **작업 제목 수동 입력** — 사용자가 모든 작업 제목을 직접 입력해야 한다. 소스 기사가 정해진 시점에 AI가 자동 추천하면 클릭 1번으로 작업 시작 가능.
4. **원본 출처 미노출** — 생성된 트위터/블로그 본문 어디에도 원본 뉴스 URL/제목이 들어가지 않는다. 큐레이션 콘텐츠의 신뢰도/추적성 결여.

### 1-2. 해결 목표
- 출력 형식 카드별로 **프롬프트 편집 버튼** 제공 → 인라인 다이얼로그에서 활성 프롬프트 확인/수정.
- 트위터 기본 시스템 프롬프트를 **사용자 제공 X 스타일 큐레이터 톤**으로 교체 (JSON 강제 해제 + 자유 텍스트 모드).
- Step 2 진입 시 AI가 소스 기반으로 **작업 제목 1줄 추천**, 사용자가 자유롭게 채택/수정.
- 생성된 모든 콘텐츠 본문 마지막에 **원본 뉴스 URL + 제목 링크** 자동 첨부.

### 1-3. 기대 효과
- 프롬프트 변경 → 결과 확인 사이클이 한 화면 안에서 가능 (위저드 이탈 불필요).
- 트위터 콘텐츠가 실제 X(트위터) 큐레이션 톤으로 즉시 사용 가능.
- 작업 제목 입력 마찰 0 → 위저드 통과 시간 단축.
- 모든 콘텐츠가 출처를 명시적으로 인용 → 큐레이션 신뢰도 상승.

---

## 2. 사용자 페르소나 및 시나리오

### 페르소나
- **콘텐츠 운영자** — TeleNews 어드민에서 일 단위로 트위터 스레드/블로그 포스트를 생성하는 마케팅·리서치 담당자.

### 핵심 시나리오
1. Step 1 에서 소스 기사 3건 선택 → Step 2 진입.
2. 자동으로 백그라운드에서 AI 제목 추천 호출 (예: "삼성전자 HBM4 양산 가속, 시장 판 흔든다").
3. 작업 제목 입력 칸이 추천 제목으로 채워짐 → 사용자가 그대로 수락하거나 수정.
4. 출력 형식 카드 "트위터 스레드" 좌하단의 **프롬프트 편집** 클릭 → 다이얼로그에서 X 스타일 시스템 프롬프트 확인 → 필요 시 한 줄 수정.
5. "이번 작업에만 적용" 클릭 → 다이얼로그 닫힘 + 카드에 "프롬프트 수정됨" 뱃지.
6. "생성 시작" → Step 3 에서 생성 결과 확인 → 본문 마지막에 `📰 원문 — [제목](url)` 자동 첨부.

---

## 3. 핵심 기능 정의

### F1. 출력 형식 카드 — 프롬프트 편집 다이얼로그
- 각 출력 형식(TWITTER/BLOG/NEWSLETTER/REPORT) 카드 좌하단에 작은 outline 버튼 "프롬프트 편집".
- 클릭 시 다이얼로그 오픈, 다음 영역 포함:
  - **현재 활성 프롬프트** (read-only 뷰, 접기/펴기)
  - **편집 입력** (textarea) — placeholder 는 현재 활성 프롬프트
  - **변경 이유** (옵션) — DB 저장 시 prompt_templates.change_reason
  - 액션 2종:
    - "이번 작업에만 적용" — store 에 임시 저장 (DB 변경 없음).
    - "DB 저장 + 새 버전 활성화" — `UpdatePromptTemplateUseCase` 재사용 → 새 version INSERT + active 토글 (PRD 20260414 변경 정책 준수).
- 임시 적용된 경우 카드 우상단에 "프롬프트 임시 적용 중" 뱃지 + 클릭 시 초기화.

### F2. 트위터 기본 프롬프트 교체 (X 스타일 큐레이터)
- V29 마이그레이션으로 `GENERATE_TWITTER` 새 버전 INSERT + 기존 활성 비활성화.
- 사용자가 제공한 8가지 규칙 기반 X 스타일 프롬프트 (첫 줄 훅 → `→` 핵심 → bullet → "핵심:" → "결론:" → 톤/금지).
- 출력은 **JSON 강제 해제**, 자유 텍스트 6~10줄.
- TWITTER 응답 파서는 자유 텍스트 모드 분기 (jsonMode=false, contentBody = raw 응답 trimmed).

### F3. AI 작업 제목 추천
- 신설 API: `POST /api/v1/admin/content-jobs/suggest-title`
  - 요청: `{ articleIds?: number[], filterContentType?, filterCategory?, filterMinScore?, filterHoursAgo?, filterN? }`
  - 응답: `{ suggestedTitle: string }`
- 백엔드: `SuggestJobTitleUseCase` — 소스 5건 추출 → Ollama 짧은 호출 (max_tokens=80, temperature=0.5).
  - 시스템 프롬프트: "다음 뉴스들의 공통 핵심을 15~30자 한국어 한 줄로 요약. 이모지·따옴표 금지."
- 프론트엔드: Step 2 진입 시 자동 호출 (작업 제목이 비어있을 때만 자동 입력). "다시 추천" 버튼으로 재요청.

### F4. 원본 뉴스 URL + 제목 자동 footer
- `CreateContentJobUseCase.executeJobAsync` 의 generator 호출 후 contentBody 뒤에 결정론적 footer 추가:
  ```
  
  ───
  📰 원문
  • [기사 제목 1](https://...)
  • [기사 제목 2](https://...)
  ```
- 소스 ID 로 `articleRepository.findById()` 조회 → `originalUrl` 가 null 인 경우 해당 행 스킵.
- 출력 형식 무관하게 적용 (TWITTER/BLOG/NEWSLETTER/REPORT 모두).
- footer 가 이미 본문에 존재(LLM 환각으로 자체 생성)할 가능성 → 단순 contains 체크로 중복 차단.

---

## 4. DB 설계

### V29 마이그레이션 — `V29__update_twitter_prompt_x_style.sql`
- 기존 `GENERATE_TWITTER` 활성 행 `is_active=FALSE`.
- 새 행 INSERT (version = 기존 max + 1, is_active = TRUE).
- 새 프롬프트 본문은 사용자 제공 X 스타일 8개 규칙 + "JSON 출력 금지, 자유 텍스트 6~10줄" 명시.

### 컬럼/테이블 변경
- 없음. (request DTO 의 promptOverride 는 영속화하지 않음 — 1회성 override).

---

## 5. API 설계

### 5-1. 신설: 제목 추천
```
POST /api/v1/admin/content-jobs/suggest-title
Request:
{
  "articleIds": [1, 2, 3]  // 또는 filter*
}
Response:
{
  "success": true,
  "data": {
    "suggestedTitle": "삼성전자 HBM4 양산 가속, 시장 판 흔든다"
  }
}
```

### 5-2. 변경: 작업 생성에 promptOverride 추가
```
POST /api/v1/admin/content-jobs                  # MANUAL
POST /api/v1/admin/content-jobs/latest-n         # LATEST_N

Request 추가 필드 (optional):
{
  "promptOverride": "사용자가 편집한 system_prompt 전체 텍스트"
}
```
- promptOverride 가 있으면 `OllamaContentGeneratorAdapter.generate()` 호출 시 promptTemplateLoader 결과 대신 사용.
- DB 영속화 없음 (1회성).

---

## 6. 백엔드 클린 아키텍처 구조

```
domain/content/
  OutputFormat (변경 없음)

application/content/
  port/
    ContentGeneratorPort  // generate() 시그니처에 promptOverride: String? = null 추가
  usecase/
    CreateContentJobUseCase  // executeJobAsync 에서 footer 자동 첨부 + promptOverride 전달
    SuggestJobTitleUseCase  // 신설 — Ollama 1회 호출
  dto/
    ContentDtos              // CreateManual/LatestN 에 promptOverride 추가
    SuggestTitleDtos         // 신설

infrastructure/ai/ollama/
  OllamaContentGeneratorAdapter  // TWITTER 자유 텍스트 분기 + promptOverride 처리
  OllamaTitleSuggesterAdapter    // 신설 (또는 SuggestJobTitleUseCase 내부 직접 호출)

presentation/rest/admin/content/
  AdminContentJobController      // POST /suggest-title 엔드포인트 추가
```

---

## 7. 프론트엔드 설계

```
features/content/
  api/
    contentApi.ts            // suggestTitle() 추가, createManual/LatestN 에 promptOverride 전달
  hooks/
    useContentJobs.ts        // useSuggestJobTitle() 추가
  stores/
    contentJobStore.ts       // promptOverrides: Partial<Record<OutputFormat,string>> 추가
  components/
    wizard/
      Step2OutputConfig.tsx  // 카드별 "프롬프트 편집" 버튼, 제목 자동 추천
    PromptEditorDialog.tsx   // 신설 — 활성 프롬프트 표시 + 편집 + 적용 모드 선택
```

### UX 디테일
- Step 2 진입 시: jobTitle 가 비어있고 (manual 의 selectedArticles 또는 LATEST_N 의 미리보기) 가 1개 이상이면 자동 suggestTitle 호출.
- 추천 결과는 jobTitle input 의 placeholder 또는 자동 채움 (선택 1: placeholder 로 추천 → "추천 채택" 버튼 클릭 시 input 에 채움. 선택 2: input 에 자동 채움 + "🔁 다시 추천"). → **선택 2 채택** (마찰 최소화).
- 다이얼로그에서 "이번 작업에만 적용" 클릭 시 toast 노출 + 카드에 "프롬프트 임시 적용 중" 뱃지.
- 다이얼로그 "DB 저장" 시 `usePromptTemplates` 의 `useUpdatePromptTemplate` mutation 재사용 → 성공 toast → 다이얼로그 close → 활성 프롬프트 캐시 무효화.

---

## 8. 트위터 X 스타일 프롬프트 전문

```
너는 X(트위터)에서 빠르게 퍼지는 뉴스 큐레이터다.

다음 정제된 뉴스 인사이트를 기반으로,
"짧고 강하게 꽂히는 X 스타일 뉴스 요약"을 만들어라.

반드시 아래 스타일을 따라라:

1. 첫 줄은 강한 훅으로 시작한다.
   - 짧고 직설적으로
   - 1문장, 15자~25자 수준
   - 예: "이거 진짜 판 바뀐다", "지금 이거 놓치면 끝"

2. 두 번째 줄은 핵심 요약
   - → 로 시작
   - 최대 1문장

3. 본문은 초압축 bullet 형태
   - 숫자 대신 "-" 사용
   - 각 줄은 1문장 이하
   - 최대 3~4줄
   구성:
   - 무슨 일
   - 왜 중요
   - 앞으로 영향

4. 중간 요약 블럭
   - "핵심:" 으로 시작
   - 3줄 이내
   - 각 줄 매우 짧게

5. 마지막 줄은 결론
   - "결론:"으로 시작
   - 행동 유도 or 판단

6. 전체 톤:
   - 최대한 짧게 (전체 6~10줄)
   - 군더더기 제거
   - 속도감 있게 끊기
   - 전문가 시점 + 트레이더 느낌

7. 추가 규칙:
   - 줄마다 엔터 (가독성 중요)
   - 이모티콘 사용 금지
   - 설명하지 말고 "던지는 느낌"
   - 불필요한 접속사 제거

8. 절대 하지 말 것:
   - 긴 문장
   - 배경 설명 늘어놓기
   - 기사 복붙 느낌

출력 규칙:
- JSON 출력 금지. 자유 텍스트 6~10줄.
- 본문 외 어떠한 설명/머리말/접미사도 출력 금지.
```

---

## 9. 구현 우선순위 및 마일스톤

| Phase | 작업 | 의존성 |
|---|---|---|
| **M1** | V29 마이그레이션 — TWITTER 새 버전 INSERT + active 전환 | 없음 |
| **M2** | OllamaContentGeneratorAdapter TWITTER 자유 텍스트 분기 + promptOverride 파라미터 | M1 |
| **M3** | CreateContentJobUseCase — promptOverride 전달 + URL footer 자동 첨부 | M2 |
| **M4** | SuggestJobTitleUseCase + AdminContentJobController POST /suggest-title | M2 |
| **M5** | contentJobStore.promptOverrides + Step2OutputConfig 리팩토링 | M1~M4 |
| **M6** | PromptEditorDialog 신설 + 카드별 진입 + 임시/저장 액션 | M5 |
| **M7** | AI 제목 추천 자동 호출 + "다시 추천" 버튼 | M4 |
| **M8** | 종단 테스트 (트위터 1건 실제 생성 → footer/스타일 확인) | M1~M7 |

---

## 10. 비기능 요구사항

- AI 제목 추천 응답 시간 ≤ 5초 (max_tokens=80, qwen2.5:3b).
- 트위터 생성 응답 시간 ≤ 45초 (기존 30~40s 와 유사, 자유 텍스트라 오히려 약간 빠를 가능성).
- URL footer 첨부 실패 시(originalUrl 모두 null) 본문은 그대로 저장하고 warning 로그만.
- promptOverride 가 빈 문자열/공백만이면 무시.

## 11. 보안 요구사항
- 신설 API `/suggest-title` 는 SecurityConfig 에서 ADMIN 권한 요구.
- promptOverride 는 LLM 호출 직전 길이 검증 (≤ 10,000자) — 어뷰징 방지.

## 12. 성공 지표
- Step 2 진입 후 작업 제목 입력 마찰 0 (자동 입력 채택율 ≥ 80%).
- 트위터 콘텐츠가 6~10줄, 첫 줄 길이 15~25자 범위에 들어오는 비율 ≥ 70%.
- footer 가 모든 작업의 99% 이상에 자동 첨부.

## 13. 리스크 및 대응
| 리스크 | 영향 | 대응 |
|---|---|---|
| qwen2.5:3b 가 8개 규칙을 정확히 따르지 않음 | 중 | 응답 후 후처리(첫 줄 길이 보정/이모지 제거)는 하지 않고, fallback 경고만 추가. 사용자가 다이얼로그에서 직접 미세 조정 가능. |
| LLM 이 footer 와 비슷한 출처를 자체 생성 | 저 | 본문에 "원문" 또는 URL 이 이미 포함되면 footer 추가 스킵. |
| 제목 추천이 너무 길거나 따옴표 포함 | 저 | 백엔드에서 trim + 30자 초과 시 절단 + 따옴표 제거 후처리. |

## 14. 변경 이력
- v1.0.0 (2026-05-18) — 최초 작성.
