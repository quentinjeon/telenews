# 📰 뉴스/공시 클러스터링 기반 큐레이션 시스템 PRD

**작성일**: 2026-05-17
**문서 버전**: v1.0.0
**제품명**: TeleNews Clustering Curation
**상위 제품**: TeleNews — 다중 소스 투자 인사이트 플랫폼
**작성자**: AI Engineering Team

---

## 1. 개요 (Overview)

### 1.1 문제 정의

현재 TeleNews는 RSS·DART 등에서 일 1,000~2,000건의 콘텐츠를 수집하지만, 아래 세 가지 핵심 문제가 있다.

| # | 문제 | 영향 |
|---|------|------|
| P1 | **수집 즉시 자동 발행** — SUMMARIZED 상태 RSS 기사가 5분 주기로 무조건 `AUTO_PUBLISHED` 전환 | 동일 사건에 대한 중복 기사가 피드를 도배 (예: 삼성전자 실적 발표 → 8개 매체 8건 노출) |
| P2 | **96% 미분류(OTHERS)** — 56,895건 중 54,495건이 `category=OTHERS` | 카테고리 필터링이 사실상 무용지물. `article_themes` 매핑은 잘 되지만 `article.category` 컬럼 동기화 누락 |
| P3 | **분류 규칙 사각지대** — 스포츠/연예/사고/사회 기사 17,046건이 테마 매핑조차 없음 | 분류 규칙 자체가 투자 도메인에만 집중되어 그 외 콘텐츠를 분류하지 못함 |

### 1.2 해결 목표

1. **수집된 기사를 즉시 발행하지 않고, "비슷한 주제"끼리 클러스터로 묶은 뒤 큐레이션** → 중복 노출 제거, 사건 단위 피드
2. **뉴스는 제목 기반 의미 클러스터링, 공시는 원문 요약 기반 + 종목/유형 그룹화**로 콘텐츠 특성별 최적화
3. **클러스터에 신뢰 임계값을 부여**해 자동 발행 가능 클러스터와 수동 검토 필요 클러스터를 분리
4. **분류 규칙 개선**: `article.category` 자동 동기화 누락 버그 수정 + 사각지대(스포츠/연예/사회) 규칙 추가 또는 명시적 SPORT/ENTERTAINMENT/SOCIETY 카테고리 신설

### 1.3 기대 효과

| 지표 | 현재 | 목표 |
|------|------|------|
| 피드 중복률 (동일 사건 N개 노출) | ~85% (8개 매체 8개 기사) | < 10% (1개 클러스터당 1개 대표 기사) |
| 카테고리 미분류율 (OTHERS) | 96.6% | < 20% |
| 자동 발행되는 클러스터 비율 | 100% (개별 기사 단위) | 60~70% (신뢰 클러스터만) |
| 관리자 검토 부담 (1일) | 1,500건 개별 검토 | 100~200개 클러스터 검토 |

---

## 2. 제품 비전

> **"매체별 중복 기사를 자동으로 묶고, 사건 단위로 피드를 운영한다."**

기존: 매체 → 기사 단위 발행
신설: 매체 → 기사 수집 → **사건 클러스터링** → 클러스터 단위 발행

사용자(투자자)는 피드에서 "**삼성전자 1Q 실적 발표 (한국경제·매경·로이터 외 5건)**" 같은 묶인 카드를 보게 되며, 카드를 펼치면 매체별 원문을 비교할 수 있다.

---

## 3. 사용자 페르소나 및 시나리오

### 3.1 페르소나

| 페르소나 | 설명 | 핵심 니즈 |
|---|---|---|
| **관리자 김민수** | 뉴스 큐레이션 담당자 (1일 5~10시간 검토) | 중복 제거, 빠른 검토, 자동화 |
| **투자자 이지은** | 일일 시장 모니터링 사용자 | 같은 사건은 1번만, 매체 비교 가능, 카테고리별 정리 |

### 3.2 시나리오

