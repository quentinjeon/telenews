# 기사 카테고리 자동 분류 규칙 — Design

**버전**: v1.0.0  
**작성일**: 2026-03-14  
**관련 PRD**: [article-classification-rules.md](../prd/article-classification-rules.md)

---

## Data Flow

```
[관리자]
   │
   ├── CRUD: 분류 규칙 관리
   │   │
   │   ▼
   │   ┌──────────────────────────────────────┐
   │   │ AdminClassificationController        │
   │   │ - 규칙 목록/상세 조회                  │
   │   │ - 규칙 생성/수정/삭제/토글              │
   │   └──────────────┬───────────────────────┘
   │                  │
   │                  ▼
   │   ┌──────────────────────────────────────┐
   │   │ ManageCategoryRuleUseCase            │
   │   │ - 테마 존재 검증                      │
   │   │ - 규칙 생성 (KEYWORD/SOURCE_BASED)    │
   │   │ - 규칙 수정/삭제/토글                  │
   │   └──────────────┬───────────────────────┘
   │                  │
   │                  ▼
   │   ┌──────────────────────────────────────┐
   │   │ CategoryRuleRepository               │
   │   │ - JPA persistence                    │
   │   │ - config JSON 직렬화/역직렬화          │
   │   └──────────────────────────────────────┘
   │
   ├── 분류 실행 (수동 일괄 / 단일 기사)
   │   │
   │   ▼
   │   ┌──────────────────────────────────────┐
   │   │ ClassifyArticleUseCase               │
   │   │ 1. 활성 규칙 조회 (priority ASC)      │
   │   │ 2. 기사별 규칙 매칭 검사               │
   │   │    ├── KEYWORD: 키워드 매칭            │
   │   │    └── SOURCE_BASED: 소스 ID 매칭     │
   │   │ 3. 매칭 → article_themes 저장         │
   │   │ 4. matchCount 증가                    │
   │   └──────────────────────────────────────┘
   │
   ├── 수집 시 자동 분류 (향후 통합)
   │   │
   │   ▼
   │   ┌──────────────────────────────────────┐
   │   │ RSS/텔레그램 수집 파이프라인            │
   │   │ - 기사 DRAFT 저장 후                  │
   │   │ - ClassifyArticleUseCase 호출         │
   │   └──────────────────────────────────────┘
   │
   ▼
[프론트엔드]
   - 분류 규칙 CRUD UI (카드 목록)
   - 통계 현황 카드
   - 일괄 분류 트리거 버튼
```

---

## Domain Model

### CategoryRule (분류 규칙)

```
CategoryRule (도메인 엔티티 — 순수 Kotlin)
├── id: Long?                      # PK
├── name: String                   # 규칙명
├── description: String?           # 설명
├── ruleType: RuleType             # KEYWORD | SOURCE_BASED | AI_PROMPT
├── themeId: Long                  # 분류 대상 테마 FK
├── priority: Int                  # 우선순위 (낮을수록 우선)
├── isActive: Boolean              # 활성 여부
├── config: RuleConfig             # 규칙 설정 (sealed class)
├── matchCount: Long               # 누적 매칭 횟수
├── createdAt: Instant
└── updatedAt: Instant

도메인 행위 메서드:
├── update(name?, description?, themeId?, priority?, config?)  → CategoryRule
├── activate() → CategoryRule
├── deactivate() → CategoryRule
├── toggle() → CategoryRule
├── incrementMatchCount(count) → CategoryRule
└── matches(title, content, sourceId) → Boolean
```

### RuleConfig (규칙 설정 — sealed class)

```
sealed class RuleConfig
├── KeywordConfig
│   ├── keywords: List<String>          # 매칭 키워드 목록
│   ├── matchField: MatchField          # TITLE_ONLY | CONTENT_ONLY | TITLE_AND_CONTENT
│   ├── matchMode: MatchMode            # OR | AND
│   └── caseSensitive: Boolean          # 대소문자 구분
├── SourceBasedConfig
│   └── sourceIds: List<Long>           # 소스 ID 목록
└── AiPromptConfig (Phase 2)
    ├── prompt: String                  # AI 프롬프트
    ├── model: String                   # AI 모델명
    └── threshold: Double               # 신뢰도 임계값
```

