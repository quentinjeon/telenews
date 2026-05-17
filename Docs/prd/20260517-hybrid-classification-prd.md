# PRD — 하이브리드 분류 시스템 (Hybrid Article Classification)

**제품명**: 뉴스 카테고리 분류 정확도 강화 시스템 
**작성일**: 2026-05-17 
**버전**: v1.0.0 
**최근 검토**: 2026-05-17 
**연관 PRD**: 
- `Docs/prd/article-classification-rules.md` (Phase 2.7 — 키워드 기반 분류)
- `Docs/prd/20260517-news-clustering-curation-prd.md` (Phase 4.8 — 클러스터링/임베딩 인프라)

---

## 1. 개요 (Overview)

### 문제 정의

현재 카테고리 분류(`Article.category`)는 **키워드/소스 기반 단일 매칭 + 우선순위 첫 매칭** 방식이라 다음 한계가 명확히 드러난다.

| 지표 | 현재값 | 문제점 |
|---|---:|---|
| OTHERS 비율 | **31.9%** (18,505건) | 미분류 기사 다수 |
| TECH 과잉 | **22.9%** (13,255건) | "AI/인공지능" 키워드 단순 매칭으로 일반 기사 흡수 |
| ECONOMY/POLITICS/STOCK | 38% | 다중 테마 매핑 시 우선순위 첫 매칭만 반영 |
| SPORTS/ENTERTAINMENT/SOCIETY/FOREX/CRYPTO | 0.4% | 규칙 부실, 사실상 미운영 |
| 다중 테마 매핑 비율 | **45%** | 카테고리 결정 시 다수 후보 중 1개만 채택 → 부정확 |
| 분류 신뢰도 | 없음 | 어떤 분류가 강한지/약한지 측정 불가 |
| 임베딩 활용 | 없음 | bge-m3 인프라(Phase 4.8) 미활용 |

### 해결 목표

1. **분류 정확도 향상**: OTHERS 31.9% → **15% 이하**, TECH 22.9% → **15% 이하**
2. **신뢰도 가시화**: 모든 분류 결과에 0.0~1.0 confidence 점수 부여
3. **저신뢰 보강**: confidence < 0.4 기사에 대해 GPT-4o-mini 백업 분류 적용
4. **카테고리 균형**: SPORTS/ENTERTAINMENT/SOCIETY/FOREX/CRYPTO 각 0.5% 이상 노출
5. **관리 자동화**: 관리자가 코드 수정 없이 카테고리 정의(anchor)를 편집 → 즉시 재분류

### 기대 효과

- 메인 피드 카테고리 탭 클릭 시 사용자가 기대하는 콘텐츠가 노출됨
- 트렌딩 클러스터 카테고리 정확도 향상 → "지금 뜨는 이슈"가 카테고리별로 의미 있게 분포
- 자동 발행 화이트리스트(`ArticleCategory.isAutoPublishWhitelist()`) 판정의 신뢰성 향상

---

## 2. 제품 비전

> **"키워드 + 임베딩 + AI 백업"의 3중 안전망으로 어떤 기사도 적절한 카테고리에 배치한다.**

- **Tier 1 (규칙)**: 명확한 키워드/소스는 기존 키워드 규칙으로 빠르게 분류 (응답 0.1초)
- **Tier 2 (의미)**: bge-m3 임베딩과 카테고리별 anchor 벡터의 코사인 유사도로 의미 기반 분류 (응답 0.5초)
- **Tier 3 (AI)**: Tier 1+2 합산 confidence가 낮을 때만 GPT-4o-mini 호출 (전체의 ~5% 예상, 응답 2초)

---

## 3. 사용자 페르소나 및 시나리오

### 페르소나 A — 뉴스 큐레이션 담당자 (관리자)

**상황**: 신규 카테고리 SPORTS가 거의 빈 상태. 스포츠 뉴스가 OTHERS/TECH에 들어가 있다.

