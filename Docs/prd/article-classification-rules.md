# PRD: 기사 카테고리 자동 분류 규칙

**버전**: v1.1.0  
**작성일**: 2026-03-14  
**작성자**: AI Assistant  
**상태**: Approved

---

## 1. 제품 개요

뉴스 큐레이션 과정에서 수집된 기사를 **관리자가 설정한 규칙**에 따라 자동으로 테마(카테고리)에 분류하는 기능.  
키워드 매칭 기반의 즉시 분류와 향후 AI 프롬프트 기반 분류를 지원하여,  
사용자에게 테마별로 정확하게 분류된 뉴스를 제공한다.

---

## 2. 문제 정의

### 현재 상황
- RSS/텔레그램에서 수집된 기사는 **DRAFT 상태로 저장**되며 카테고리가 `OTHERS`로 설정됨
- AI 요약 시 `ArticleCategory` enum으로 분류되지만, **테마(Theme) 매핑은 소스 단위**로만 이루어짐
- 소스-테마 매핑은 소스 전체에 적용되므로, **개별 기사 수준의 정밀한 분류가 불가능**
- 관리자가 수동으로 기사를 분류해야 하는 부담

### 목표
- 관리자가 **키워드 기반 분류 규칙**을 설정하여 수집된 기사를 자동 분류
- **기본 분류 규칙**이 사전 설정되어 즉시 사용 가능
- 향후 **AI 프롬프트 기반 분류** 확장 가능한 구조
- 분류된 기사가 해당 테마에 매핑되어 **사용자에게 테마별 뉴스피드** 제공

---

## 3. 사용자 페르소나

### 관리자 (Admin)
- 뉴스 큐레이션 담당자
- 테마별 분류 규칙을 설정하고 관리
- 분류 결과를 검토하고 필요 시 수동 보정

### 최종 사용자 (Reader)
- 테마별로 정리된 뉴스를 소비
- 관심 테마의 뉴스만 필터링하여 열람

---

## 4. 핵심 기능

### 4.1 분류 규칙 CRUD (관리자)

| 기능 | 설명 |
|------|------|
| **규칙 생성** | 규칙명, 타입, 대상 테마, 키워드/조건, 우선순위 설정 |
| **규칙 수정** | 기존 규칙의 모든 필드 수정 가능 |
| **규칙 삭제** | 규칙 삭제 (기존 분류 결과에는 영향 없음) |
| **규칙 활성/비활성** | 토글로 규칙 적용 여부 제어 |
| **규칙 목록 조회** | 전체/테마별 규칙 목록 + 매칭 통계 |

### 4.2 분류 규칙 타입

#### KEYWORD (키워드 매칭) — Phase 1 ✅
- 제목(title) 또는 본문(content)에서 지정 키워드 포함 여부로 분류
- AND/OR 조건 지원
- 매칭 필드 선택: TITLE_ONLY, CONTENT_ONLY, TITLE_AND_CONTENT
- 대소문자 무시 옵션

#### SOURCE_BASED (소스 기반) — Phase 1 ✅
- 특정 소스(채널)에서 수집된 기사를 자동으로 테마에 분류
- 기존 source_themes 매핑을 규칙 엔진으로 통합

#### AI_PROMPT (AI 프롬프트) — Phase 2 📋
- 관리자가 커스텀 프롬프트를 작성하여 AI가 기사를 분류
- 예: "이 기사가 반도체 산업과 관련된 내용인지 판단해주세요"
- OpenAI GPT-4o-mini 활용

### 4.3 자동 분류 실행

| 트리거 | 설명 |
|--------|------|
| **수집 시 자동** | RSS/텔레그램 기사 수집 → DRAFT 저장 → 분류 규칙 적용 → article_themes 매핑 |
| **수동 일괄 분류** | 관리자가 미분류 기사에 대해 수동으로 분류 트리거 |
| **규칙 변경 시 재분류** | 규칙 수정 후 기존 기사에 대해 재분류 옵션 |