### ArticleTheme (기사-테마 매핑)

```
ArticleTheme (도메인 엔티티)
├── id: Long?
├── articleId: Long                # 기사 FK
├── themeId: Long                  # 테마 FK
├── taggedBy: TaggedBy             # AI | ADMIN | RULE
├── confidence: Double             # 분류 신뢰도 (0.0~1.0)
├── ruleId: Long?                  # 분류에 사용된 규칙 ID (nullable)
└── createdAt: Instant

팩토리 메서드:
├── createFromRule(articleId, themeId, ruleId, confidence)
└── createByAdmin(articleId, themeId)
```

---

## API

### 규칙 관리 API

#### GET /api/v1/admin/classification/rules

**역할**: 전체 분류 규칙 목록 조회 (priority 순 정렬)

**응답** (200 OK):
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "name": "경제 키워드 분류",
      "description": "거시경제 관련 키워드가 포함된 기사를 경제 테마로 분류",
      "ruleType": "KEYWORD",
      "themeId": 1,
      "priority": 10,
      "isActive": true,
      "config": {
        "keywords": ["GDP", "금리", "환율", "물가", "인플레이션"],
        "matchField": "TITLE_AND_CONTENT",
        "matchMode": "OR",
        "caseSensitive": false
      },
      "matchCount": 256,
      "createdAt": "2026-03-14T10:00:00Z",
      "updatedAt": "2026-03-14T12:30:00Z"
    }
  ]
}
```

#### POST /api/v1/admin/classification/rules

**역할**: 분류 규칙 생성

**요청** (키워드 규칙):
```json
{
  "name": "반도체 키워드 분류",
  "description": "반도체 관련 키워드가 포함된 기사를 반도체 테마로 분류",
  "ruleType": "KEYWORD",
  "themeId": 9,
  "priority": 5,
  "isActive": true,
  "keywords": ["반도체", "파운드리", "DRAM", "NAND", "HBM"],
  "matchField": "TITLE_AND_CONTENT",
  "matchMode": "OR",
  "caseSensitive": false
}
```

**요청** (소스 기반 규칙):
```json
{
  "name": "TechCrunch → IT/기술",
  "ruleType": "SOURCE_BASED",
  "themeId": 5,
  "priority": 50,
  "sourceIds": [3, 7, 12]
}
```

**응답** (201 Created):
```json
{
  "success": true,
  "data": { ...CategoryRuleResponse }
}
```

**에러** (404 Not Found — 테마 없음):
```json
{
  "success": false,
  "message": "테마를 찾을 수 없습니다: 999",
  "errorCode": "THEME_NOT_FOUND"
}
```

#### GET /api/v1/admin/classification/rules/{id}

**역할**: 분류 규칙 상세 조회

#### PUT /api/v1/admin/classification/rules/{id}

**역할**: 분류 규칙 수정 (부분 업데이트 지원)

**요청**:
```json
{
  "name": "경제 키워드 분류 (v2)",
  "priority": 5,
  "keywords": ["GDP", "금리", "환율", "물가", "인플레이션", "기준금리"]
}
```

#### DELETE /api/v1/admin/classification/rules/{id}

**역할**: 분류 규칙 삭제

**응답** (204 No Content)

#### PATCH /api/v1/admin/classification/rules/{id}/toggle

**역할**: 규칙 활성/비활성 토글

**응답** (200 OK):
```json
{
  "success": true,
  "data": { ...CategoryRuleResponse, "isActive": false }
}
```

#### GET /api/v1/admin/classification/rules/theme/{themeId}

**역할**: 특정 테마에 연결된 규칙 목록 조회

### 분류 실행 API

#### POST /api/v1/admin/classification/classify

**역할**: 미분류 기사(DRAFT 상태) 일괄 분류 실행

**요청**: 없음 (body 없음)

**응답** (200 OK):
```json
{
  "success": true,
  "data": {
    "totalProcessed": 50,
    "classified": 35,
    "unclassified": 15,
    "byTheme": {
      "반도체": 8,
      "경제": 12,
      "IT/기술": 7,
      "주식/증권": 5,
      "암호화폐": 3
    }
  }
}
```

#### POST /api/v1/admin/classification/classify/{articleId}

**역할**: 단일 기사 분류 실행

**응답** (200 OK):
```json
{
  "success": true,
  "data": [
    {
      "id": 100,
      "articleId": 42,
      "themeId": 9,
      "taggedBy": "RULE",
      "confidence": 1.0,
      "ruleId": 6,
      "createdAt": "2026-03-14T15:00:00Z"
    }
  ]
}
```

#### GET /api/v1/admin/classification/stats

**역할**: 분류 통계 조회

**응답** (200 OK):
```json
{
  "success": true,
  "data": {
    "totalRules": 12,
    "activeRules": 10,
    "totalClassified": 580,
    "unclassifiedArticles": 211,
    "byTheme": [
      { "themeId": 1, "themeName": "경제", "ruleCount": 1, "classifiedCount": 120 },
      { "themeId": 9, "themeName": "반도체", "ruleCount": 1, "classifiedCount": 95 },
      { "themeId": 5, "themeName": "IT/기술", "ruleCount": 1, "classifiedCount": 80 }
    ]
  }
}
```

---

## DB

### category_rules 테이블

```sql
CREATE TABLE category_rules (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(200) NOT NULL COMMENT '규칙명',
    description   TEXT COMMENT '규칙 설명',
    rule_type     VARCHAR(20) NOT NULL COMMENT 'KEYWORD, SOURCE_BASED, AI_PROMPT',
    theme_id      BIGINT NOT NULL COMMENT '분류 대상 테마',
    priority      INT NOT NULL DEFAULT 100 COMMENT '우선순위 (낮을수록 우선)',
    is_active     BOOLEAN NOT NULL DEFAULT TRUE COMMENT '활성 여부',
    config        JSON NOT NULL COMMENT '규칙 설정 (타입별 JSON)',
    match_count   BIGINT NOT NULL DEFAULT 0 COMMENT '누적 매칭 횟수',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_category_rules_theme FOREIGN KEY (theme_id)
        REFERENCES themes(id) ON DELETE CASCADE,
    INDEX idx_category_rules_theme (theme_id),
    INDEX idx_category_rules_type (rule_type),
    INDEX idx_category_rules_active (is_active),
    INDEX idx_category_rules_priority (priority)
);
```

### article_themes 테이블 확장

```sql
-- 기존 article_themes 테이블에 rule_id 컬럼 추가
ALTER TABLE article_themes
    ADD COLUMN rule_id BIGINT NULL COMMENT '분류에 사용된 규칙 ID';