#### S1: 자동 클러스터링 → 자동 발행
1. RSS 스케줄러가 09:00~09:10 사이 한국경제·매경·로이터·블룸버그에서 "삼성전자 1Q 영업이익 6.2조" 기사 5건 수집
2. AI 요약 완료 (각 기사 SUMMARIZED 상태)
3. **임베딩 생성 (Ollama bge-m3) → 클러스터링 유즈케이스 실행**
4. 5건 모두 유사도 ≥ 0.78 → 동일 클러스터로 묶임 (대표 기사: 가장 일찍 발행된 한국경제)
5. 클러스터 조건 충족 (멤버 ≥ 3 + 신뢰 매체 포함 + 중요도 0.6+) → **자동 발행 (AUTO_PUBLISHED)**
6. 사용자 피드에는 "삼성전자 1Q 실적 (5건)" 카드 1개만 노출

#### S2: 임계값 미달 → 수동 검토 큐
1. 단일 매체(SBS뉴스)만 보도한 사회 이슈 기사 1건 수집
2. 임베딩 + 클러스터링 → 클러스터 멤버 = 1, 신뢰 매체 미포함
3. 자동 발행 조건 미달 → `PENDING_REVIEW` 상태로 관리자 검토 큐로 이동
4. 관리자가 `/dashboard/clusters` 페이지에서 검토 → 발행/보류/반려 결정

#### S3: 공시 처리 (기존 정책 유지)
1. DART에서 "삼성전자 영업(잠정)실적(공정공시)" 수집
2. 영향도 HIGH 자동 산정 → **즉시 `AUTO_PUBLISHED`** (속보성 우선, 기존 정책)
3. 동시에 백그라운드에서 클러스터링 수행 → 같은 종목·같은 유형 공시와 메타데이터로 묶임 (참고용)

---

## 4. 핵심 기능 정의

### 4.1 기능 목록

| ID | 기능 | 우선순위 |
|----|------|---------|
| F1 | 기사 임베딩 자동 생성 (Ollama bge-m3) | P0 |
| F2 | 뉴스 클러스터링 (12시간 윈도우, 제목+요약 기반) | P0 |
| F3 | 공시 클러스터링 (종목+유형 1차, 원문요약 2차) | P1 |
| F4 | 스마트 자동 발행 정책 (클러스터 임계 조건) | P0 |
| F5 | 관리자 클러스터 큐레이션 UI | P0 |
| F6 | 피드 클러스터 카드 노출 (대표 기사 + N건 묶음) | P0 |
| F7 | 분류 규칙 개선 (`article.category` 자동 동기화 + 추가 규칙) | P0 |
| F8 | 클러스터 검색/필터 (카테고리·기간·상태) | P1 |

### 4.2 F1 — 기사 임베딩 자동 생성

**입력**: SUMMARIZED 상태 article (title + summary)
**처리**:
- `title + "\n" + summary` 텍스트를 Ollama HTTP API에 전달
- `bge-m3` 모델로 1024차원 임베딩 생성
- `article_embeddings` 테이블에 JSON 저장
**결과**: `articles.embedding_status = COMPLETED`로 표시
**실패 처리**: Ollama 장애 시 Gemini API 폴백 (Phase 2 — 우선은 Ollama만)

### 4.3 F2 — 뉴스 클러스터링 (온라인 그리디)

**알고리즘**: Online Threshold Clustering
1. 임베딩 완료된 신규 NEWS 기사 1건 선택
2. 직전 12시간 윈도우 내 활성 클러스터들의 centroid 벡터 로드 (in-memory)
3. 코사인 유사도 계산 후 최대값 추출
4. **유사도 ≥ 0.78** → 가장 유사한 클러스터에 흡수
   - 멤버 추가 후 centroid 재계산 (평균 벡터)
5. **유사도 < 0.78** → 새 클러스터 생성, 해당 기사가 대표 기사
6. 12시간 이상 신규 멤버 없는 클러스터 → `ARCHIVED` 상태로 전환

