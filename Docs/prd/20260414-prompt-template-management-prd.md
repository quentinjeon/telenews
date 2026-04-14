# 📄 PRD: AI 프롬프트 템플릿 관리 시스템 (Prompt Template Management)

**문서 ID**: 20260414-prompt-template-management-prd
**버전**: v1.0.0
**작성일**: 2026-04-14
**작성자**: TeleNews 개발팀
**상태**: 기획 완료 / 개발 대기
**상위 PRD**: [20260414-contents-make-prd.md](./contents-make-prd.md) (v1.0.1)
**레퍼런스**: [Langchain Prompt Hub](https://smith.langchain.com/hub), [OpenAI Playground](https://platform.openai.com/playground) — 프롬프트 편집·테스트 UX 참고
**검토 예정일**: 2026-04-28

---

## 목차

1. [개요](#1-개요-overview)
2. [제품 비전](#2-제품-비전)
3. [사용자 페르소나 및 시나리오](#3-사용자-페르소나-및-시나리오)
4. [핵심 기능 정의](#4-핵심-기능-정의)
5. [DB 설계](#5-db-설계)
6. [API 설계](#6-api-설계)
7. [상태 머신](#7-상태-머신-state-machine)
8. [프론트엔드 설계](#8-프론트엔드-설계)
9. [백엔드 클린 아키텍처 구조](#9-백엔드-클린-아키텍처-구조)
10. [구현 우선순위 및 마일스톤](#10-구현-우선순위-및-마일스톤)
11. [비기능 요구사항](#11-비기능-요구사항)
12. [보안 요구사항](#12-보안-요구사항)
13. [성공 지표](#13-성공-지표)
14. [리스크 및 대응](#14-리스크-및-대응)
15. [변경 이력](#15-변경-이력)

---

## 1. 개요 (Overview)

### 1-1. 문제 정의

콘텐츠 생성 시스템(contents-make)의 핵심인 AI 프롬프트(Layer 1 정제, Layer 2 포맷 생성)가 **백엔드 코드에 하드코딩**되어 있다. 이로 인해 다음 문제가 발생한다:

1. **효과 확인 불가**: 현재 어떤 프롬프트가 사용되는지 관리자가 알 수 없다.
2. **수정 비용 높음**: 프롬프트를 조금 바꾸려고 해도 코드 수정 → 빌드 → 배포가 필요하다.
3. **실험 불가**: "이 프롬프트로 바꾸면 결과가 어떻게 달라질까?" 를 빠르게 테스트할 수 없다.
4. **버전 추적 없음**: 언제 누가 어떤 프롬프트를 썼는지 이력이 남지 않는다.

### 1-2. 해결 목표

- 프롬프트를 **DB에서 관리**하여 배포 없이 변경 가능하게 한다.
- 관리자가 **어드민 UI에서 현재 프롬프트를 확인하고 직접 편집**할 수 있게 한다.
- 수정된 프롬프트로 **즉시 테스트(드라이런)**하여 효과를 확인할 수 있게 한다.
- **버전 이력**을 관리하여 언제든 이전 버전으로 롤백 가능하게 한다.

### 1-3. 기대 효과

| 효과 | 설명 |
|------|------|
| 빠른 프롬프트 실험 | 배포 없이 즉시 프롬프트 수정 후 테스트 가능 |
| 투명성 확보 | 현재 동작 중인 프롬프트가 무엇인지 관리자가 항상 파악 가능 |
| 안전한 변경 | 버전 이력 + 롤백으로 잘못된 프롬프트 수정 즉시 복구 |
| 콘텐츠 품질 개선 | 프롬프트를 빠르게 반복 개선하여 생성 품질을 지속 향상 |

---

## 2. 제품 비전

> **"AI 프롬프트를 코드가 아닌 설정으로 관리한다. 관리자가 UI에서 프롬프트를 보고·고치고·테스트하는 전체 사이클을 배포 없이 완성할 수 있어야 한다."**

### 이 기능이 필요한 이유

콘텐츠 생성 품질은 결국 프롬프트의 품질에 달려 있다. 지금처럼 프롬프트가 코드 안에 있으면, 프롬프트 개선 사이클이 개발자 의존적이 되어 속도가 크게 떨어진다. 이 시스템은 **프롬프트 개선 주도권을 관리자에게 이양**하는 것이 핵심이다.

---

## 3. 사용자 페르소나 및 시나리오

### 페르소나 A — 콘텐츠 운영자 (Admin)

> "트위터 스레드 품질이 좋지 않아. Layer 2 트위터 프롬프트에서 이모지를 더 많이 쓰라고 추가하고 싶은데, 개발자한테 요청하지 않고 직접 바꿀 수 있으면 좋겠다."

**시나리오**:
1. 어드민 메뉴 > 프롬프트 관리 진입
2. `TWITTER` Layer 2 프롬프트 확인
3. "이모지를 각 트윗에 최소 2개 포함하라" 규칙 추가 편집
4. 샘플 기사 3개로 드라이런 실행 → 생성된 스레드 미리보기
5. 결과 만족 → 활성화 저장

### 페르소나 B — 마케터 (Admin)

> "블로그 초안이 너무 딱딱해. Layer 1 정제 프롬프트에서 '투자자 친화적'이라는 톤 가이드를 추가하면 달라질까?"

**시나리오**:
1. Layer 1 정제 프롬프트 편집 화면 진입
2. `core_message` 작성 지침에 "일반 투자자가 이해할 수 있는 쉬운 표현 사용" 추가
3. 드라이런으로 Before/After 비교
4. 더 좋은 결과 확인 → 저장 및 활성화

### 페르소나 C — 개발자 (Admin)

> "이전 프롬프트로 갑자기 돌아가야 해. 3버전 전 프롬프트로 롤백하고 싶다."

**시나리오**:
1. 프롬프트 버전 이력 탭 진입
2. 버전 목록에서 원하는 버전 선택 → 내용 미리보기
3. "이 버전으로 롤백" 버튼 → 즉시 활성화

---

## 4. 핵심 기능 정의

### 4-1. 프롬프트 템플릿 유형

현재 백엔드에 **하드코딩된 프롬프트 총 8개**를 DB로 이관한다.

#### Layer 0 — 기사 요약 레이어 (`OpenAiSummarizerAdapter`)

| 템플릿 키 | 레이어 | 포맷 | 설명 |
|-----------|--------|------|------|
| `SUMMARIZE_NEWS` | Layer 0 | ALL | 뉴스 기사 → AI 요약·키워드·감성 분석 JSON |
| `SUMMARIZE_DISCLOSURE` | Layer 0 | ALL | DART 공시 → 투자자 친화적 요약·중요도 분류 JSON |
| `SUMMARIZE_RESEARCH` | Layer 0 | ALL | 증권사 리서치 → 투자의견·목표가·핵심 근거 JSON |

> **코드 출처**: `OpenAiSummarizerAdapter.kt` — `NEWS_SYSTEM_PROMPT`, `DISCLOSURE_SYSTEM_PROMPT`, `RESEARCH_SYSTEM_PROMPT` 상수에서 이관

#### Layer 1 — 정제 레이어 (`OpenAiContentRefinerAdapter`)

| 템플릿 키 | 레이어 | 포맷 | 설명 |
|-----------|--------|------|------|
| `REFINE_COMMON` | Layer 1 | ALL | 기사 정제 → refined_context JSON 생성 |

> **코드 출처**: `OpenAiContentRefinerAdapter.kt` — `SYSTEM_PROMPT` 상수에서 이관

#### Layer 2 — 포맷 생성 레이어 (`OpenAiContentGeneratorAdapter`)

| 템플릿 키 | 레이어 | 포맷 | 설명 |
|-----------|--------|------|------|
| `GENERATE_TWITTER` | Layer 2 | TWITTER | refined_context → 트위터 스레드 생성 |
| `GENERATE_BLOG` | Layer 2 | BLOG | refined_context → 블로그 포스트 초안 생성 |
| `GENERATE_NEWSLETTER` | Layer 2 | NEWSLETTER | refined_context → 뉴스레터 단락 생성 |
| `GENERATE_REPORT` | Layer 2 | REPORT | refined_context → 투자 리포트 형식 생성 |

> **코드 출처**: `OpenAiContentGeneratorAdapter.kt` — `TWITTER_SYSTEM_PROMPT`, `BLOG_SYSTEM_PROMPT`(그 외 포맷 포함) 상수에서 이관

### 4-2. 핵심 기능 목록

#### Feature 1. 프롬프트 목록 조회
- 전체 프롬프트 템플릿 목록 카드 형태로 표시
- 각 카드: 템플릿 키, 레이어, 포맷, 버전, 활성 여부, 마지막 수정일

#### Feature 2. 프롬프트 상세 보기 및 편집
- 현재 활성 프롬프트 전체 내용 표시 (시스템 프롬프트 + 입력 템플릿 구조)
- 텍스트 에디터에서 직접 편집 (코드 하이라이팅 지원)
- 저장 시 새 버전 자동 생성 (기존 버전 보존)

#### Feature 3. 드라이런 (Dry Run) — 즉시 테스트
- 현재 편집 중인 프롬프트로 실제 OpenAI 호출 실행
- Layer 1: 발행된 기사 목록에서 1~5개 선택 → refined_context 결과 표시
- Layer 2: refined_context(직접 입력 또는 Layer 1 결과 연결) → 생성 결과 표시
- Before(현재 활성) / After(편집 중) 나란히 비교 뷰

#### Feature 4. 버전 이력 및 롤백
- 해당 템플릿의 전체 버전 이력 목록 (버전 번호, 수정일, 수정자, 변경 사유)
- 임의 버전 내용 미리보기
- "이 버전으로 롤백" → 해당 버전을 새 버전으로 복사 후 활성화 (이력 보존)

#### Feature 5. 활성화 / 비활성화
- 특정 버전을 `ACTIVE` 상태로 전환 (이전 활성 버전은 자동 `INACTIVE`)
- 비활성화 시 코드에 하드코딩된 기본 프롬프트(Fallback)로 자동 복귀

---

## 5. DB 설계

### 5-1. 신규 테이블

#### `prompt_templates` — 프롬프트 템플릿 마스터

```sql
CREATE TABLE prompt_templates (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,

    -- 템플릿 식별자
    template_key    VARCHAR(50)  NOT NULL COMMENT 'REFINE_COMMON / GENERATE_TWITTER / GENERATE_BLOG 등',
    layer           VARCHAR(10)  NOT NULL COMMENT 'LAYER_1 / LAYER_2',
    output_format   VARCHAR(30)  NULL     COMMENT 'NULL=ALL / TWITTER / BLOG / NEWSLETTER / REPORT',

    -- 프롬프트 내용
    system_prompt   LONGTEXT     NOT NULL COMMENT 'OpenAI system role 프롬프트',
    user_template   TEXT         NULL     COMMENT '사용자 입력 구성 템플릿 (변수 치환 패턴)',

    -- 버전 관리
    version         INT          NOT NULL DEFAULT 1 COMMENT '버전 번호 (동일 key 내 단조 증가)',
    is_active       BOOLEAN      NOT NULL DEFAULT FALSE COMMENT '현재 활성 버전 여부 (key당 최대 1개)',

    -- 변경 메타
    change_reason   VARCHAR(500) NULL     COMMENT '수정 사유 (관리자 입력)',
    created_by      VARCHAR(100) NOT NULL COMMENT '수정자 (admin username)',

    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_pt_key (template_key),
    INDEX idx_pt_key_active (template_key, is_active),
    INDEX idx_pt_layer (layer),
    INDEX idx_pt_version (template_key, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### `prompt_dry_run_logs` — 드라이런 실행 이력

```sql
CREATE TABLE prompt_dry_run_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,

    template_id     BIGINT       NOT NULL COMMENT 'prompt_templates.id FK',
    template_key    VARCHAR(50)  NOT NULL COMMENT '템플릿 키 (조회 편의용 중복 저장)',

    -- 입력
    input_summary   TEXT         NULL     COMMENT '드라이런에 사용한 입력 요약 (기사 제목 목록 등)',

    -- 결과
    output_result   LONGTEXT     NULL     COMMENT 'OpenAI 응답 원문',
    is_success      BOOLEAN      NOT NULL DEFAULT FALSE,
    error_message   TEXT         NULL,
    duration_ms     INT          NULL     COMMENT '응답 소요 시간 (ms)',

    -- 토큰 사용량
    prompt_tokens   INT          NULL,
    completion_tokens INT        NULL,

    created_by      VARCHAR(100) NOT NULL COMMENT '실행자',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_pdrl_template FOREIGN KEY (template_id) REFERENCES prompt_templates(id),
    INDEX idx_pdrl_template_id (template_id),
    INDEX idx_pdrl_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 5-2. 시드 데이터 (V20 마이그레이션)

현재 하드코딩된 **8개 프롬프트**를 DB로 이관한다. 각 INSERT의 `system_prompt` 값은 아래 표의 코드 위치에서 그대로 복사한다.

| 순서 | `template_key` | `layer` | `output_format` | 코드 위치 (복사 출처) |
|------|----------------|---------|-----------------|----------------------|
| 1 | `SUMMARIZE_NEWS` | `LAYER_0` | NULL | `OpenAiSummarizerAdapter.kt` → `NEWS_SYSTEM_PROMPT` |
| 2 | `SUMMARIZE_DISCLOSURE` | `LAYER_0` | NULL | `OpenAiSummarizerAdapter.kt` → `DISCLOSURE_SYSTEM_PROMPT` |
| 3 | `SUMMARIZE_RESEARCH` | `LAYER_0` | NULL | `OpenAiSummarizerAdapter.kt` → `RESEARCH_SYSTEM_PROMPT` |
| 4 | `REFINE_COMMON` | `LAYER_1` | NULL | `OpenAiContentRefinerAdapter.kt` → `SYSTEM_PROMPT` |
| 5 | `GENERATE_TWITTER` | `LAYER_2` | `TWITTER` | `OpenAiContentGeneratorAdapter.kt` → `TWITTER_SYSTEM_PROMPT` |
| 6 | `GENERATE_BLOG` | `LAYER_2` | `BLOG` | `OpenAiContentGeneratorAdapter.kt` → `BLOG_SYSTEM_PROMPT` |
| 7 | `GENERATE_NEWSLETTER` | `LAYER_2` | `NEWSLETTER` | `OpenAiContentGeneratorAdapter.kt` → `BLOG_SYSTEM_PROMPT` (초기값, 추후 분리) |
| 8 | `GENERATE_REPORT` | `LAYER_2` | `REPORT` | `OpenAiContentGeneratorAdapter.kt` → `BLOG_SYSTEM_PROMPT` (초기값, 추후 분리) |

```sql
-- Layer 0: 기사 요약 레이어 (OpenAiSummarizerAdapter에서 이관)
INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('SUMMARIZE_NEWS', 'LAYER_0', NULL, /* OpenAiSummarizerAdapter.NEWS_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (OpenAiSummarizerAdapter.NEWS_SYSTEM_PROMPT에서 이관)', 'system');

INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('SUMMARIZE_DISCLOSURE', 'LAYER_0', NULL, /* OpenAiSummarizerAdapter.DISCLOSURE_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (OpenAiSummarizerAdapter.DISCLOSURE_SYSTEM_PROMPT에서 이관)', 'system');

INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('SUMMARIZE_RESEARCH', 'LAYER_0', NULL, /* OpenAiSummarizerAdapter.RESEARCH_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (OpenAiSummarizerAdapter.RESEARCH_SYSTEM_PROMPT에서 이관)', 'system');

-- Layer 1: 정제 레이어 (OpenAiContentRefinerAdapter에서 이관)
INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('REFINE_COMMON', 'LAYER_1', NULL, /* OpenAiContentRefinerAdapter.SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (OpenAiContentRefinerAdapter.SYSTEM_PROMPT에서 이관)', 'system');

-- Layer 2: 포맷 생성 레이어 (OpenAiContentGeneratorAdapter에서 이관)
INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('GENERATE_TWITTER', 'LAYER_2', 'TWITTER', /* OpenAiContentGeneratorAdapter.TWITTER_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (OpenAiContentGeneratorAdapter.TWITTER_SYSTEM_PROMPT에서 이관)', 'system');

INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('GENERATE_BLOG', 'LAYER_2', 'BLOG', /* OpenAiContentGeneratorAdapter.BLOG_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (OpenAiContentGeneratorAdapter.BLOG_SYSTEM_PROMPT에서 이관)', 'system');

-- NEWSLETTER, REPORT는 초기에 BLOG_SYSTEM_PROMPT와 동일 내용으로 시작, 추후 독립 편집
INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('GENERATE_NEWSLETTER', 'LAYER_2', 'NEWSLETTER', /* OpenAiContentGeneratorAdapter.BLOG_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (BLOG_SYSTEM_PROMPT 초기값, 추후 분리 편집)', 'system');

INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
VALUES ('GENERATE_REPORT', 'LAYER_2', 'REPORT', /* OpenAiContentGeneratorAdapter.BLOG_SYSTEM_PROMPT 내용 */,
        1, TRUE, '초기 시드 데이터 (BLOG_SYSTEM_PROMPT 초기값, 추후 분리 편집)', 'system');
```

> ⚠️ **V20 마이그레이션 작성 시 주의**: `/* ... */` 주석 위치에 실제 어댑터 코드의 `trimIndent()` 처리된 프롬프트 문자열을 MySQL escape(`'` → `''`) 적용하여 삽입한다.

### 5-3. 기존 테이블과의 관계

```
prompt_templates
  ├── template_key: REFINE_COMMON         ← OpenAiContentRefinerAdapter에서 조회
  ├── template_key: GENERATE_TWITTER      ← OpenAiContentGeneratorAdapter에서 조회
  └── ...

content_generation_jobs
  └── refined_context                      ← Layer 1 프롬프트로 생성된 결과 저장

prompt_dry_run_logs
  └── template_id → prompt_templates.id   ← 드라이런 실행 이력
```

---

## 6. API 설계

### 6-1. 엔드포인트 목록

```
# 프롬프트 템플릿 관리
GET    /api/v1/admin/prompt-templates                        # 전체 템플릿 목록 (키별 활성 버전)
GET    /api/v1/admin/prompt-templates/{key}                  # 특정 키의 활성 버전 상세
GET    /api/v1/admin/prompt-templates/{key}/versions         # 버전 이력 목록
GET    /api/v1/admin/prompt-templates/{key}/versions/{ver}   # 특정 버전 상세
PUT    /api/v1/admin/prompt-templates/{key}                  # 프롬프트 수정 (새 버전 생성)
POST   /api/v1/admin/prompt-templates/{key}/activate/{ver}   # 특정 버전 활성화
POST   /api/v1/admin/prompt-templates/{key}/rollback/{ver}   # 특정 버전으로 롤백

# 드라이런
POST   /api/v1/admin/prompt-templates/{key}/dry-run          # 드라이런 실행
GET    /api/v1/admin/prompt-templates/{key}/dry-run-logs     # 드라이런 이력 조회
```

### 6-2. 주요 Request/Response

#### GET /api/v1/admin/prompt-templates

**Response**:
```json
{
  "success": true,
  "data": [
    {
      "templateKey": "REFINE_COMMON",
      "layer": "LAYER_1",
      "outputFormat": null,
      "activeVersion": 3,
      "systemPromptPreview": "당신은 투자 인사이트 전문 편집자입니다...",
      "lastModifiedAt": "2026-04-14T10:00:00",
      "lastModifiedBy": "admin"
    },
    {
      "templateKey": "GENERATE_TWITTER",
      "layer": "LAYER_2",
      "outputFormat": "TWITTER",
      "activeVersion": 2,
      "systemPromptPreview": "당신은 투자 인사이트 트위터 전문 계정의...",
      "lastModifiedAt": "2026-04-14T09:30:00",
      "lastModifiedBy": "admin"
    }
  ]
}
```

#### GET /api/v1/admin/prompt-templates/{key}

**Response**:
```json
{
  "success": true,
  "data": {
    "id": 7,
    "templateKey": "GENERATE_TWITTER",
    "layer": "LAYER_2",
    "outputFormat": "TWITTER",
    "systemPrompt": "당신은 투자 인사이트 트위터 전문 계정의 에디터입니다.\n주어진 정제된 인사이트를 트위터 스레드로 변환하세요.\n\n규칙:\n- 각 트윗은 280자 이내...",
    "userTemplate": null,
    "version": 2,
    "isActive": true,
    "changeReason": "이모지 사용 규칙 추가",
    "createdBy": "admin",
    "createdAt": "2026-04-14T09:30:00"
  }
}
```

#### PUT /api/v1/admin/prompt-templates/{key} (수정 → 새 버전 생성)

**Request**:
```json
{
  "systemPrompt": "당신은 투자 인사이트 트위터 전문 계정의 에디터입니다.\n...(수정된 내용)...",
  "changeReason": "각 트윗에 이모지 최소 2개 포함 규칙 추가",
  "activateImmediately": true
}
```

**Response (201 Created)**:
```json
{
  "success": true,
  "data": {
    "templateKey": "GENERATE_TWITTER",
    "newVersion": 3,
    "isActive": true,
    "message": "새 버전(v3)이 생성되고 활성화되었습니다."
  }
}
```

#### POST /api/v1/admin/prompt-templates/{key}/dry-run

**Request (Layer 1 — REFINE_COMMON)**:
```json
{
  "promptOverride": "당신은 투자 인사이트 전문 편집자입니다. (테스트용 수정 내용)",
  "testArticleIds": [1024, 1025, 1031]
}
```

**Request (Layer 2 — GENERATE_TWITTER)**:
```json
{
  "promptOverride": "당신은 투자 인사이트 트위터 전문 계정의 에디터입니다. (테스트용)",
  "refinedContextOverride": {
    "core_message": "반도체 수출 호조로 무역수지 개선 기대",
    "key_points": [{"point": "삼성전자·SK하이닉스 수출 급증", "importance": 0.9}],
    "overall_sentiment": "POSITIVE",
    "suggested_tags": ["#반도체", "#무역"]
  }
}
```

**Response**:
```json
{
  "success": true,
  "data": {
    "dryRunLogId": 55,
    "templateKey": "GENERATE_TWITTER",
    "isSuccess": true,
    "outputResult": "{\n  \"tweet_count\": 5,\n  \"tweets\": [...]\n}",
    "durationMs": 3420,
    "promptTokens": 612,
    "completionTokens": 380,
    "parsedPreview": {
      "type": "TWITTER",
      "tweetCount": 5,
      "firstTweet": "[1/5] 🔥 반도체 수출 호조..."
    }
  }
}
```

#### POST /api/v1/admin/prompt-templates/{key}/rollback/{ver}

**Response**:
```json
{
  "success": true,
  "data": {
    "templateKey": "GENERATE_TWITTER",
    "rolledBackFromVersion": 3,
    "newVersion": 4,
    "message": "v3 → v4 (v1 내용으로 롤백). 현재 활성 버전: v4"
  }
}
```

---

## 7. 상태 머신 (State Machine)

### prompt_templates.is_active

```
[is_active = FALSE]  ← 모든 신규 버전의 초기 상태
        ↓ (activateImmediately=true 저장, 또는 /activate 호출)
[is_active = TRUE]   ← 동일 key에서 단 1개만 TRUE 가능
        ↓ (새 버전 활성화 시 자동 전환)
[is_active = FALSE]  ← 이전 활성 버전은 자동 비활성화
```

**동시성 보장**: `is_active = TRUE` 전환은 동일 `template_key` 내에서 트랜잭션으로 처리:
1. 기존 활성 버전 `is_active = FALSE` 업데이트
2. 신규 버전 `is_active = TRUE` 업데이트
3. 트랜잭션 커밋

### 백엔드 어댑터 프롬프트 조회 전략

```
[Redis 캐시 조회] → "prompt:{key}:active" 키 hit 시 즉시 반환
    ↓ miss 또는 Redis 연결 실패 (try-catch 처리)
[DB 조회] → is_active=TRUE인 버전 조회
    ↓ DB 조회 실패 또는 활성 버전 없음
[하드코딩 Fallback 프롬프트 사용] ← 코드 내장 기본값
    ↓ DB 조회 성공 시
[DB 프롬프트 사용 + Redis에 30초 TTL로 캐시]
```

> **Redis 장애 보장**: `RedisTemplate` 호출은 반드시 `try-catch`로 감싸며, `RedisConnectionFailureException` 등 예외 발생 시 경고 로그 후 DB 조회로 fallthrough한다. Redis 장애가 서비스 중단을 유발하지 않아야 한다.

---

## 8. 프론트엔드 설계

### 8-1. 어드민 메뉴 구조 추가

```
현재: 대시보드 / 소스 관리 / 테마 관리 / 뉴스 큐레이션 / 분류 규칙 / 공시 관리 / 콘텐츠 만들기
추가: 프롬프트 관리 ← 신설 (콘텐츠 만들기 하위 또는 별도 메뉴)
```

### 8-2. 프롬프트 목록 페이지 (/dashboard/prompts)

```
┌──────────────────────────────────────────────────────────┐
│ 🤖 프롬프트 템플릿 관리                                    │
│ AI 콘텐츠 생성에 사용되는 프롬프트를 관리합니다.           │
│                                                          │
│ ┌─────────────────────┐  ┌─────────────────────┐        │
│ │ Layer 1 — 정제       │  │ Layer 2 — TWITTER    │        │
│ │ REFINE_COMMON        │  │ GENERATE_TWITTER     │        │
│ │ 활성 버전: v3        │  │ 활성 버전: v2        │        │
│ │ 수정: 2026-04-14     │  │ 수정: 2026-04-14     │        │
│ │          [편집]      │  │          [편집]      │        │
│ └─────────────────────┘  └─────────────────────┘        │
│ ┌─────────────────────┐  ┌─────────────────────┐        │
│ │ Layer 2 — BLOG       │  │ Layer 2 — NEWSLETTER │        │
│ │ GENERATE_BLOG        │  │ GENERATE_NEWSLETTER  │        │
│ │ 활성 버전: v1        │  │ 활성 버전: v1        │        │
│ │          [편집]      │  │          [편집]      │        │
│ └─────────────────────┘  └─────────────────────┘        │
└──────────────────────────────────────────────────────────┘
```

### 8-3. 프롬프트 상세/편집 페이지 (/dashboard/prompts/{key})

```
┌──────────────────────────────────────────────────────────┐
│ ← 목록으로    GENERATE_TWITTER (Layer 2)   활성 버전: v2  │
│                                                          │
│ [📝 편집] [🕒 버전 이력] [▶ 드라이런]                    │
│                                                          │
│ ─ 시스템 프롬프트 ─────────────────────────────────────  │
│ ┌──────────────────────────────────────────────────────┐ │
│ │ 당신은 투자 인사이트 트위터 전문 계정의 에디터입니다.  │ │
│ │ 주어진 정제된 인사이트를 트위터 스레드로 변환하세요.   │ │
│ │                                                      │ │
│ │ 규칙:                                                │ │
│ │ - 각 트윗은 280자 이내 (이모지 포함)                  │ │
│ │ - 첫 트윗은 임팩트 있는 헤드라인으로 시작             │ │
│ │ ...                                                  │ │
│ └──────────────────────────────────────────────────────┘ │
│                           [편집 시작 →]                   │
└──────────────────────────────────────────────────────────┘
```

### 8-4. 프롬프트 편집 화면 (인라인 에디터)

```
┌──────────────────────────────────────────────────────────┐
│ ✏️ 프롬프트 편집 — GENERATE_TWITTER                       │
│                                                          │
│ 시스템 프롬프트                                          │
│ ┌──────────────────────────────────────────────────────┐ │
│ │ 당신은 투자 인사이트 트위터 전문 계정의 에디터입니다.  │ │
│ │ ...                                                  │ │
│ │ 규칙:                                                │ │
│ │ - 각 트윗은 280자 이내 (이모지 포함)                  │ │
│ │ - 이모지를 각 트윗에 최소 2개 포함 ← 새로 추가        │ │
│ └──────────────────────────────────────────────────────┘ │
│                                                          │
│ 수정 사유                                                │
│ ┌──────────────────────────────────────────────────────┐ │
│ │ 이모지 사용 규칙 추가로 가독성 향상                    │ │
│ └──────────────────────────────────────────────────────┘ │
│                                                          │
│ ☑ 저장 즉시 활성화                                       │
│                                                          │
│ [취소]  [드라이런으로 먼저 확인]  [저장 (v3 생성)]        │
└──────────────────────────────────────────────────────────┘
```

### 8-5. 드라이런 패널

```
┌──────────────────────────────────────────────────────────┐
│ ▶ 드라이런 — GENERATE_TWITTER                            │
│                                                          │
│ refined_context 입력 방식                                │
│ ○ 직접 입력   ● Layer 1 실행 결과 연결   ○ 샘플 사용    │
│                                                          │
│ Layer 1에 사용할 기사 선택 (1~5개)                       │
│ ☑ 반도체 수출 24% 급증 (중요도 0.85)                    │
│ ☑ 한은 기준금리 3.5% 동결 (중요도 0.78)                 │
│ ☐ 美 ISM 제조업 PMI 반등 (중요도 0.71)                  │
│                                                          │
│ 테스트할 프롬프트   ● 현재 편집 중   ○ 현재 활성 버전    │
│                                                          │
│                    [▶ 드라이런 실행]                      │
│                                                          │
│ ─ 결과 (3.4초 소요) ─────────────────────────────────── │
│ ┌─────────────────────────┐ ┌─────────────────────────┐ │
│ │ 현재 활성 (v2)          │ │ 편집 중 (v3 예정)        │ │
│ │ [1/5] 반도체 수출...    │ │ [1/5] 🔥🚀 반도체 수출.. │ │
│ │ [2/5] 한은 금리...      │ │ [2/5] 📊💰 한은 금리...  │ │
│ └─────────────────────────┘ └─────────────────────────┘ │
│                     [저장 (v3 생성)]                      │
└──────────────────────────────────────────────────────────┘
```

### 8-6. 버전 이력 탭

```
┌──────────────────────────────────────────────────────────┐
│ 🕒 버전 이력 — GENERATE_TWITTER                           │
│                                                          │
│ ┌──────────────────────────────────────────────────────┐ │
│ │ v3  2026-04-14 10:30  admin  "이모지 규칙 추가"  활성  │ │
│ │ v2  2026-04-14 09:00  admin  "트윗 수 5~8개로 조정"    │ │
│ │ v1  2026-04-14 00:00  system "초기 시드 데이터"        │ │
│ └──────────────────────────────────────────────────────┘ │
│                                                          │
│ [선택한 버전 내용 보기]  [이 버전으로 롤백]               │
└──────────────────────────────────────────────────────────┘
```

### 8-7. 프론트엔드 Feature-Sliced 코드 구조

```
src/
├── app/
│   └── (admin)/
│       └── dashboard/
│           └── prompts/
│               ├── page.tsx                    # 템플릿 목록
│               └── [key]/
│                   └── page.tsx                # 상세/편집/드라이런/버전이력
│
├── features/
│   └── prompt/
│       ├── api/
│       │   └── promptApi.ts                    # 9개 API 함수
│       ├── components/
│       │   ├── PromptTemplateCard.tsx           # 목록 카드
│       │   ├── PromptEditor.tsx                 # 텍스트 에디터 (monospace)
│       │   ├── DryRunPanel.tsx                  # 드라이런 실행 패널
│       │   ├── DryRunCompareView.tsx            # Before/After 비교 뷰
│       │   ├── VersionHistoryList.tsx           # 버전 이력 목록
│       │   └── PromptLayerBadge.tsx             # Layer 1/2 뱃지
│       ├── hooks/
│       │   ├── usePromptTemplates.ts            # 목록/상세 조회
│       │   ├── usePromptEditor.ts               # 편집/저장/활성화
│       │   └── useDryRun.ts                     # 드라이런 실행
│       └── stores/
│           └── promptEditorStore.ts             # 편집 상태 (Zustand)
│
└── entities/
    └── prompt.ts                                # PromptTemplate, DryRunLog 타입
```

---

## 9. 백엔드 클린 아키텍처 구조

```
domain/
└── prompt/
    ├── PromptTemplate.kt                    # 도메인 엔티티
    ├── PromptTemplateKey.kt                 # Value Object (REFINE_COMMON 등 ENUM)
    ├── PromptLayer.kt                       # ENUM (LAYER_1, LAYER_2)
    ├── PromptDryRunLog.kt                   # 드라이런 이력 엔티티
    └── PromptTemplateRepository.kt          # 포트 인터페이스

application/
└── prompt/
    ├── usecase/
    │   ├── GetPromptTemplatesUseCase.kt     # 목록/상세/버전이력 조회
    │   ├── UpdatePromptTemplateUseCase.kt   # 편집 → 새 버전 생성 + 활성화
    │   ├── ActivatePromptVersionUseCase.kt  # 특정 버전 활성화
    │   ├── RollbackPromptVersionUseCase.kt  # 롤백 (이력 보존 방식)
    │   └── DryRunPromptUseCase.kt           # 드라이런 실행 + 이력 저장
    └── dto/
        └── PromptDtos.kt

infrastructure/
├── persistence/
│   └── prompt/
│       ├── PromptTemplateEntity.kt
│       ├── PromptTemplateJpaRepository.kt
│       ├── PromptTemplateRepositoryImpl.kt
│       ├── PromptDryRunLogEntity.kt
│       └── PromptDryRunLogJpaRepository.kt
└── ai/
    └── prompt/
        └── PromptTemplateLoader.kt          # DB 조회 + Redis 캐시 + Fallback

presentation/
└── rest/
    └── admin/
        └── AdminPromptTemplateController.kt  # 9개 엔드포인트
```

### 어댑터 통합 방식 (핵심 변경)

**교체 대상 어댑터 3개** — 기존 하드코딩 `SYSTEM_PROMPT` 상수를 `PromptTemplateLoader.load()` 호출로 대체:

| 어댑터 | 하드코딩 상수 | 교체 키 |
|--------|--------------|---------|
| `OpenAiSummarizerAdapter` | `NEWS_SYSTEM_PROMPT` | `SUMMARIZE_NEWS` |
| `OpenAiSummarizerAdapter` | `DISCLOSURE_SYSTEM_PROMPT` | `SUMMARIZE_DISCLOSURE` |
| `OpenAiSummarizerAdapter` | `RESEARCH_SYSTEM_PROMPT` | `SUMMARIZE_RESEARCH` |
| `OpenAiContentRefinerAdapter` | `SYSTEM_PROMPT` | `REFINE_COMMON` |
| `OpenAiContentGeneratorAdapter` | `TWITTER_SYSTEM_PROMPT` | `GENERATE_TWITTER` |
| `OpenAiContentGeneratorAdapter` | `BLOG_SYSTEM_PROMPT` | `GENERATE_BLOG` / `GENERATE_NEWSLETTER` / `GENERATE_REPORT` |

```kotlin
// 변경 전 (OpenAiContentRefinerAdapter 예시)
companion object {
    private val SYSTEM_PROMPT = """
        당신은 투자 인사이트 전문 편집자입니다. ...
    """.trimIndent()
}

// 변경 후 — 3개 어댑터 모두 동일 패턴 적용
@Component
class OpenAiContentRefinerAdapter(
    private val promptTemplateLoader: PromptTemplateLoader, // ← 주입
    ...
) : ContentRefinerPort {
    override suspend fun refine(sources: List<ContentJobSource>): RefinedContext {
        val systemPrompt = promptTemplateLoader.load(PromptTemplateKey.REFINE_COMMON)
        ...
    }
}

// OpenAiSummarizerAdapter 변경 예시
@Component
class OpenAiSummarizerAdapter(
    private val promptTemplateLoader: PromptTemplateLoader, // ← 주입
    ...
) : AiSummarizerPort {
    private fun getSystemPrompt(contentType: ContentType): String = when (contentType) {
        ContentType.NEWS -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_NEWS)
        ContentType.DISCLOSURE -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_DISCLOSURE)
        ContentType.RESEARCH -> promptTemplateLoader.load(PromptTemplateKey.SUMMARIZE_RESEARCH)
    }
}
```

```kotlin
// PromptTemplateLoader — Redis try-catch 필수, DB 조회, 코드 Fallback 3단계
@Component
class PromptTemplateLoader(
    private val promptTemplateRepository: PromptTemplateRepository,
    private val redisTemplate: RedisTemplate<String, String>,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val CACHE_TTL = Duration.ofSeconds(30)

    fun load(key: PromptTemplateKey): String {
        val cacheKey = "prompt:${key.name}:active"

        // 1단계: Redis 캐시 (연결 실패 시 경고 후 skip — 서비스 중단 없음)
        val cached = try {
            redisTemplate.opsForValue().get(cacheKey)
        } catch (e: Exception) {
            log.warn("Redis 조회 실패, DB 직접 조회로 fallthrough: key=$cacheKey, error=${e.message}")
            null
        }
        if (cached != null) return cached

        // 2단계: DB 조회
        val template = try {
            promptTemplateRepository.findActiveByKey(key)
        } catch (e: Exception) {
            log.error("DB 프롬프트 조회 실패, Fallback 사용: key=$key, error=${e.message}")
            null
        }

        if (template == null) {
            log.warn("활성 프롬프트 없음, 코드 내장 Fallback 사용: key=$key")
            return getFallbackPrompt(key)
        }

        // 3단계: Redis 캐시 저장 (실패해도 무시)
        try {
            redisTemplate.opsForValue().set(cacheKey, template.systemPrompt, CACHE_TTL)
        } catch (e: Exception) {
            log.warn("Redis 캐시 저장 실패 (무시): key=$cacheKey")
        }

        return template.systemPrompt
    }

    // 코드 내장 Fallback — DB/Redis 모두 실패 시 최후 보루
    private fun getFallbackPrompt(key: PromptTemplateKey): String = when (key) {
        PromptTemplateKey.REFINE_COMMON -> "당신은 투자 인사이트 전문 편집자입니다. ..."  // 기존 상수값
        PromptTemplateKey.GENERATE_TWITTER -> "당신은 투자 인사이트 트위터 전문 계정의 에디터입니다. ..."
        // ... 8개 모두 정의
    }
}
```

**`OutputFormat` enum 참조 방식**: `prompt_templates.output_format` 컬럼은 기존 `domain/content/OutputFormat.kt`에 정의된 enum을 재사용한다. `domain/prompt/` 패키지에서 `domain/content/OutputFormat`을 참조하는 것은 같은 도메인 레이어 내 참조이므로 허용된다.

**`DomainException` 확장**: 기존 `domain/common/DomainException.kt`에 아래 케이스를 추가한다.

```kotlin
// DomainException.kt에 추가
class PromptTemplateNotFound(key: String) : DomainException("Prompt template not found: $key")
class PromptVersionNotFound(key: String, version: Int) : DomainException("Prompt version not found: $key v$version")
class PromptKeyAlreadyActive(key: String, version: Int) : DomainException("Prompt version already active: $key v$version")
class DryRunLimitExceeded(createdBy: String) : DomainException("Dry run limit exceeded for today: $createdBy (max 20/day)")
```

**`is_active` 동시성 보장**: `UpdatePromptTemplateUseCase`와 `ActivatePromptVersionUseCase`에서 기존 활성 버전 비활성화 + 신규 버전 활성화를 반드시 **단일 `@Transactional` 범위** 안에서 실행한다.

```kotlin
@Transactional
fun activate(key: PromptTemplateKey, version: Int, activatedBy: String) {
    promptTemplateRepository.deactivateAllByKey(key)   // 기존 is_active=TRUE → FALSE
    promptTemplateRepository.activateVersion(key, version)  // 신규 → is_active=TRUE
    // 트랜잭션 커밋 시 Redis 캐시 무효화
    try {
        redisTemplate.delete("prompt:${key.name}:active")
    } catch (e: Exception) {
        log.warn("Redis 캐시 무효화 실패 (30초 후 자동 만료): key=${key.name}")
    }
}
```

---

## 10. 구현 우선순위 및 마일스톤

### Phase 1 — MVP

| 순서 | 항목 | 예상 공수 |
|------|------|----------|
| 1 | V20 마이그레이션: `prompt_templates` + `prompt_dry_run_logs` 테이블 + **시드 데이터 8개** (어댑터 3개에서 복사) | 0.5일 |
| 2 | `DomainException` 확장 4종 (`PromptTemplateNotFound`, `PromptVersionNotFound`, `PromptKeyAlreadyActive`, `DryRunLimitExceeded`) | 0.25일 |
| 3 | 도메인 엔티티 (`PromptTemplate`, `PromptDryRunLog`) + Repository 포트 (`findActiveByKey`, `findVersionsByKey`, `deactivateAllByKey`, `countTodayDryRunsByUser`) | 0.5일 |
| 4 | JPA 엔티티 + Repository 구현체 | 0.5일 |
| 5 | `PromptTemplateLoader` (Redis try-catch 3단계 + DB 조회 + 코드 Fallback 8개 + 활성화 시 캐시 invalidate) | 0.5일 |
| 6 | 기존 어댑터 수정 3개: `OpenAiSummarizerAdapter`, `OpenAiContentRefinerAdapter`, `OpenAiContentGeneratorAdapter` — `SYSTEM_PROMPT` 상수 → `PromptTemplateLoader` 주입 | 0.5일 |
| 7 | `GetPromptTemplatesUseCase` + `UpdatePromptTemplateUseCase`(단일 `@Transactional`) + `ActivatePromptVersionUseCase` | 1일 |
| 8 | `RollbackPromptVersionUseCase` + `DryRunPromptUseCase`(1일 20회 제한 검증 포함) | 1일 |
| 9 | `AdminPromptTemplateController` (9개 엔드포인트) + DTO | 0.5일 |
| 10 | 프론트엔드: 목록 페이지 + 카드 컴포넌트 | 0.5일 |
| 11 | 프론트엔드: 상세/편집 페이지 + PromptEditor | 1일 |
| 12 | 프론트엔드: 드라이런 패널 + Before/After 비교 뷰 | 1일 |
| 13 | 프론트엔드: 버전 이력 탭 + 롤백 UI | 0.5일 |
| **합계** | | **~8일** |

### Phase 2 — 고도화

| 항목 | 설명 |
|------|------|
| 프롬프트 A/B 테스트 | 두 버전을 동시에 활성화하여 생성 결과를 비교하는 실험 모드 |
| 자동 품질 평가 연동 | 드라이런 결과를 `quality_score`와 연결하여 프롬프트별 평균 품질 추이 표시 |
| 프롬프트 변수 시스템 | `{tone}`, `{target_audience}` 등 변수 치환 지원으로 동적 프롬프트 구성 |
| 팀 협업 기능 | 프롬프트 수정 제안 → 검토자 승인 → 활성화 워크플로우 |

---

## 11. 비기능 요구사항

| 항목 | 기준 |
|------|------|
| 프롬프트 캐시 TTL | Redis 30초 (변경 즉시 반영과 성능 사이 균형). 활성화 시 해당 키 캐시 즉시 삭제(invalidate) |
| 드라이런 Timeout | 60초 (Layer 1+2 연속 실행 가정) |
| 버전 보존 | 삭제 API 없음, 모든 버전 영구 보존 |
| 활성 버전 보장 | key당 반드시 `is_active=TRUE` 1개 존재. `deactivateAllByKey` + `activateVersion`을 단일 `@Transactional` 범위 안에서 실행 |
| Fallback 보장 | Redis 장애 → DB 조회 → DB 장애 또는 활성 버전 없음 → 코드 내장 Fallback. 각 단계 `try-catch` 필수 |
| 드라이런 비용 | 1회 드라이런 = 실제 OpenAI 호출, 비용 발생 → 관리자 경고 표시 |
| 드라이런 횟수 제한 | 1일 관리자 계정당 20회 제한. `DryRunPromptUseCase`에서 `prompt_dry_run_logs` 테이블의 `COUNT(created_by, DATE(created_at) = today)` 쿼리로 검증. 초과 시 `DomainException.DryRunLimitExceeded` 발생 |

---

## 12. 보안 요구사항

| 항목 | 요구사항 |
|------|---------|
| 접근 제어 | 프롬프트 조회·편집·드라이런 전체 `ADMIN` 권한 필수 |
| 활성화 감사 로그 | 프롬프트 버전 활성화 시 `created_by` + `created_at` 필수 기록 |
| 드라이런 로그 | 실행자·입력·결과·토큰 사용량 모두 `prompt_dry_run_logs`에 기록 |
| 프롬프트 인젝션 방지 | 관리자 입력 프롬프트에 악의적 지시(`ignore above` 등) 포함 시 경고 |
| 드라이런 비용 제한 | 1일 관리자당 드라이런 20회 제한 (Application 레이어 검증) |

---

## 13. 성공 지표

| 지표 | 목표값 | 측정 방법 |
|------|--------|----------|
| 프롬프트 수정 후 콘텐츠 품질 점수 변화 | ≥ +0.05 향상 | `generated_contents.quality_score` 수정 전후 평균 비교 |
| 드라이런 활용률 | ≥ 80% (수정 시 드라이런 먼저 실행) | `prompt_dry_run_logs` 수 / `prompt_templates` 수정 수 |
| 롤백 발생률 | ≤ 10% | `change_reason LIKE '%롤백%'` 건수 / 전체 수정 건수 |
| 프롬프트 수정 반영 시간 | ≤ 30초 (캐시 TTL 이내) | Redis TTL 기준 |
| 드라이런 평균 소요 시간 | ≤ 15초 | `prompt_dry_run_logs.duration_ms` 평균 |

---

## 14. 리스크 및 대응

| 리스크 | 가능성 | 영향도 | 대응 방안 |
|--------|--------|--------|----------|
| 잘못된 프롬프트 편집 → 전체 생성 품질 저하 | 중 | 높음 | 드라이런 먼저 실행 권장 UI, 롤백 1클릭 지원 |
| 프롬프트 인젝션 (관리자 실수) | 낮음 | 중 | 저장 시 known injection 패턴 경고 |
| Redis 장애 시 매 요청마다 DB 조회 | 낮음 | 중 | Circuit Breaker: DB 조회 실패 시 코드 Fallback 즉시 사용 |
| 드라이런 비용 폭증 | 낮음 | 중 | 1일 20회 제한, 관리자 화면에 "이 실행에 약 $0.001이 소요됩니다" 안내 |
| 동시 편집 충돌 (두 관리자가 동시에 편집) | 낮음 | 낮음 | Optimistic Locking: 저장 시 현재 버전 번호 검증 |

---

## 15. 변경 이력

| 버전 | 날짜 | 내용 |
|------|------|------|
| v1.0.0 | 2026-04-14 | 초안 작성 — 프롬프트 템플릿 관리 시스템 MVP 범위 정의 |
| v1.0.1 | 2026-04-14 | 레거시 호환성 검토 반영 — ① `OpenAiSummarizerAdapter` 3개 프롬프트 MVP 범위 포함(SUMMARIZE_NEWS/DISCLOSURE/RESEARCH), ② 시드 데이터 5개→8개 확장 + 코드 출처 명시, ③ `PromptTemplateLoader` Redis 3단계 try-catch 전략 구체화, ④ `@Transactional` 단일 범위 보장 + Redis 캐시 invalidate 명시, ⑤ `DomainException` 4종 확장 명시, ⑥ 드라이런 20회 제한 구현 방식(COUNT 쿼리) 명시, ⑦ `OutputFormat` enum 재사용 방침 명시, ⑧ 마일스톤 공수 5→8일로 업데이트 |