ALTER TABLE article_themes
    ADD CONSTRAINT fk_article_themes_rule
    FOREIGN KEY (rule_id) REFERENCES category_rules(id) ON DELETE SET NULL;

ALTER TABLE article_themes
    ADD INDEX idx_article_themes_tagged_by (tagged_by);
```

### config JSON 스키마 (규칙 타입별)

#### KEYWORD

```json
{
  "keywords": ["반도체", "파운드리", "DRAM"],
  "matchField": "TITLE_AND_CONTENT",
  "matchMode": "OR",
  "caseSensitive": false
}
```

#### SOURCE_BASED

```json
{
  "sourceIds": [3, 7, 12]
}
```

#### AI_PROMPT (Phase 2)

```json
{
  "prompt": "이 기사가 반도체 산업과 관련된 내용인지 판단해주세요",
  "model": "gpt-4o-mini",
  "threshold": 0.7
}
```

### ER Diagram

```
┌──────────────────┐       ┌──────────────────┐
│     themes       │       │  category_rules  │
├──────────────────┤       ├──────────────────┤
│ id (PK)          │◄──────│ theme_id (FK)    │
│ name             │       │ id (PK)          │
│ slug             │       │ name             │
│ ...              │       │ rule_type        │
└──────────────────┘       │ priority         │
                           │ is_active        │
                           │ config (JSON)    │
                           │ match_count      │
                           └────────┬─────────┘
                                    │
                                    │ FK (nullable, ON DELETE SET NULL)
                                    │