**현재 흐름 (불편)**:
1. 카테고리별 키워드 규칙을 손으로 30개씩 등록
2. 일괄 분류 트리거
3. 결과 확인 → 누락 키워드 추가 → 반복

**개선 흐름**:
1. `/dashboard/category-anchors` 페이지 진입
2. SPORTS anchor 텍스트 편집: "프로야구 KBO 두산 LG 한화 골프 축구 K리그 손흥민 박찬호 야구 농구 배구 올림픽 월드컵 메달 우승"
3. "재임베딩 + 재분류" 버튼 클릭
4. 30초 후 SPORTS 카테고리에 800건 기사가 자동 분류됨

### 페르소나 B — 일반 사용자 (투자자)

**상황**: 메인 피드에서 "경제" 탭 클릭

**현재**:
- 경제 탭에 "삼성 라이온즈 시즌 첫승", "[날씨] 내일 비"가 포함됨 → 신뢰 저하

**개선**:
- 경제 탭에 진짜 경제 기사(금리, GDP, 수출, 환율, 통화정책)만 정확히 노출
- 각 기사 카드에 작은 신뢰도 인디케이터 (선택 표시, 70% 이상 자신 / 40~70% 보통 / 40% 미만 약함)

---

## 4. 핵심 기능 정의

### 4.1 카테고리 Anchor 시스템

- **anchor 텍스트**: 카테고리당 1개의 대표 텍스트 (50~300자, 관리자 편집 가능)
- **anchor 임베딩**: anchor 텍스트를 bge-m3로 임베딩한 1024차원 벡터
- **anchor 라이브러리**: 13개 카테고리(ECONOMY, STOCK, ..., OTHERS는 fallback) × 1 anchor

**anchor 텍스트 예시** (시드):

| 카테고리 | Anchor 텍스트 |
|---|---|
| ECONOMY | 거시경제 금리 GDP 인플레이션 환율 무역수지 수출입 통화정책 한국은행 기준금리 물가 소비자물가지수 경기침체 경제성장 |
| STOCK | 주식 코스피 코스닥 종목 상승 하락 거래량 시가총액 외국인 매수 매도 공매도 기관 개인투자자 증시 상장 IPO |
| TECH | IT 인공지능 머신러닝 딥러닝 알고리즘 클라우드 서버 데이터센터 소프트웨어 플랫폼 빅테크 GPT LLM 생성AI |
| CRYPTO | 비트코인 이더리움 가상자산 암호화폐 블록체인 NFT 디파이 스테이블코인 업비트 바이낸스 코인베이스 시가총액 채굴 |
| REAL_ESTATE | 부동산 아파트 청약 분양 전세 매매 재건축 재개발 LH 주택공급 임대료 시세 입주 단지 평형 분양가 |
| POLITICS | 정부 국회 대통령 정당 여당 야당 법안 국정감사 선거 공천 정책 행정부 입법 외교 정상회담 |
| GLOBAL | 미국 중국 일본 유럽 트럼프 시진핑 푸틴 우크라이나 이스라엘 중동 G7 G20 무역분쟁 관세 제재 |
| STARTUP | 스타트업 창업 시리즈A B C 투자유치 벤처캐피탈 유니콘 IPO 엑시트 인큐베이터 액셀러레이터 핀테크 |
| SPORTS | 프로야구 KBO K리그 축구 농구 배구 골프 손흥민 김민재 류현진 올림픽 월드컵 메달 우승 감독 선수 경기 |
| ENTERTAINMENT | 연예 아이돌 가수 배우 영화 드라마 음원차트 콘서트 BTS 블랙핑크 K팝 OTT 넷플릭스 디즈니플러스 |
| SOCIETY | 사회 사건 사고 화재 범죄 경찰 검찰 재판 판결 시민 시위 폭염 한파 태풍 지진 안전 학교 교육 |
| FOREX | 외환 달러 원달러 환율 엔화 유로 위안 환율시장 외환보유고 외환위기 외평채 외환당국 통화스왑 |