### 4.4 기본 분류 규칙 (시드 데이터)

#### Phase 1 — V5 기본 키워드 규칙 (12개, 테마당 1개)

| 테마 | 키워드 예시 | 매칭 | 우선순위 |
|------|------------|------|----------|
| 경제 | GDP, 금리, 환율, 물가, 인플레이션, 기준금리, 한국은행 | TITLE_AND_CONTENT / OR | 10 |
| 주식/증권 | 코스피, 코스닥, KOSPI, KOSDAQ, 주가, 시가총액, IPO, 상장 | TITLE_AND_CONTENT / OR | 10 |
| 암호화폐 | 비트코인, 이더리움, 암호화폐, 블록체인, 코인, 가상자산 | TITLE_AND_CONTENT / OR | 10 |
| 부동산 | 아파트, 분양, 전세, 부동산, 재건축, 매매가 | TITLE_AND_CONTENT / OR | 10 |
| IT/기술 | 소프트웨어, 클라우드, 데이터센터, 사이버보안, 빅데이터, IoT, 5G, 6G | TITLE_AND_CONTENT / OR | 20 |
| 반도체 | 반도체, 파운드리, DRAM, NAND, HBM, 삼성전자, SK하이닉스, TSMC | TITLE_AND_CONTENT / OR | 5 |
| AI/인공지능 | AI, 인공지능, LLM, GPT, ChatGPT, 딥러닝, 머신러닝 | TITLE_AND_CONTENT / OR | 5 |
| 스타트업 | 스타트업, 벤처, VC, 투자유치, 유니콘 | TITLE_AND_CONTENT / OR | 15 |
| 에너지 | 태양광, 풍력, 원유, 배터리, 수소, 신재생에너지 | TITLE_AND_CONTENT / OR | 15 |
| 바이오/헬스 | 제약, 바이오, 헬스케어, 신약, 임상, FDA | TITLE_AND_CONTENT / OR | 15 |
| 정치 | 국회, 대통령, 총리, 정부, 법안, 규제 | TITLE_AND_CONTENT / OR | 20 |
| 글로벌 | 미국, 중국, 일본, 유럽, 연준, Fed, 나스닥, 월가 | TITLE_AND_CONTENT / OR | 25 |

#### Phase 1.1 — V6 확충 규칙 (18개, 다양한 타입/모드)

**SOURCE_BASED 규칙 (3개)** — 소스 전문성 기반 자동 분류

| 규칙명 | 대상 소스 | 테마 | 우선순위 |
|--------|----------|------|----------|
| 경제 전문 매체 소스 분류 | 연합뉴스 경제, 한국경제, 매일경제, 이데일리, 서울경제, CNBC, BBC Business, NYT Business, Reuters Business | 경제 | 3 |
| IT/기술 전문 매체 소스 분류 | 전자신문, TechCrunch, The Verge | IT/기술 | 3 |
| 글로벌 매체 소스 분류 | BBC News, CNN, NYT Business, Reuters Business | 글로벌 | 3 |

**KEYWORD TITLE_ONLY 규칙 (6개)** — 제목 기반 고정밀 분류

| 규칙명 | 키워드 | 매칭 | 우선순위 |
|--------|--------|------|----------|
| 경제 제목 핵심 키워드 | GDP, 기준금리, 물가상승률, 경상수지, 국채 | TITLE_ONLY / OR | 8 |
| 주식 제목 핵심 키워드 | 코스피, 코스닥, 증시, 주가, 시가총액, 상장 | TITLE_ONLY / OR | 8 |
| 암호화폐 제목 핵심 키워드 | 비트코인, 이더리움, 가상자산, 코인 | TITLE_ONLY / OR | 8 |
| 부동산 제목 핵심 키워드 | 아파트, 분양, 전세, 부동산, 청약 | TITLE_ONLY / OR | 8 |
| 반도체 제목 핵심 키워드 | 반도체, HBM, DRAM, 파운드리 | TITLE_ONLY / OR | 4 |
| AI 제목 핵심 키워드 | AI, 인공지능, GPT, LLM, 생성형AI | TITLE_ONLY / OR | 4 |