┌──────────────────┐       ┌────────┴─────────┐
│    articles      │       │  article_themes  │
├──────────────────┤       ├──────────────────┤
│ id (PK)          │◄──────│ article_id (FK)  │
│ title            │       │ theme_id (FK)    │──────► themes
│ original_content │       │ tagged_by        │
│ channel_id       │       │ confidence       │
│ ...              │       │ rule_id (FK)     │
└──────────────────┘       │ created_at       │
                           └──────────────────┘
```

### 시드 데이터 (12개 기본 규칙)

| 규칙명 | 테마 | 우선순위 | 주요 키워드 |
|--------|------|---------|------------|
| 경제 키워드 분류 | 경제 | 10 | GDP, 금리, 환율, 물가 |
| 주식/증권 키워드 분류 | 주식/증권 | 10 | 코스피, 코스닥, 주가, IPO |
| 암호화폐 키워드 분류 | 암호화폐 | 10 | 비트코인, 이더리움, 블록체인 |
| 부동산 키워드 분류 | 부동산 | 10 | 아파트, 분양, 전세, 재건축 |
| IT/기술 키워드 분류 | IT/기술 | 20 | 소프트웨어, 클라우드, IoT |
| 반도체 키워드 분류 | 반도체 | 5 | 반도체, DRAM, NAND, HBM |
| AI/인공지능 키워드 분류 | AI/인공지능 | 5 | AI, LLM, GPT, 딥러닝 |
| 스타트업 키워드 분류 | 스타트업 | 15 | 스타트업, VC, 유니콘 |
| 에너지 키워드 분류 | 에너지 | 15 | 태양광, 배터리, 수소, 원전 |
| 바이오/헬스 키워드 분류 | 바이오/헬스 | 15 | 제약, 바이오, 신약, FDA |
| 정치 키워드 분류 | 정치 | 20 | 국회, 대통령, 정부, 법안 |
| 글로벌 키워드 분류 | 글로벌 | 25 | 미국, 연준, 나스닥, 관세 |

---

## Workflow

### 분류 규칙 적용 흐름

```
기사 수집 (DRAFT 저장)
    │
    ▼
ClassifyArticleUseCase.classifyArticle(articleId)
    │
    ├── 1. categoryRuleRepository.findAllActiveOrderByPriority()
    │       → 활성 규칙을 우선순위 순(ASC)으로 조회
    │
    ├── 2. 기존 RULE 기반 태그 삭제 (재분류 대비)
    │       → articleThemeRepository.deleteByArticleIdAndTaggedBy(articleId, RULE)
    │
    ├── 3. 규칙별 매칭 검사 (순서대로)
    │   │
    │   ├── KEYWORD 규칙
    │   │   ├── matchField에 따라 title/content/both 선택
    │   │   ├── caseSensitive 설정에 따라 대소문자 처리
    │   │   ├── matchMode=OR: keywords 중 하나라도 포함 → 매칭
    │   │   └── matchMode=AND: keywords 모두 포함 → 매칭
    │   │
    │   └── SOURCE_BASED 규칙
    │       └── article.channelId가 sourceIds에 포함 → 매칭
    │
    ├── 4. 매칭 시 처리
    │   ├── 동일 테마 중복 매핑 방지 (matchedThemes Set)
    │   ├── 기존 매핑 존재 시 스킵 (existsByArticleIdAndThemeId)
    │   ├── ArticleTheme 생성 (taggedBy=RULE, ruleId 기록)
    │   └── rule.matchCount 증가
    │
    └── 5. 결과 반환: List<ArticleTheme>
```

### 일괄 분류 흐름

```
POST /api/v1/admin/classification/classify
    │
    ▼