**임계값(0.78)의 근거**:
- bge-m3는 의미 유사 텍스트에서 0.85+ 출력
- 같은 사건의 매체별 보도는 0.75~0.92 분포
- 다른 사건이지만 같은 종목 보도는 0.65~0.78
- 0.78이 "같은 사건"과 "같은 종목 다른 사건"의 경계

### 4.4 F3 — 공시 클러스터링

**1차 그룹화** (정확 매칭):
- `stock_code + disclosure_type`이 동일하면 같은 클러스터 후보
- 예: `005930 + 영업실적` → 모두 같은 클러스터

**2차 검증** (의미 매칭):
- DART 원문에서 GPT-4o-mini로 한 문장 요약 생성 → `disclosure_summaries` 테이블 저장
- 1차 후보들끼리 요약 임베딩 유사도 ≥ 0.85 확인 (분기 다른 실적은 분리)

**HIGH 영향도 공시**:
- 클러스터링과 별개로 **즉시 AUTO_PUBLISHED** (속보성)
- 클러스터 메타데이터는 백그라운드에서 부여

### 4.5 F4 — 스마트 자동 발행 정책

**클러스터가 다음 조건을 **모두** 만족하면 자동 발행 (대표 기사 → AUTO_PUBLISHED)**:

| 조건 | 임계값 |
|------|--------|
| C1: 멤버 수 | ≥ 3건 (3개 이상 매체가 같은 사건 보도) |
| C2: 신뢰 매체 포함 | 최소 1개 (한국경제·매경·연합·BBC·Reuters·CNBC 등 화이트리스트) |
| C3: 평균 중요도 | ≥ 0.5 (AI 산정 importanceScore 평균) |
| C4: 클러스터 카테고리 | 화이트리스트 (ECONOMY/STOCK/TECH/POLITICS/GLOBAL/STARTUP/CRYPTO/REAL_ESTATE) — 스포츠/연예는 제외 |

**조건 미달 클러스터** → `PENDING_REVIEW` 상태, 관리자 검토 큐로 이동
**단일 멤버 클러스터** → 신뢰 매체 + 중요도 0.7+ 시 자동 발행, 아니면 PENDING_REVIEW

### 4.6 F5 — 관리자 클러스터 큐레이션 UI

**라우트**: `/dashboard/clusters`

**페이지 구성**:
- 상단: 통계 카드 (대기 클러스터 수, 오늘 자동 발행 수, 평균 멤버 수)
- 좌측 필터: 카테고리, 상태(PENDING/PUBLISHED/REJECTED/ARCHIVED), 기간
- 메인: 클러스터 카드 목록 (대표 제목, 멤버 수 N, 매체 리스트, 중요도, 카테고리)
- 우측 패널: 선택한 클러스터 상세 (멤버 기사 전체 목록, 유사도 점수)
- 액션: 발행 / 반려 / 보류 / 멤버 분리 / 클러스터 병합

### 4.7 F6 — 피드 클러스터 카드

기존 `ArticleCard`를 확장하여 **클러스터 그룹 카드**로 표시:
- 대표 기사 제목 + 요약
- 우상단 뱃지: "+N건" (멤버 수)
- 펼치면 매체별 기사 리스트 표시 (제목·매체·시각)
- 클릭 → 대표 기사 상세 페이지 (멤버 매체 리스트 + 비교 보기 포함)

### 4.8 F7 — 분류 규칙 개선

**문제 1: `article.category` 자동 동기화 누락 (37,457건이 OTHERS)**

원인: `ClassifyArticleUseCase`는 `Article.updateCategory()`를 호출하지만, RSS 수집 → AI 요약 후 분류 호출이 빠진 코드 경로 존재. 또는 V7 마이그레이션 이후 누적된 unsynced 기사.