**KEYWORD 영문 전용 규칙 (3개)** — 해외 기사 분류 강화

| 규칙명 | 키워드 | 매칭 | 우선순위 |
|--------|--------|------|----------|
| 글로벌 영문 핵심 키워드 | Fed, FOMC, Wall Street, Treasury, tariff, trade war | TITLE_AND_CONTENT / OR | 12 |
| 암호화폐 영문 키워드 | Bitcoin, Ethereum, Crypto, DeFi, Stablecoin, Web3 | TITLE_AND_CONTENT / OR | 12 |
| AI 영문 키워드 | ChatGPT, OpenAI, LLM, Anthropic, DeepMind, neural network | TITLE_AND_CONTENT / OR | 12 |

**KEYWORD AND 모드 규칙 (3개)** — 복합 조건 정밀 분류

| 규칙명 | 키워드 | 매칭 | 우선순위 |
|--------|--------|------|----------|
| 반도체 투자 복합 분류 | 반도체, 투자 | TITLE_AND_CONTENT / AND | 7 |
| 에너지 전환 복합 분류 | 에너지, 전환 | TITLE_AND_CONTENT / AND | 12 |
| 바이오 임상 복합 분류 | 바이오, 임상 | TITLE_AND_CONTENT / AND | 12 |

**KEYWORD CONTENT_ONLY 규칙 (3개)** — 본문 기반 보조 분류

| 규칙명 | 키워드 | 매칭 | 우선순위 |
|--------|--------|------|----------|
| 경제 본문 확장 키워드 | 경기동행지수, 소비자물가, 생산자물가, 고용률, 실업률, 무역수지 | CONTENT_ONLY / OR | 30 |
| 주식 본문 확장 키워드 | PER, PBR, EPS, 공시, 배당수익률, 신용잔고 | CONTENT_ONLY / OR | 30 |
| 정치 본문 확장 키워드 | 국정감사, 예산안, 시행령, 본회의, 상임위 | CONTENT_ONLY / OR | 30 |

### 4.5 분류 결과 활용

- `article_themes` 테이블에 분류 결과 저장 (tagged_by: 'RULE')
- 뉴스피드에서 테마 필터링 시 활용
- 큐레이션 화면에서 분류 결과 표시
- 분류 정확도 통계 (향후)

---

## 5. API 명세

### 5.1 분류 규칙 관리 API

```
GET    /api/v1/admin/classification/rules          # 규칙 목록
POST   /api/v1/admin/classification/rules          # 규칙 생성
GET    /api/v1/admin/classification/rules/{id}      # 규칙 상세
PUT    /api/v1/admin/classification/rules/{id}      # 규칙 수정
DELETE /api/v1/admin/classification/rules/{id}      # 규칙 삭제
PATCH  /api/v1/admin/classification/rules/{id}/toggle # 활성/비활성 토글
```

### 5.2 분류 실행 API

```
POST   /api/v1/admin/classification/classify        # 미분류 기사 일괄 분류
POST   /api/v1/admin/classification/classify/{articleId} # 단일 기사 분류
GET    /api/v1/admin/classification/stats            # 분류 통계
```

### 5.3 요청/응답 예시

#### 규칙 생성 요청
```json
{
  "name": "반도체 키워드 분류",
  "description": "반도체 관련 키워드가 포함된 기사를 반도체 테마로 분류",
  "ruleType": "KEYWORD",
  "themeId": 9,
  "priority": 10,
  "isActive": true,
  "config": {
    "keywords": ["반도체", "파운드리", "DRAM", "NAND", "HBM", "삼성전자", "SK하이닉스"],
    "matchField": "TITLE_AND_CONTENT",
    "matchMode": "OR",
    "caseSensitive": false
  }
}
```