ClassifyArticleUseCase.classifyUnclassifiedArticles()
    │
    ├── 1. 활성 규칙 조회
    ├── 2. DRAFT 상태 기사 전체 조회 (articleRepository.findDrafts())
    ├── 3. 기사마다 규칙 매칭 실행
    │   ├── 매칭 → article_themes 저장 + classified++
    │   └── 미매칭 → unclassified++
    ├── 4. 테마별 분류 건수 집계
    └── 5. ClassificationResult 반환
        {totalProcessed, classified, unclassified, byTheme}
```

### 규칙 수정 시 동작

```
PUT /api/v1/admin/classification/rules/{id}
    │
    ├── 기존 규칙 조회
    ├── 테마 변경 시 → 새 테마 존재 확인
    ├── config 필드 변경 시 → 부분 업데이트 (기존 config 유지하며 변경 필드만 덮어쓰기)
    └── 저장 (updatedAt 갱신)
    
    ※ 규칙 수정 후 기존 기사 자동 재분류는 수행하지 않음
      → 관리자가 수동으로 일괄 분류 트리거 필요
```

---

## Component Architecture

### 백엔드 레이어 구조

```
┌─────────────────────────────────────────────────────────────┐
│ Presentation Layer                                         │
│                                                            │
│ AdminClassificationController                              │
│ ├── GET/POST/PUT/DELETE /rules/*                           │
│ ├── POST /classify, /classify/{id}                         │
│ └── GET /stats                                             │
│                                                            │
│ DTO: CreateRuleRequest, UpdateRuleRequest,                 │
│      CategoryRuleResponse, RuleConfigResponse,             │
│      ArticleThemeResponse                                  │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Application Layer                                          │
│                                                            │
│ ManageCategoryRuleUseCase                                  │
│ ├── getAllRules()                                           │
│ ├── getRuleById(id)                                        │
│ ├── getRulesByTheme(themeId)                               │
│ ├── createRule(CreateRuleCommand)                          │
│ ├── createKeywordRule(CreateKeywordRuleCommand)             │
│ ├── createSourceBasedRule(CreateSourceBasedRuleCommand)     │
│ ├── updateRule(id, UpdateRuleCommand)                      │
│ ├── deleteRule(id)                                         │
│ └── toggleRule(id)                                         │
│                                                            │
│ ClassifyArticleUseCase                                     │
│ ├── classifyArticle(articleId)                             │
│ ├── classifyUnclassifiedArticles()                         │
│ └── getClassificationStats()                               │
│                                                            │
│ DTO: CreateRuleCommand, CreateKeywordRuleCommand,          │
│      CreateSourceBasedRuleCommand, UpdateRuleCommand,      │
│      ClassificationResult, ClassificationStats             │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Domain Layer                                               │
│                                                            │
│ CategoryRule (도메인 엔티티 — 순수 Kotlin)                    │
│ ├── matches(title, content, sourceId): Boolean             │
│ ├── update(), toggle(), incrementMatchCount()              │
│ └── companion: createKeywordRule(), createSourceBasedRule() │
│                                                            │
│ RuleConfig (sealed class)                                  │
│ ├── KeywordConfig                                          │
│ ├── SourceBasedConfig                                      │
│ └── AiPromptConfig                                         │
│                                                            │
│ ArticleTheme (도메인 엔티티)                                 │
│ ├── createFromRule()                                        │
│ └── createByAdmin()                                        │
│                                                            │
│ Ports (Repository 인터페이스)                                │
│ ├── CategoryRuleRepository                                  │
│ └── ArticleThemeRepository                                  │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Infrastructure Layer                                       │
│                                                            │
│ JPA Entities:                                              │
│ ├── CategoryRuleEntity (config JSON ↔ RuleConfig 변환)     │
│ └── ArticleThemeEntity                                     │
│                                                            │
│ Spring Data JPA:                                           │
│ ├── CategoryRuleJpaRepository                              │
│ └── ArticleThemeJpaRepository                              │
│                                                            │
│ Repository Implementations:                                │
│ ├── CategoryRuleRepositoryImpl                             │
│ └── ArticleThemeRepositoryImpl                             │
└─────────────────────────────────────────────────────────────┘
```

### 프론트엔드 구조

```
frontend/src/
├── entities/
│   ├── classification.ts              # CategoryRule, ArticleTheme 타입
│   └── enums.ts                       # RuleType, MatchField, MatchMode, TaggedBy
├── features/classification/
│   ├── api/
│   │   └── classificationApi.ts       # API 클라이언트 함수
│   ├── hooks/
│   │   └── useClassification.ts       # React Query hooks
│   └── components/
│       └── ClassificationRuleManager.tsx  # 규칙 관리 메인 컴포넌트
│           ├── 통계 카드              # 총 규칙 수, 분류된 아티클 수
│           ├── 일괄 분류 버튼          # classifyUnclassifiedArticles()
│           ├── 규칙 목록 (카드 그리드)  # RuleCard × N
│           ├── CreateRuleDialog       # 규칙 생성 다이얼로그
│           └── EditRuleDialog         # 규칙 수정 다이얼로그
└── app/(admin)/dashboard/
    └── classification/
        └── page.tsx                   # 분류 규칙 관리 페이지
```

---

## Failure Handling

| 실패 유형 | HTTP 상태 | 처리 방식 |
|-----------|----------|----------|
| 테마 미존재 (규칙 생성/수정 시) | 404 | `DomainException.ThemeNotFound` → 에러 응답 |
| 규칙 미존재 (수정/삭제/토글 시) | 404 | `DomainException.CategoryRuleNotFound` → 에러 응답 |
| 규칙명 중복 | 409 | `DomainException.CategoryRuleAlreadyExists` → 에러 응답 |
| 기사 미존재 (단일 분류 시) | 404 | `DomainException.ArticleNotFound` → 에러 응답 |
| 활성 규칙 없음 (분류 실행 시) | 200 | 빈 결과 반환 (에러 아님): `{totalProcessed: 0, classified: 0}` |
| config JSON 역직렬화 실패 | 500 | 기본값 사용 (키워드 빈 목록 등 fallback) |
| 대량 일괄 분류 시 DB 부하 | — | DRAFT 상태 기사만 대상, 테마 이름 캐시 사용 |

### 데이터 정합성 보호

- **중복 매핑 방지**: `existsByArticleIdAndThemeId()` 체크 후 저장
- **재분류 안전성**: `deleteByArticleIdAndTaggedBy(RULE)` → ADMIN 태그는 유지
- **규칙 삭제 시**: `article_themes.rule_id` FK에 `ON DELETE SET NULL` → 기존 분류 결과 보존
- **테마 삭제 시**: `category_rules.theme_id` FK에 `ON DELETE CASCADE` → 관련 규칙 함께 삭제

---

## Performance Considerations

### 분류 성능

| 항목 | 현재 전략 | 비고 |
|------|----------|------|
| 규칙 조회 | DB에서 활성 규칙 전체 로드 | 규칙 수 ~50개 이내 예상 |
| 키워드 매칭 | String.contains() 사용 | 규칙 수 적으므로 충분 |
| 일괄 분류 | DRAFT 기사 전체 루프 | 향후 배치 크기 제한 검토 |
| 테마 이름 조회 | 인메모리 캐시 (Map) | 일괄 분류 중 DB 호출 최소화 |
| matchCount 업데이트 | 매 매칭마다 save() | 향후 배치 업데이트 최적화 가능 |

### 향후 최적화 계획

- **Phase 2**: 규칙 캐시 (Redis), 배치 분류, AI 프롬프트 비동기 실행
- **Phase 3**: 정규식 매칭, 형태소 분석 기반 키워드 매칭

---

## Migration

**Flyway**: `V5__add_category_rules.sql`

1. `category_rules` 테이블 생성
2. `article_themes` 테이블에 `rule_id` 컬럼 추가 + FK 설정
3. `article_themes` 테이블에 `tagged_by` 인덱스 추가
4. 12개 기본 키워드 분류 규칙 시드 데이터 삽입

---

## Security

- 모든 `/api/v1/admin/classification/**` 엔드포인트는 **인증 필수** (JWT Bearer Token)
- `ADMIN` 역할만 접근 가능 (Spring Security 설정)
- 규칙 삭제는 **비활성 규칙만 가능** (프론트엔드 UI에서 제한)