**해결**:
1. 즉시 백필 SQL: `articles.category`를 `article_themes` 매핑의 최고 우선순위 테마 기반으로 일괄 재계산
2. AI 요약 완료 시점에 `ClassifyArticleUseCase.classifyArticle()` 호출 보장 (`SummarizeRssArticlesUseCase` 내 후처리)
3. 분류 시 `article.category`를 반드시 업데이트하는 로직 재검증

**문제 2: 분류 규칙 사각지대 (17,046건 미매칭)**

추가 카테고리 신설:
- `SPORTS` (스포츠) — KBO/축구/올림픽 키워드
- `ENTERTAINMENT` (연예) — 가수/배우/방송 키워드
- `SOCIETY` (사회) — 사건사고/지역소식 키워드 (low priority, 자동발행 화이트리스트 제외)

이들 카테고리 기사는 **자동 발행 화이트리스트에서 제외**되어 피드에 자동 노출되지 않음 (관리자 명시적 발행 필요).

**분류 규칙 추가 (V22)**:
| 카테고리 | 키워드 예시 | 우선순위 |
|---|---|---|
| SPORTS | "KBO/MLB/축구/야구/올림픽/감독/경기/우승/선수" | 35 |
| ENTERTAINMENT | "배우/가수/드라마/영화/방송/연예인/뮤직비디오/콘서트" | 35 |
| SOCIETY | "사고/실종/화재/범죄/검찰/경찰/구속/지역축제" | 40 |
| FINANCE/외환(FOREX) 강화 | "환율/달러/엔화/위안화/유로화" | 15 |

---

## 5. DB 설계

### 5.1 신규 테이블