> OTHERS는 anchor 없음 — 어떤 카테고리도 confidence threshold를 넘지 못한 fallback

### 4.2 하이브리드 점수 모델

각 기사 × 카테고리 쌍에 대해 다음 점수를 계산:

```
score(article, category) = 
    w_kw  × keyword_score(article, category)
  + w_emb × embedding_score(article, category)
  + w_src × source_score(article, category)
  + w_ai  × ai_score(article, category)   // Tier 3 활성화 시에만
```

- **keyword_score**: 활성 KEYWORD 규칙 중 해당 카테고리 매핑 규칙의 가중치 합 (0~1로 정규화)
- **embedding_score**: cosine_similarity(article_embedding, category_anchor_embedding)을 [0,1]로 매핑 = `(cos + 1) / 2`
- **source_score**: 활성 SOURCE_BASED 규칙 적용 시 1.0, 아니면 0
- **ai_score**: GPT-4o-mini의 카테고리 분류 결과 (해당 카테고리이면 1.0, 아니면 0). Tier 3에서만 호출

**기본 가중치** (관리자가 어드민에서 조정 가능):
- `w_kw = 0.45`, `w_emb = 0.40`, `w_src = 0.10`, `w_ai = 0.05`

**Tier 3 활성화 조건**:
- `top1_score < AI_BACKUP_THRESHOLD` (기본 0.35) **AND**
- `top1_score - top2_score < AI_AMBIGUITY_THRESHOLD` (기본 0.05)

### 4.3 분류 결정 로직

```
1. 13개 카테고리(OTHERS 제외)에 대해 score 계산 → sorted desc
2. top1.score ≥ CONFIDENCE_HIGH (0.55)        → 결정: top1.category, confidence = top1.score
3. top1.score ≥ CONFIDENCE_LOW  (0.30) AND
   top1.score - top2.score ≥ 0.10              → 결정: top1.category, confidence = top1.score - top2.score
4. top1.score ≥ AI_BACKUP_THRESHOLD (0.35)    → Tier 3 (AI) 호출 → 재계산
5. 그래도 미달                                  → OTHERS, confidence = top1.score
```

### 4.4 신뢰도(confidence) 컬럼

- `articles.category_confidence` (DOUBLE, default 0)
- 메인 피드 카드에 신뢰도 인디케이터 (옵션 — 관리자 모드에서만 표시)
- 어드민 대시보드에서 "저신뢰 기사" 목록 조회 → 수동 보정

### 4.5 점진 갱신 vs 전체 재분류

- **점진**: 새 기사가 임베딩 완료될 때마다 즉시 분류 (5분 주기 스케줄러)
- **전체**: 관리자가 anchor 수정 또는 가중치 수정 시 트리거 (비동기 Job)

### 4.6 article_themes와의 관계 (호환성 보존)

- 기존 article_themes(다중 테마 매핑)는 그대로 유지 — 검색/필터/큐레이션용
- `Article.category`(단일)만 하이브리드 점수 기반으로 결정
- 즉 한 기사가 [경제, 주식, 반도체] 3개 테마에 매핑돼도 메인 카테고리는 score 1위 1개만

---

## 5. DB 설계

### 5.1 신규 테이블

#### `category_anchors`

```sql
CREATE TABLE category_anchors (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    category VARCHAR(30) NOT NULL UNIQUE,
    display_name VARCHAR(50) NOT NULL,
    anchor_text TEXT NOT NULL COMMENT 'bge-m3 임베딩 입력 텍스트',
    anchor_embedding LONGTEXT COMMENT 'JSON array of 1024 floats',
    embedding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',  -- PENDING/COMPLETED/FAILED
    embedded_at TIMESTAMP NULL,
    keyword_weight DOUBLE NOT NULL DEFAULT 0.45,
    embedding_weight DOUBLE NOT NULL DEFAULT 0.40,
    source_weight DOUBLE NOT NULL DEFAULT 0.10,
    ai_weight DOUBLE NOT NULL DEFAULT 0.05,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category_anchors_active (is_active, category)
);
```