#### 분류 실행 응답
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
      "기타": 3
    }
  }
}
```

---

## 6. 기술 아키텍처

### 6.1 도메인 모델

```
CategoryRule
├── id: Long
├── name: String
├── description: String?
├── ruleType: RuleType (KEYWORD, SOURCE_BASED, AI_PROMPT)
├── themeId: Long
├── priority: Int (낮을수록 우선)
├── isActive: Boolean
├── config: RuleConfig (JSON)
├── matchCount: Long (누적 매칭 횟수)
├── createdAt: Instant
└── updatedAt: Instant
```

### 6.2 분류 플로우

```
기사 수집 (DRAFT)
    │
    ▼
ClassifyArticleUseCase.classifyArticle(article)
    │
    ├── 1. 활성 규칙 목록 조회 (priority 순)
    ├── 2. 규칙별 매칭 검사
    │   ├── KEYWORD: 제목/본문 키워드 매칭
    │   ├── SOURCE_BASED: 소스 ID 매칭
    │   └── AI_PROMPT: AI 호출 (Phase 2)
    ├── 3. 매칭된 테마 → article_themes 저장
    └── 4. 매칭 통계 업데이트
```

### 6.3 DB 스키마

```sql
CREATE TABLE category_rules (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    rule_type     VARCHAR(20) NOT NULL,      -- KEYWORD, SOURCE_BASED, AI_PROMPT
    theme_id      BIGINT NOT NULL,
    priority      INT NOT NULL DEFAULT 100,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    config        JSON NOT NULL,
    match_count   BIGINT NOT NULL DEFAULT 0,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_category_rules_theme FOREIGN KEY (theme_id) REFERENCES themes(id)
);
```

---

## 7. 범위

### In Scope (Phase 1)
- [x] KEYWORD 규칙 타입 (키워드 매칭)
- [x] SOURCE_BASED 규칙 타입 (소스 기반)
- [x] 기본 분류 규칙 시드 데이터 (V5: 12개 KEYWORD)
- [x] 확충 분류 규칙 시드 데이터 (V6: 3 SOURCE_BASED + 15 KEYWORD = 18개 추가, 총 30개)
- [x] 규칙 CRUD API + UI
- [x] 기사 수집 시 자동 분류
- [x] 수동 일괄 분류 트리거
- [x] 분류 통계

### Out of Scope (Phase 2)
- [ ] AI_PROMPT 규칙 타입 (AI 프롬프트 기반 분류)
- [ ] 규칙 변경 시 자동 재분류
- [ ] 분류 정확도 피드백 시스템
- [ ] 뉴스피드 테마 필터링 (Phase 3)

---

## 8. 성공 지표

| 지표 | 목표 |
|------|------|
| 자동 분류율 | 수집 기사 중 70% 이상 자동 분류 |
| 분류 정확도 | 관리자 검토 시 90% 이상 적합 판정 |
| 규칙 응답 시간 | 단건 분류 100ms 이내 |
| 일괄 분류 시간 | 100건 기준 5초 이내 |

---

## 9. 마일스톤

| 단계 | 내용 | 예상 |
|------|------|------|
| 1 | PRD + Design 문서 작성 | 완료 |
| 2 | 백엔드 도메인 + 마이그레이션 | — |
| 3 | 백엔드 UseCase + API | — |
| 4 | 프론트엔드 규칙 관리 UI | — |
| 5 | 기본 규칙 시드 + 테스트 | — |
| 6 | Eval 검증 | — |

---

## 10. 변경 이력

| 버전 | 날짜 | 변경 내용 |
|------|------|----------|
| v1.0.0 | 2026-03-14 | 초안 작성 |
| v1.1.0 | 2026-03-14 | 분류 규칙 시드 데이터 확충 (V6: SOURCE_BASED 3개 + KEYWORD 15개 = 18개 추가, 총 30개) |