#### article_embeddings
```sql
CREATE TABLE article_embeddings (
    article_id    BIGINT PRIMARY KEY,
    embedding     LONGTEXT NOT NULL COMMENT 'JSON array float[1024]',
    model         VARCHAR(50) NOT NULL COMMENT 'bge-m3, text-embedding-3-small 등',
    dimensions    INT NOT NULL COMMENT '벡터 차원 (1024)',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_emb_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    INDEX idx_emb_model (model)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### article_clusters
```sql
CREATE TABLE article_clusters (
    id                       BIGINT AUTO_INCREMENT PRIMARY KEY,
    representative_article_id BIGINT NOT NULL COMMENT '대표 기사 ID',
    content_type             VARCHAR(20) NOT NULL COMMENT 'NEWS | DISCLOSURE',
    category                 VARCHAR(30) NOT NULL DEFAULT 'OTHERS',
    label                    VARCHAR(500) NULL COMMENT '클러스터 대표 제목 (대표 기사 제목 복사)',
    centroid                 LONGTEXT NOT NULL COMMENT 'JSON array float[1024]',
    member_count             INT NOT NULL DEFAULT 1,
    source_count             INT NOT NULL DEFAULT 1 COMMENT '유니크 매체 수',
    avg_importance           DOUBLE NOT NULL DEFAULT 0.0,
    has_trusted_source       BOOLEAN NOT NULL DEFAULT FALSE,
    status                   VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW'
                             COMMENT 'PENDING_REVIEW | AUTO_PUBLISHED | PUBLISHED | REJECTED | ARCHIVED',
    first_seen_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    published_at             TIMESTAMP NULL,
    review_note              TEXT NULL,

    CONSTRAINT fk_cluster_rep FOREIGN KEY (representative_article_id) REFERENCES articles(id),
    INDEX idx_cluster_status (status),
    INDEX idx_cluster_category (category),
    INDEX idx_cluster_first_seen (first_seen_at),
    INDEX idx_cluster_content_type (content_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### article_cluster_members
```sql
CREATE TABLE article_cluster_members (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    cluster_id        BIGINT NOT NULL,
    article_id        BIGINT NOT NULL,
    similarity        DOUBLE NOT NULL COMMENT 'centroid와의 코사인 유사도 (0.0~1.0)',
    is_representative BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_member_cluster FOREIGN KEY (cluster_id) REFERENCES article_clusters(id) ON DELETE CASCADE,
    CONSTRAINT fk_member_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    UNIQUE KEY uk_cluster_article (cluster_id, article_id),
    INDEX idx_member_article (article_id),
    INDEX idx_member_similarity (similarity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### disclosure_summaries (공시 본질 한 문장 요약)
```sql
CREATE TABLE disclosure_summaries (
    article_id    BIGINT PRIMARY KEY,
    one_line      VARCHAR(500) NOT NULL COMMENT 'GPT-4o-mini 1문장 요약',
    generated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    model         VARCHAR(50) NOT NULL DEFAULT 'gpt-4o-mini',

    CONSTRAINT fk_disc_sum_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 5.2 articles 테이블 확장

```sql
ALTER TABLE articles
    ADD COLUMN cluster_id BIGINT NULL COMMENT '소속 클러스터 ID' AFTER feed_score,
    ADD COLUMN embedding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        COMMENT 'PENDING | COMPLETED | FAILED' AFTER cluster_id,
    ADD INDEX idx_articles_cluster (cluster_id),
    ADD INDEX idx_articles_embedding_status (embedding_status),
    ADD CONSTRAINT fk_articles_cluster FOREIGN KEY (cluster_id) REFERENCES article_clusters(id) ON DELETE SET NULL;
```

### 5.3 ArticleStatus 확장
```kotlin
enum class ArticleStatus {
    DRAFT, SUMMARIZED,
    PENDING_REVIEW,   // ⭐ 신규 — 클러스터 검토 대기 (수집 직후 자동 발행 차단)
    REVIEW_PENDING,   // 기존 (수동 검토 대기)
    IN_REVIEW,
    PUBLISHED, AUTO_PUBLISHED, REJECTED, ON_HOLD, ARCHIVED,
}
```

---

## 6. AI / 임베딩 레이어 상세 설계

### 6.1 Ollama 인프라

**docker-compose.yml 추가**:
```yaml
ollama:
  image: ollama/ollama:latest
  container_name: telenews-ollama
  ports:
    - "11434:11434"
  volumes:
    - ollama-data:/root/.ollama
  restart: unless-stopped
  healthcheck:
    test: ["CMD", "curl", "-f", "http://localhost:11434/api/tags"]
    interval: 30s
```

**최초 1회**: `docker exec telenews-ollama ollama pull bge-m3`

### 6.2 임베딩 호출 인터페이스 (Hexagonal Port)

```kotlin
// domain/embedding/EmbeddingPort.kt
interface EmbeddingPort {
    suspend fun embed(text: String): FloatArray
    suspend fun embedBatch(texts: List<String>): List<FloatArray>
    val modelName: String
    val dimensions: Int
}
```

**구현체**:
- `OllamaEmbeddingAdapter` (Primary) — `POST http://localhost:11434/api/embeddings`
- `GeminiEmbeddingAdapter` (Fallback, Phase 2)

### 6.3 공시 1줄 요약 프롬프트

기존 `PromptTemplateLoader`에 신규 키 추가: `DISCLOSURE_ONELINE_SUMMARY`

```
당신은 공시 분석 전문가다. 다음 공시 원문을 1문장(80자 이내)으로 핵심만 요약하라.
다른 공시와 의미 비교가 가능하도록 종목·유형·핵심 수치를 포함하라.

[종목] {stockName} ({stockCode})
[공시명] {reportName}
[원문 요약 또는 메타]
{rawText}

[출력 형식]
한 문장 요약: ...
```

---

## 7. API 설계

### 7.1 클러스터 관리 (관리자)

| Method | Path | 설명 |
|---|---|---|
| GET | `/api/v1/admin/clusters` | 클러스터 목록 (상태·카테고리·기간 필터) |
| GET | `/api/v1/admin/clusters/{id}` | 클러스터 상세 (멤버 + 유사도) |
| POST | `/api/v1/admin/clusters/{id}/publish` | 클러스터 발행 (대표 기사 PUBLISHED) |
| POST | `/api/v1/admin/clusters/{id}/reject` | 클러스터 반려 |
| POST | `/api/v1/admin/clusters/{id}/merge` | 다른 클러스터에 병합 |
| POST | `/api/v1/admin/clusters/{id}/split` | 멤버 일부 분리 |
| POST | `/api/v1/admin/clusters/recluster` | 강제 재클러스터링 (배치 트리거) |

### 7.2 피드 (사용자)

기존 `GET /api/v1/articles`에 응답 확장:
- `cluster: { id, label, memberCount, sources: [매체명…] } | null`

신규:
- `GET /api/v1/articles/{id}/cluster-members` — 클러스터 동료 기사 조회

---

## 8. 상태 머신

### 8.1 Article 상태 전환 (변경 사항만)

```
            ┌─→ (조건 충족) ─→ AUTO_PUBLISHED
            │
SUMMARIZED ─┼─→ (조건 미달) ─→ PENDING_REVIEW  ─→ PUBLISHED / REJECTED / ON_HOLD
            │
            └─→ (공시 HIGH) ─→ AUTO_PUBLISHED (즉시, 클러스터 메타 사후 부여)
```

기존 `5분 주기 AutoPublishUseCase`가 **클러스터 임계 조건 평가 → 자동 발행 분기**로 변경.

### 8.2 Cluster 상태 전환

```
[신규 클러스터 생성]
        ↓
PENDING_REVIEW ──→ (자동 조건 충족) ──→ AUTO_PUBLISHED
        │
        ├──→ (관리자 발행) ──→ PUBLISHED
        ├──→ (관리자 반려) ──→ REJECTED
        └──→ (12시간 신규 멤버 없음) ──→ ARCHIVED
```

---

## 9. 프론트엔드 설계

### 9.1 라우트
- `/dashboard/clusters` — 클러스터 큐레이션 메인
- `/dashboard/clusters/[id]` — 클러스터 상세

### 9.2 컴포넌트
- `ClusterListPage` — 필터 + 카드 그리드
- `ClusterCard` — 대표 제목 + 멤버 수 + 매체 칩 + 액션 버튼
- `ClusterDetailPanel` — 멤버 기사 전체 + 유사도 + 병합/분리 UI
- `ClusterStatsCards` — 통계 (대기/자동발행/평균 멤버 등)

### 9.3 피드 영향
- `ArticleCard`에 클러스터 정보 표시 (멤버 수 뱃지, "이 사건 다른 매체 보기" 링크)
- 메인 피드 정렬에서 동일 클러스터 중복 노출 자동 억제

---

## 10. 백엔드 클린 아키텍처 구조

```
backend/
└── src/main/kotlin/com/telenews/
    ├── domain/
    │   ├── cluster/
    │   │   ├── ArticleCluster.kt          # 도메인 엔티티
    │   │   ├── ClusterMember.kt
    │   │   ├── ClusterStatus.kt           # enum
    │   │   ├── ArticleClusterRepository.kt
    │   │   └── ClusterMemberRepository.kt
    │   └── embedding/
    │       ├── ArticleEmbedding.kt
    │       ├── EmbeddingPort.kt
    │       └── ArticleEmbeddingRepository.kt
    │
    ├── application/
    │   ├── embedding/usecase/
    │   │   ├── GenerateEmbeddingUseCase.kt
    │   │   └── EmbeddingBackfillUseCase.kt
    │   ├── cluster/usecase/
    │   │   ├── AssignArticleToClusterUseCase.kt   # 신규 기사 → 기존 클러스터 흡수 or 새 생성
    │   │   ├── BuildClusterBatchUseCase.kt        # 배치 클러스터링 (대량 백필)
    │   │   ├── ApplyClusterPublishRulesUseCase.kt # 자동 발행 정책 평가
    │   │   ├── ManageClusterUseCase.kt            # 발행/반려/병합/분리
    │   │   └── GetClustersUseCase.kt
    │   └── feed/usecase/
    │       └── AutoPublishUseCase.kt              # 변경: 클러스터 기반 분기 로직
    │
    ├── infrastructure/
    │   ├── ai/
    │   │   ├── OllamaEmbeddingAdapter.kt          # primary
    │   │   ├── OllamaEmbeddingProperties.kt
    │   │   └── GeminiEmbeddingAdapter.kt          # fallback (Phase 2)
    │   └── persistence/
    │       ├── cluster/
    │       │   ├── ArticleClusterEntity.kt
    │       │   ├── ClusterMemberEntity.kt
    │       │   └── *Repository
    │       └── embedding/
    │           ├── ArticleEmbeddingEntity.kt
    │           └── ArticleEmbeddingRepositoryImpl.kt
    │
    └── presentation/rest/admin/
        └── AdminClusterController.kt
```

---

## 11. 구현 우선순위 및 마일스톤

| 마일스톤 | 범위 | 예상 소요 |
|---|---|---|
| **M1: 인프라** | Ollama Docker 추가 + bge-m3 pull + 헬스체크 통과 | 0.5일 |
| **M2: DB & 도메인** | V22 마이그레이션 + 도메인 엔티티 + JPA | 1일 |
| **M3: 임베딩 파이프라인** | OllamaEmbeddingAdapter + GenerateEmbeddingUseCase + 스케줄러 통합 | 1일 |
| **M4: 클러스터링 코어** | AssignArticleToClusterUseCase (그리디 알고리즘) + 배치 백필 | 1.5일 |
| **M5: 자동 발행 정책 변경** | AutoPublishUseCase 클러스터 기반 분기 + 신뢰 매체 화이트리스트 | 0.5일 |
| **M6: 분류 규칙 개선** | article.category 백필 SQL + 신규 카테고리(SPORTS/ENTERTAINMENT/SOCIETY) | 1일 |
| **M7: 관리자 API** | AdminClusterController + DTO + 권한 | 0.5일 |
| **M8: 프론트엔드 UI** | /dashboard/clusters + 상세 + 통계 카드 | 1.5일 |
| **M9: 피드 통합** | ArticleCard 클러스터 정보 + 중복 억제 | 0.5일 |
| **M10: QA/검증** | 실제 12시간 누적 후 클러스터 품질 점검 + 임계값 튜닝 | 1일 |

**총 예상 소요**: ~9일 (1.5주)

---

## 12. 비기능 요구사항

| 항목 | 요구사항 |
|---|---|
| 임베딩 처리 시간 | 평균 < 200ms / 건 (Ollama bge-m3 CPU 기준) |
| 클러스터링 처리 시간 | 신규 기사 1건 흡수 < 500ms (12시간 윈도우 500 클러스터 가정) |
| 배치 백필 (5만건) | 야간 6시간 내 완료 |
| API 응답 (클러스터 목록 100건) | < 500ms |
| Ollama 메모리 | < 3GB |
| Ollama 디스크 | < 3GB |
| DB 추가 용량 (1만건 임베딩) | ~60MB (1024 float × 4byte × 10000 + JSON overhead) |

---

## 13. 보안 요구사항

- Ollama는 **localhost 바인딩만 허용**, 외부 노출 금지 (Docker 내부 네트워크)
- 클러스터 관리 API는 `ROLE_ADMIN` 권한 필수
- 임베딩 텍스트는 외부로 전송되지 않음 (로컬 처리)
- Gemini 폴백 사용 시 API Key는 AWS Secrets Manager 또는 `.env` 관리

---

## 14. 성공 지표 (KPI)

| 지표 | 측정 방법 | 목표 |
|---|---|---|
| 피드 중복률 | 같은 사건 N개 노출 ÷ 전체 노출 | < 10% |
| OTHERS 카테고리 비율 | OTHERS / 전체 | < 20% |
| 자동 발행 클러스터 비율 | AUTO_PUBLISHED / 전체 클러스터 | 60~70% |
| 클러스터 정밀도 (수동 sampling) | 같은 사건끼리 묶였는지 50개 표본 검증 | ≥ 90% |
| 클러스터 재현율 (수동 sampling) | 누락 없이 모두 묶였는지 | ≥ 85% |
| 임베딩 실패율 | FAILED / 전체 | < 1% |

---

## 15. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|---|---|---|
| Ollama 컨테이너 다운 | 임베딩 생성 중단 | 헬스체크 + 재시작 정책 + Gemini 폴백 어댑터 |
| 임계값(0.78)이 부적절 | 과묶음 or 분산 | 50건 표본으로 0.70/0.75/0.78/0.82 비교 후 튜닝 |
| 12시간 윈도우 메모리 부담 | OOM | 윈도우 내 클러스터 centroid만 메모리, 멤버는 lazy |
| 분류 규칙 OTHERS 동기화 실패 | 카테고리 필터 무용 | 야간 배치로 article.category 재계산 (안전망) |
| 공시 HIGH 즉시 발행과 클러스터 정합성 | HIGH 발행 후 클러스터에 묶이지 않음 | 발행 후 비동기로 클러스터 메타 부여 |

---

## 16. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|---|---|---|---|
| v1.0.0 | 2026-05-17 | 최초 작성 — 뉴스/공시 클러스터링 + 스마트 자동 발행 + 분류 규칙 개선 | AI Engineering Team |

---

## 부록 A — 분류 규칙 개선 상세

### A.1 즉시 백필 SQL (V22 포함)

```sql
-- article_themes 기반으로 article.category 재계산
-- 최고 우선순위 매핑 테마의 slug → ArticleCategory enum 매핑
UPDATE articles a
INNER JOIN (
    SELECT at.article_id,
           t.slug AS theme_slug,
           ROW_NUMBER() OVER (PARTITION BY at.article_id ORDER BY cr.priority ASC) AS rn
    FROM article_themes at
    INNER JOIN themes t ON t.id = at.theme_id
    LEFT JOIN category_rules cr ON cr.id = at.rule_id
) ranked ON ranked.article_id = a.id AND ranked.rn = 1
SET a.category = CASE ranked.theme_slug
    WHEN 'economy'        THEN 'ECONOMY'
    WHEN 'stock'          THEN 'STOCK'
    WHEN 'crypto'         THEN 'CRYPTO'
    WHEN 'real-estate'    THEN 'REAL_ESTATE'
    WHEN 'tech'           THEN 'TECH'
    WHEN 'semiconductor'  THEN 'TECH'
    WHEN 'ai'             THEN 'TECH'
    WHEN 'startup'        THEN 'STARTUP'
    WHEN 'politics'       THEN 'POLITICS'
    WHEN 'global'         THEN 'GLOBAL'
    WHEN 'energy'         THEN 'OTHERS'
    WHEN 'bio-health'     THEN 'OTHERS'
    ELSE 'OTHERS'
END
WHERE a.category = 'OTHERS';
```

### A.2 신규 카테고리 키워드 규칙 (V22 시드)

| 카테고리 | 키워드 |
|---|---|
| SPORTS | KBO, MLB, 야구, 축구, 농구, 배구, 골프, 올림픽, 월드컵, 감독, 경기, 우승, 메달, 선수, 구단, [포토], [사진], 출루, 홈런 |
| ENTERTAINMENT | 배우, 가수, 아이돌, 드라마, 영화, 방송, 예능, 콘서트, 데뷔, OST, K-POP, 결혼, 열애, 이혼, 사망(연예인) |
| SOCIETY | 사고, 실종, 화재, 범죄, 검찰, 경찰, 구속, 사망(일반), 살인, 마약, 음주운전, 폭행, 지역축제, 폭염, 한파 |

이 카테고리들은 클러스터링은 수행하지만 **자동 발행 화이트리스트 제외** → 관리자가 명시적으로 발행해야 피드에 노출.