#### `article_category_scores` (디버깅 + 저신뢰 추적용)

```sql
CREATE TABLE article_category_scores (
    article_id BIGINT NOT NULL,
    category VARCHAR(30) NOT NULL,
    keyword_score DOUBLE NOT NULL DEFAULT 0,
    embedding_score DOUBLE NOT NULL DEFAULT 0,
    source_score DOUBLE NOT NULL DEFAULT 0,
    ai_score DOUBLE NOT NULL DEFAULT 0,
    total_score DOUBLE NOT NULL DEFAULT 0,
    rank_position INT NOT NULL,
    classified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (article_id, category),
    INDEX idx_category_scores_score (category, total_score DESC),
    CONSTRAINT fk_acs_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE
);
```

### 5.2 기존 테이블 변경

#### `articles` 확장

```sql
ALTER TABLE articles
    ADD COLUMN category_confidence DOUBLE NOT NULL DEFAULT 0.0,
    ADD COLUMN classified_by VARCHAR(20) NOT NULL DEFAULT 'NONE',  -- RULE/EMBEDDING/AI/HYBRID/NONE
    ADD COLUMN classified_at TIMESTAMP NULL;

CREATE INDEX idx_articles_classified_confidence
    ON articles (category, category_confidence);
```

### 5.3 시드 데이터 (V24 마이그레이션)

- 13개 카테고리(OTHERS 제외)의 anchor 텍스트 일괄 INSERT
- anchor_embedding은 NULL — 백엔드 첫 기동 시 자동 임베딩 생성

---

## 6. AI 프롬프트 레이어 상세 설계

### 6.1 Tier 3 — GPT-4o-mini 분류 프롬프트

**키**: `CLASSIFY_LOW_CONFIDENCE` (PromptTemplate 시스템 신규 등록)

**입력 변수**:
- `{title}`: 기사 제목
- `{summary}`: 기사 요약 (300자)
- `{categories}`: 후보 카테고리 + displayName 리스트
- `{top3_scores}`: top 3 카테고리와 score (디버그용)

**시스템 프롬프트**:

```
당신은 한국 뉴스 분류 전문가입니다.
주어진 기사가 어떤 카테고리에 가장 적합한지 1개 결정하세요.

카테고리 정의:
- ECONOMY: 거시경제, 금리, 환율, 무역, 통화정책
- STOCK: 개별 종목, 증시, 주식 거래
- TECH: IT, AI, 소프트웨어, 플랫폼
- CRYPTO: 가상자산, 블록체인
- REAL_ESTATE: 부동산, 주택, 청약
- POLITICS: 정치, 정부, 선거, 법안
- GLOBAL: 해외 정세, 국제 외교
- STARTUP: 스타트업, 투자유치
- SPORTS: 스포츠 경기, 선수
- ENTERTAINMENT: 연예, 음악, 영화, 드라마
- SOCIETY: 사회, 사건사고, 재해
- FOREX: 외환시장 (전문 외환 거래)
- OTHERS: 위 어디에도 속하지 않음

응답 형식 (JSON 한 줄):
{"category": "ECONOMY", "confidence": 0.85, "reason": "한국은행 기준금리 동결 관련"}
```

**호출 조건**: hybrid score top1이 0.35~0.55 + top1-top2 < 0.10
**일일 한도**: 5,000건 (비용 통제, 초과 시 OTHERS 처리)

---

## 7. API 설계

```
# 공개 (없음 — 분류는 내부 파이프라인)

# 관리자
GET    /api/v1/admin/category-anchors                # 13개 anchor 목록 + 가중치
GET    /api/v1/admin/category-anchors/{category}     # 단일 anchor 상세 + 최근 분류 통계
PUT    /api/v1/admin/category-anchors/{category}     # anchor 텍스트/가중치 수정 → 자동 재임베딩
POST   /api/v1/admin/category-anchors/reembed-all    # 전체 anchor 재임베딩 (비동기)
POST   /api/v1/admin/classification/hybrid-run       # 하이브리드 전체 재분류 (비동기, Job)
GET    /api/v1/admin/classification/hybrid-status    # 재분류 진행 상태
GET    /api/v1/admin/classification/low-confidence   # 저신뢰 기사 목록 (confidence < 0.4)
GET    /api/v1/admin/articles/{id}/category-scores   # 단일 기사의 13개 카테고리 점수
```

---

## 8. 상태 머신 (분류 파이프라인)

```
[Article 임베딩 완료] → [HybridClassifier 실행]
    │
    ├─→ top1.score ≥ 0.55             ──→ RULE/EMBEDDING/HYBRID 결정
    │
    ├─→ top1.score ≥ 0.30 + 격차 ≥ 0.10 ──→ HYBRID 결정
    │
    ├─→ top1.score ≥ 0.35 + 모호      ──→ AI 호출 (Tier 3) ──→ AI 결정
    │
    └─→ 모두 실패                     ──→ OTHERS (classified_by = NONE)
```

`classified_by` 값: `RULE | EMBEDDING | HYBRID | AI | NONE`

---

## 9. 프론트엔드 설계

### 9.1 신규 페이지: `/dashboard/category-anchors`

- 13개 카테고리 카드 그리드 (3열)
- 카드 정보: 카테고리명, anchor 텍스트(편집 가능), 가중치 4종(키워드/임베딩/소스/AI), 임베딩 상태, 최근 분류 통계 (현재 분류된 기사 수, 평균 confidence)
- "재임베딩" 버튼: anchor 텍스트 변경 후 즉시 재임베딩
- "전체 재분류" 버튼: 비동기 Job 트리거 + 진행률 표시

### 9.2 분류 신뢰도 표시 (선택)

- `ArticleCard`에 작은 색상 점 인디케이터
  - 🟢 confidence ≥ 0.7
  - 🟡 confidence 0.4~0.7
  - 🔴 confidence < 0.4
- 어드민 모드에서만 활성화 (`?debug=classification` 쿼리 또는 사용자 설정)

### 9.3 저신뢰 기사 큐레이션 UI

`/dashboard/classification/low-confidence` (또는 기존 페이지에 탭 추가):
- 저신뢰 기사 목록 (confidence < 0.4)
- 점수 막대 그래프 (13개 카테고리)
- 관리자가 직접 카테고리 변경 가능 → `classified_by = ADMIN_MANUAL`

---

## 10. 백엔드 클린 아키텍처 구조

```
domain/
└── classification/
    ├── CategoryAnchor.kt              # 도메인 엔티티
    ├── CategoryAnchorRepository.kt    # 포트
    ├── CategoryScore.kt               # Value Object (article × category 점수)
    └── ClassificationResult.kt        # 분류 결정 결과 + confidence

application/
└── classification/
    └── usecase/
        ├── HybridClassifyArticleUseCase.kt        # 메인 진입점 (단건/배치)
        ├── ComputeKeywordScoreUseCase.kt          # Tier 1 — 키워드 점수
        ├── ComputeEmbeddingScoreUseCase.kt        # Tier 2 — 임베딩 점수
        ├── ComputeSourceScoreUseCase.kt           # Tier 1 — 소스 점수
        ├── AiClassifyFallbackUseCase.kt           # Tier 3 — AI 백업
        ├── EmbedCategoryAnchorsUseCase.kt         # anchor 임베딩 갱신
        └── ManageCategoryAnchorUseCase.kt         # CRUD + 가중치 관리

infrastructure/
├── persistence/classification/
│   ├── CategoryAnchorEntity.kt
│   ├── CategoryAnchorJpaRepository.kt
│   ├── CategoryAnchorRepositoryImpl.kt
│   ├── ArticleCategoryScoreEntity.kt
│   └── ArticleCategoryScoreRepositoryImpl.kt
└── scheduler/
    └── ScrapingScheduler.kt (확장) — 5분마다 미분류 기사 하이브리드 분류

presentation/
└── rest/admin/
    └── AdminCategoryAnchorController.kt
```

---

## 11. 구현 우선순위 및 마일스톤

| 단계 | 내용 | 산출물 |
|---|---|---|
| **M1** | V24 마이그레이션 + 13개 anchor 시드 + 도메인/JPA | category_anchors, articles 확장 |
| **M2** | `EmbedCategoryAnchorsUseCase` + 스케줄러 부팅 시 자동 실행 | 13개 anchor 1024차원 임베딩 완료 |
| **M3** | 점수 계산 3종 + `HybridClassifyArticleUseCase` | 점수 모델 단위 테스트 통과 |
| **M4** | `AiClassifyFallbackUseCase` (GPT-4o-mini, 프롬프트 템플릿 등록) | Tier 3 동작 검증 |
| **M5** | 스케줄러 통합 — 임베딩 완료 기사 자동 하이브리드 분류 | 미분류 기사 자동 흡수 |
| **M6** | `AdminCategoryAnchorController` 9개 API | Swagger 문서 |
| **M7** | 프론트 — `/dashboard/category-anchors` 페이지 | UI 정상 동작 |
| **M8** | 전체 재분류 트리거 + 검증 | OTHERS ≤ 15%, TECH ≤ 15% |

---

## 12. 비기능 요구사항

- **분류 처리량**: 임베딩 완료 기사 기준 분당 200건 이상
- **anchor 재임베딩**: 13개 < 30초
- **전체 재분류 (60,000건)**: 60분 이내 완료
- **DB**: `article_category_scores`는 60,000 articles × 13 categories = 780,000 row — INSERT IGNORE / batch
- **Redis 캐싱**: anchor 임베딩 13개를 Redis에 캐싱 (TTL 1시간)
- **AI 비용**: GPT-4o-mini 입력 ~150토큰, 출력 ~30토큰, 일 5,000건 = 약 $0.30/일

---

## 13. 보안 요구사항

- `/api/v1/admin/category-anchors/**`: ADMIN 권한 필수
- 어드민 액션 로그 기록 (anchor 수정, 재분류 트리거 — 누가/언제)

---

## 14. 성공 지표 (KPI)

| 지표 | 현재 | 목표 |
|---|---:|---:|
| OTHERS 비율 | 31.9% | **≤ 15%** |
| TECH 비율 | 22.9% | **≤ 15%** (실제 IT/AI만 남김) |
| 평균 confidence | n/a | **≥ 0.55** |
| confidence < 0.4 비율 | n/a | **≤ 20%** |
| SPORTS+ENTERTAINMENT+SOCIETY+FOREX+CRYPTO 합계 | 0.7% | **≥ 5%** |
| 카테고리 탭 클릭 후 만족도(주관) | n/a | 측정 후 비교 |

---

## 15. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|---|---|---|
| anchor 텍스트 변경 시 분류 결과 급변 | 사용자 혼란 | 변경 전 미리보기(샘플 100건 시뮬레이션) |
| Tier 3 AI 비용 폭증 | 운영비 | 일일 한도 + Tier 활성화 임계치 모니터링 |
| 임베딩 미완료 기사 다수 (PENDING 57k건) | 분류 정확도 저하 | 임베딩 배치 사이즈 상향(M10 후속 작업) |
| 다중 테마 매핑과 단일 category 간 불일치 | 검색 결과 혼란 | article_themes 그대로 유지 — 검색/필터는 다중, 카테고리는 단일 명확히 분리 |
| 동음이의어 (예: "삼성" — 삼성전자 vs 삼성 라이온즈) | 오분류 | 임베딩이 컨텍스트 반영하여 자연 해결 |

---

## 16. 변경 이력

- **v1.0.0 (2026-05-17)**: 최초 작성, 하이브리드 점수 모델 + Tier 3 AI 백업 설계 확정
