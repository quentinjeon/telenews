# 🧭 DB 기반 클린코드 / 클린아키텍처 감사 보고서 (Audit & Migration Plan)

**작성일**: 2026-05-17  
**문서 버전**: v1.0.0  
**대상 범위**: 백엔드 전 도메인 (`backend/src/main/kotlin/com/telenews/**`) + Flyway 마이그레이션 V1 ~ V24  
**참조 규칙**: `.cursor/rules/db-lite.mdc`, `.cursor/rules/backend.mdc`, `.cursor/rules/project.mdc`  
**최신 개발 현황**: `agents.md` (Phase 4.7 완료 / Phase 4 진행 중), `LOCK.md` (병렬 작업 5개 진행 중)  

> ⚠️ **이 문서는 기획서입니다. 코드/스키마 변경은 포함되어 있지 않습니다.**  
> 변경은 LOCK.md 의 `DEV-DB-XXX`, `DEV-BE-DOM-XXX` 작업 슬롯을 통해 별도 에이전트가 진행합니다.

---

## 0. TL;DR (요약)

| 영역 | 상태 | 핵심 메시지 |
|---|---|---|
| Flyway 마이그레이션 정합성 | ⚠️ **부분 위반** | V1~V24까지 24개 실제 적용 vs `db-lite.mdc`는 V9까지만 기록 → 규칙 문서 최신화 필수 |
| 도메인 ↔ JPA 분리 | 🟢 **양호** | 33개 JPA Entity 모두 `infrastructure/persistence/**` 에 위치, 도메인 폴더에 `@Entity` 0건 |
| 도메인 ← Spring 의존성 누수 | ❌ **위반 2건** | `ArticleRepository.kt`, `ArticleClusterRepository.kt` 에서 `org.springframework.data.domain.{Page, Pageable}` import |
| ArchUnit 보호망 | ⚠️ **부족** | `jakarta.persistence` 검사만 있음 → `org.springframework` 누수 검출 불가 |
| 도메인 모델 ↔ JPA 컬럼 일치 | ✅ **해소 (2026-05-17)** | `Article` 에 `clusterId`, `embeddingStatus` 추가 + `toDomain/fromDomain` 동기화 — `DEV-BE-DOM-AUDIT-004` |
| 통합 콘텐츠 모델 규칙 (db-lite.mdc) | ⚠️ **반쪽 충족** | `content_type`, `content_hash` 컬럼 존재 ✅ / 그러나 **`content_hash` UNIQUE 제약 미적용** (INDEX만) ❌ |
| DART 중복 방지 규칙 | ❌ **위반** | `disclosure_details.dart_rcept_no` UNIQUE 제약 없음 (INDEX만) |
| 모든 테이블 `updated_at` 규칙 | ⚠️ **다수 예외** | 7개 이벤트성/시계열 테이블은 `updated_at` 없음 — 규칙 문서에 명시적 예외 처리 필요 |
| 클러스터/임베딩 신규 도메인 | ⚠️ **포트 누락** | `EmbeddingPort` 는 application 이 아니라 `domain/embedding/` 에 위치 (의존성 역전 위치 부정확) |
| 사용자 도메인 어댑터 | ❌ **누락 4건** | `UserPortfolio/UserDecision/UserWatchlist/SignalFactor/SignalAccuracyCheck/TechnicalIndicator` RepositoryImpl 부재 |
| Soft Delete 규칙 (db-lite.mdc) | ⚠️ **부분 적용** | `generated_contents`, `content_generation_jobs` 만 `deleted_at` 사용, 다른 테이블 미적용 |
| **Phase 5 잔여 스키마** | 📋 **신규 필요** | `market_flows`, `user_custom_themes`, `stock_insights`, `stock_insight_history` 등 미생성 |

---

## 1. 현재 마이그레이션 인벤토리 (실제 적용 vs db-lite.mdc 기록)

### 1.1 실제 적용된 마이그레이션 (24개)

| V | 적용일 | 핵심 변경 | 새 테이블 / 컬럼 | 비고 |
|---|---|---|---|---|
| **V1** | 초기 | 초기 스키마 | `channels`, `raw_messages`, `articles` | ✅ db-lite.mdc 일치 |
| **V2** | - | 큐레이션 + 멀티소스 | + `stocks`, `article_stock_tags` / `articles.source_type`, `original_url`, `author`, `thumbnail_url`, `reviewed_by/at`, `reject_reason`, `editor_note` / `raw_messages.content_hash` | ✅ 일치 |
| **V3** | - | 테마 시스템 | + `themes`, `source_themes`, `article_themes` | ✅ 일치 |
| **V4** | - | 시드 | 20개 RSS 소스 + 12개 테마 + N:M 매핑 | ✅ 일치 |
| **V5** | - | 분류 규칙 | + `category_rules` / `article_themes.rule_id` | ✅ 일치 |
| **V6** | - | 분류 규칙 시드 | 30개 KEYWORD/SOURCE_BASED 규칙 | ✅ 일치 |
| **V7** | - | 카테고리 백필 | `articles.category` ← `article_themes` slug | ✅ 일치 |
| **V8** | - | RSS 교체 | SBS→MoneyToday 등 | ✅ 일치 |
| **V9** | - | 이데일리→뉴시스 | RSS 소스 1건 교체 | ✅ 일치 |
| **V10** | 2026-04-14 | **통합 콘텐츠 모델** | + `disclosure_details` / `articles.content_type`(+5 idx), `content_hash`(idx) / `stocks.dart_corp_code` / `category_rules.content_type` | ❌ **db-lite.mdc 미반영** |
| **V11** | 2026-04-14 | 종목 차트×뉴스 | + `stock_prices`, `stock_news_daily_summary` | ❌ 미반영 |
| **V12** | 2026-04-14 | 공시 영향도 + 리서치 | + `research_details` / `disclosure_details.impact_level`, `impact_direction` | ❌ 미반영 |
| **V13** | 2026-04-14 | 종목 시드 | 25개 한미 종목 | ❌ 미반영 |
| **V14** | 2026-04-14 | 더미 주가 60일치 | 5개 종목 × 60일 캔들 | ⚠️ **프로덕션 더미 — 운영 전 정리 필요** |
| **V15** | 2026-04-14 | **사용자 + 에이전트 시그널** | + `users`, `agent_signals`, `agent_signal_factors`, `signal_accuracy_checks` | ❌ 미반영 |
| **V16** | 2026-04-14 | 사용자 개인화 | + `user_portfolios`, `user_decisions`, `user_watchlists` | ❌ 미반영 |
| **V17** | 2026-04-14 | 지표 + 브리핑 + 알림 | + `technical_indicators`, `daily_briefings`, `notifications`, `agent_conversations` | ❌ 미반영 |
| **V18** | 2026-04-14 | 전문 수집 고도화 | + `channel_scrape_configs` / `articles.rss_description`, `full_content`, `content_source`, `content_length` | ❌ 미반영 |
| **V19** | 2026-04-14 | **콘텐츠 생성 시스템** | + `content_generation_jobs`, `content_job_sources`, `generated_contents` (Soft Delete) | ❌ 미반영 |
| **V20** | 2026-04-14 | **프롬프트 관리** | + `prompt_templates`, `prompt_dry_run_logs` + 8개 시드 | ❌ 미반영 |
| **V21** | 2026-05-11 | **뉴스피드 자동 발행** | + `article_view_history`, `publish_rules`, `feed_settings` / `articles.view_count`, `published_by`, `feed_score` | ❌ 미반영 |
| **V22** | 2026-05-17 | **클러스터링 시스템** | + `article_embeddings`, `article_clusters`, `article_cluster_members`, `disclosure_summaries` / `articles.cluster_id`, `embedding_status` + 신규 테마(스포츠/연예/사회) | ❌ 미반영 |
| **V23** | 2026-05-17 | 클러스터 트렌딩 | `article_clusters.trending_score` | ❌ 미반영 |
| **V24** | 2026-05-17 | **하이브리드 분류** | + `category_anchors`, `article_category_scores` / `articles.category_confidence`, `classified_by`, `classified_at` | ❌ 미반영 |

### 1.2 db-lite.mdc 의 마이그레이션 표 갭

규칙 문서는 `V9` 까지만 기록되어 있고, `V10/V11+` 를 "예정" 으로 표기하지만 실제로는 모두 적용됨.  
→ **반드시 최신화 필요** (본 문서와 함께 db-lite.mdc 동시 PR).

---

## 2. 클린아키텍처 위반 항목 (코드 레벨)

### 2.1 도메인 레이어 → Spring Data 의존성 누수 (P0 🔴)

> 규칙: `backend.mdc` "도메인 엔티티는 외부 의존성 없음", `db-lite.mdc` "도메인 엔티티(순수 Kotlin)와 JPA 엔티티(@Entity)는 반드시 분리"

| 파일 | 위반 import | 문제 |
|---|---|---|
| `backend/src/main/kotlin/com/telenews/domain/article/ArticleRepository.kt` | `org.springframework.data.domain.Page`, `Pageable` | 도메인 포트가 Spring 타입 직접 노출 — 다른 런타임(예: 배치 잡 / 단위 테스트)에서 재사용 어려움 |
| `backend/src/main/kotlin/com/telenews/domain/cluster/ArticleClusterRepository.kt` | 동일 | 동일 |

**영향**:
- 도메인 레이어가 Spring 라이브러리에 묶임 → ArchUnit 으로 자동 검출되지 않아 향후 더 누수될 위험.
- ProcessArticleUseCase 등의 application 유즈케이스가 `Page<Article>` 을 그대로 받아 컨트롤러로 전달 → 페이지네이션 추상화 부재.

**리팩터링 기획 (개발 슬롯 권장: `DEV-BE-DOM-AUDIT-001`)**:
1. `domain/common/` 에 자체 `PageQuery(page, size, sort)`, `PageResult<T>(items, totalElements, totalPages, page, size)` 도입.
2. `ArticleRepository`, `ArticleClusterRepository` 의 `Pageable / Page` → `PageQuery / PageResult` 로 시그니처 변경.
3. `infrastructure/persistence/...RepositoryImpl` 에서 Spring `PageRequest` ↔ `PageQuery` 변환.
4. ArchUnit 규칙 추가: 도메인 패키지가 `org.springframework..` 에 의존 금지.

### 2.2 도메인 ↔ JPA 컬럼 불일치 (P1 🟡) — ✅ 해소 (2026-05-17)

> 옵션 A로 적용 완료. `Article` 에 `clusterId: Long?`, `embeddingStatus: EmbeddingStatus` 필드를 추가하고 `ArticleEntity.toDomain/fromDomain` 매핑을 보강했습니다. 추가로 `embedding_status` 컬럼이 `String` 으로 매핑되어 있던 것을 `@Enumerated(EnumType.STRING)` 으로 강타입 전환했고, `ArticleJpaRepository.updateEmbeddingStatus(status: String)` → `status: EmbeddingStatus` 시그니처 변경 + 호출부(`GenerateEmbeddingUseCase`) 동기화.

`ArticleEntity` 는 V22 이후 `clusterId`, `embeddingStatus` 컬럼을 보유하지만, 도메인 `Article` 데이터 클래스에는 해당 필드가 없음.

```105:130:backend/src/main/kotlin/com/telenews/infrastructure/persistence/article/ArticleEntity.kt
    @Column(name = "view_count", nullable = false)
    var viewCount: Int = 0,
    ...
    @Column(name = "cluster_id")
    var clusterId: Long? = null,

    @Column(name = "embedding_status", nullable = false, length = 20)
    var embeddingStatus: String = "PENDING",
```

**문제**:
- 도메인이 변경된 컬럼을 모르므로, `toDomain()` 호출 시 데이터 소실 발생.
- `ArticleEntity.fromDomain()` 으로 다시 저장 시 두 컬럼이 디폴트값으로 덮어쓰일 위험 (현재는 `var` + DB UPDATE 시 영향, JPA `merge` 시점에 따라 다름).
- 클린코드 SRP 관점에서 "도메인 행위 로직" 과 "JPA 영속 모델" 의 동기화 실패.

**리팩터링 기획**:
- 옵션 A (권장): `Article` 도메인에 `clusterId: Long?`, `embeddingStatus: EmbeddingStatus` 필드 추가하고 `toDomain/fromDomain` 매핑 보강. 클러스터 멤버십이 도메인 모델의 일부임을 인정.
- 옵션 B: `ArticleEntity` 에서 두 컬럼을 제거하고, 별도 `ArticleClusterMembershipEntity` (이미 `article_cluster_members` 테이블 존재) 와 `articles.cluster_id` 컬럼을 삭제하는 마이그레이션 V25 작성. 단, 트렌딩/검색 성능을 고려하면 옵션 A 가 현실적.

### 2.3 ArchUnit 보호망 강화 (P0 🔴)

```46:56:backend/src/test/kotlin/com/telenews/architecture/ArchitectureTest.kt
        it("domain 엔티티는 JPA 어노테이션을 사용하지 않는다") {
            ArchRuleDefinition.noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("jakarta.persistence..")
                .check(importedClasses)
        }
```

`jakarta.persistence` 는 검사하지만 `org.springframework..` 는 통과시킴 → 2.1 누수가 그대로 통과한 이유.

**개선 기획**:
- 새 케이스: `domain 패키지가 org.springframework, com.fasterxml.jackson, jakarta.servlet, org.hibernate 에 의존 금지`.
- 새 케이스: `application 패키지가 jakarta.persistence, org.hibernate 에 의존 금지`.
- 새 케이스: `..infrastructure.persistence.. 패키지에만 @Entity 가 존재`.
- 새 케이스: `domain..Repository 는 인터페이스여야 한다` (현재 일부 누락 가능성 확인 필요).

### 2.4 어댑터(RepositoryImpl) 누락 (P1 🟡)

`infrastructure/persistence/` 하위에 JpaRepository 만 있고 도메인 포트 어댑터가 부재한 경우.

| 도메인 포트 | JpaRepository | RepositoryImpl | 상태 |
|---|---|---|---|
| `UserPortfolioRepository` | ❌ (없음) | ❌ | **누락 2건** |
| `UserDecisionRepository` | ❌ | ❌ | **누락 2건** |
| `UserWatchlistRepository` | ❌ | ❌ | **누락 2건** |
| `SignalFactorRepository` | `agent/` 에 Entity만 있음 | ❌ | **누락 2건** |
| `SignalAccuracyCheckRepository` | Entity만 | ❌ | **누락 2건** |
| `TechnicalIndicatorRepository` | Entity만 | ❌ | **누락 2건** |
| `ClusterMemberRepository` | ❌ | ❌ | **누락 2건** |
| `ArticleEmbeddingRepository` | `ArticleEmbeddingJpaRepository` 존재 | ❌ | **어댑터 누락** |

> ⚠️ V15/V16/V17 (사용자, 시그널 적중률 추적) 의 도메인 포트는 정의되어 있으나 인프라 측 어댑터가 비어 있음.  
> → 현재 `agents.md` 의 "Phase 4: 시그널 적중률 자동 추적 배치" 가 진행 중인 이유와 일치 (LOCK.md `DEV-BE-DOM-001` agent-charlie).  
> → 해당 에이전트와 충돌하지 않도록 본 감사에서는 **명세만 기록**.

### 2.5 EmbeddingPort 위치 (P2 🟢)

```
domain/embedding/
├── ArticleEmbedding.kt          # 순수 도메인 엔티티 ✅
├── ArticleEmbeddingRepository.kt # 포트 ✅
├── EmbeddingPort.kt              # ⚠️ 외부 LLM 호출 포트 — application/embedding/port/ 로 이동 권장
└── VectorMath.kt                 # 코사인 유사도 등 순수 함수 ✅
```

`EmbeddingPort` 는 외부 시스템(Ollama, OpenAI) 호출 추상화이므로 클린아키텍처상 **application 레이어의 outbound port** 가 적절. 현재처럼 도메인에 두면:
- 도메인이 외부 통신 추상까지 알게 됨 (단순 인터페이스라 위반은 아니지만 책임 분리 모호).
- `disclosure/port/`, `scraper/port/`, `content/port/`, `stock/port/` 가 application 쪽에 있는 것과 일관성 깨짐.

### 2.6 패키지 일관성 점검 (P2 🟢)

| 검사 항목 | 결과 |
|---|---|
| `presentation/` 안 `..rest/..request/` 와 `..rest/..response/` 분리 | `article/`, `channel/` 만 분리됨 → 다른 컨트롤러는 같은 패키지 안에 DTO 혼재 |
| Controller 가 도메인 엔티티 직접 노출 여부 | 일부 어드민 컨트롤러에서 `Article` 도메인 그대로 JSON 직렬화 위험 가능 (전수 점검 필요, 별도 작업 슬롯 권장) |
| `application/{module}/dto/` 와 `presentation/{module}/{request,response}/` 책임 분리 | DTO 가 두 레이어에 중복 정의된 사례 산발적 — 1차 정리 대상 |

---

## 3. db-lite.mdc 규칙 위반 / 보강 필요 항목

### 3.1 "모든 테이블에 created_at, updated_at 필수" 위반 (P1 🟡)

`updated_at` 이 없는 테이블 목록 (db-lite.mdc 의 "불변 로그 테이블 규칙" 으로 명시 필요):

| 테이블 | created_at | updated_at | 비고 / 적용 규칙 |
|---|---|---|---|
| `signal_accuracy_checks` (V15) | ✅ | ❌ | 불변 이력 — 규칙으로 허용 명시 필요 |
| `agent_signal_factors` (V15) | ✅ | ❌ | 시그널 스냅샷 — 불변 |
| `notifications` (V17) | ✅ | ❌ (`read_at` 만 별도) | 불변 이벤트 |
| `agent_conversations` (V17) | ✅ | ❌ | 불변 대화 로그 |
| `daily_briefings` (V17) | ✅ | ❌ | 불변 일일 산출물 |
| `user_decisions` (V16) | ✅ | ❌ | 불변 의사결정 기록 (PRD v1.3.0 명시) |
| `article_embeddings` (V22) | ✅ | ❌ | 불변 벡터 |
| `disclosure_summaries` (V22) | ✅(`generated_at`) | ❌ | 불변 AI 산출물 |
| `prompt_dry_run_logs` (V20) | ✅ | ❌ | 불변 로그 |
| `feed_settings` (V21) | ❌ (`updated_at` 만 있음) | ✅ | 단일 행 설정 — 패턴 다름, 별도 명시 필요 |
| `article_view_history` (V21) | ❌ (`first_viewed_at` / `last_viewed_at` 사용) | - | UPSERT 패턴 — 별도 명시 필요 |

**기획**:
- `db-lite.mdc` 의 "불변 로그 테이블 규칙" 섹션을 강화하여 위 테이블을 명시적으로 화이트리스트로 등재.
- 또는 새 마이그레이션(V25)에서 `updated_at` 컬럼을 일괄 추가하여 규칙 통일 (운영 데이터 영향 최소, 빈 컬럼이라 무해).
- **권장**: 규칙 문서로 예외 화이트리스트 명시 (코드 변경 없음). 다음 신규 테이블은 명시되지 않은 한 `created_at + updated_at` 둘 다 필수.

### 3.2 "URL + content_hash UNIQUE" 규칙 위반 (P0 🔴 — 중복 발생 위험)

`db-lite.mdc` 의 "중복 방지 규칙":
> `content_hash`는 `articles` 테이블에 **UNIQUE 제약**으로 설정한다.

실제 V10:
```33:44:backend/src/main/resources/db/migration/V10__add_content_type_and_disclosure_details.sql
ALTER TABLE articles ADD INDEX idx_articles_content_hash (content_hash);
```

→ **INDEX 만 추가됨, UNIQUE 제약 없음**.

**위험**:
- 동일 RSS 기사가 다른 시점에 두 번 수집되면 application 레이어 `existsByContentHash()` 만으로 중복 방어. 동시성 환경에서 race condition 발생 가능.
- DART 공시도 동일 (`dart_rcept_no` INDEX 만).

**기획 (마이그레이션 V25 — 권장)**:
```sql
-- V25__enforce_dedup_uniqueness.sql (가안)
-- 1) content_hash UNIQUE 적용 전 기존 중복 정리
DELETE a1 FROM articles a1
INNER JOIN articles a2
  ON a1.content_hash = a2.content_hash
  AND a1.id > a2.id
WHERE a1.content_hash IS NOT NULL;

ALTER TABLE articles
    DROP INDEX idx_articles_content_hash,
    ADD UNIQUE KEY uk_articles_content_hash (content_hash);

-- 2) DART 공시 dart_rcept_no UNIQUE
DELETE d1 FROM disclosure_details d1
INNER JOIN disclosure_details d2
  ON d1.dart_rcept_no = d2.dart_rcept_no
  AND d1.article_id > d2.article_id
WHERE d1.dart_rcept_no IS NOT NULL;

ALTER TABLE disclosure_details
    DROP INDEX idx_disclosure_dart_rcept_no,
    ADD UNIQUE KEY uk_disclosure_dart_rcept_no (dart_rcept_no);
```

> ⚠️ 운영 DB 에 이미 중복 행이 있을 수 있으므로 **반드시 staging 에서 사전 점검**: `SELECT content_hash, COUNT(*) FROM articles WHERE content_hash IS NOT NULL GROUP BY content_hash HAVING COUNT(*) > 1 LIMIT 50;`

### 3.3 "Extension 테이블 패턴" 부분 적용 (P2 🟢)

| 콘텐츠 유형 | 확장 테이블 | 1:1 FK | impact 컬럼 | 비고 |
|---|---|---|---|---|
| NEWS | (없음) | - | - | ✅ 정상 (articles 본체에 모든 정보) |
| DISCLOSURE | `disclosure_details` (V10, V12) | `article_id` PK FK ✅ | `impact_level`, `impact_direction` ✅ | ✅ 일치 |
| RESEARCH | `research_details` (V12) | `article_id` PK FK ✅ | - | ✅ 일치 |

**보강 권장**:
- 클러스터 도입(V22) 으로 `disclosure_summaries` 가 추가됨 → 사실상 또 다른 1:1 확장 테이블. db-lite.mdc 에 "**기사 1:1 확장 테이블** 목록" 으로 정식 등재 필요.
  - 현재: `disclosure_details`, `research_details`, `disclosure_summaries`, `article_embeddings`.
- `article_category_scores` (V24) 는 1:N 관계(13개 카테고리 행) — 별도 카테고리.

### 3.4 "JSON 컬럼 사용" 규칙 점검 (P2 🟢)

| 테이블 | JSON 컬럼 | 사용 패턴 | 평가 |
|---|---|---|---|
| `articles.keywords` (V1) | ✅ | 도메인은 `List<String>`, JPA 는 문자열 — 직렬화 수동 처리 | ⚠️ `ArticleEntity.parseKeywords()` 가 매우 단순 split. 쉼표 포함 키워드 손상 위험. **Jackson 변환기 사용 권장** |
| `stock_news_daily_summary.top_keywords` | ✅ | 상위 5개 키워드 | ✅ |
| `agent_signals` (간접) | - | factors 별도 테이블로 정규화 | ✅ 정규화 우선 — 좋음 |
| `daily_briefings.stock_summaries` | ✅ | 종목별 스냅샷 | ✅ |
| `user_decisions.signal_snapshot` | ✅ | 불변 스냅샷 | ✅ |
| `content_generation_jobs.refined_context` | ✅ | Layer 1 출력 | ✅ |
| `generated_contents.content_meta` | ✅ | 포맷별 메타 | ✅ |
| `publish_rules.condition_json` | ✅ | 규칙 조건 JSON | ✅ |
| `article_clusters.centroid` | ❌ **LONGTEXT** | JSON 문자열을 LONGTEXT 로 저장 | ⚠️ 도메인은 `FloatArray`. JSON 타입 사용 권장 (`JSON_VALID` 검증 가능) |
| `article_embeddings.embedding` | ❌ LONGTEXT | 동일 | 동일 |
| `category_anchors.anchor_embedding` | ❌ LONGTEXT | 동일 | 동일 |

**기획**:
- 정형 JSON 필드는 `JSON` 타입으로 통일, LONGTEXT 사용은 1MB 이상 거대 벡터 등 정당한 사유 있을 때만 허용 — db-lite.mdc 에 명시.
- `keywords` 직렬화는 Jackson(ObjectMapper) 또는 Hibernate6 의 `JsonType` 사용으로 통일.

### 3.5 Soft Delete 규칙 (P2 🟢)

`db-lite.mdc`: "삭제는 soft delete를 우선 검토한다."

| 테이블 | `deleted_at` | 평가 |
|---|---|---|
| `content_generation_jobs` (V19) | ✅ | 완벽 |
| `generated_contents` (V19) | ✅ | 완벽 |
| `articles` | ❌ | 미적용 — 아카이브는 `status=ARCHIVED` 로 처리 → **현 정책 명시 필요** |
| `users` | ❌ | `is_active` 플래그만 — soft delete 와 차이 명시 필요 |
| 기타 모든 테이블 | ❌ | - |

**기획**:
- db-lite.mdc 에 명시: "soft delete 가 필요한 신규 테이블은 `deleted_at TIMESTAMP NULL` 패턴 사용. articles 는 상태 머신(ARCHIVED) 으로 대체, users 는 `is_active` 로 대체."

### 3.6 시계열 데이터 분리 (P2 🟢)

| 테이블 | 분리 여부 | 평가 |
|---|---|---|
| `stock_prices` (V11) | ✅ articles 와 분리, `(stock_code, trade_date)` UNIQUE | ✅ 완벽 |
| `technical_indicators` (V17) | ✅ 동일 패턴 | ✅ |
| `market_flows` | ❌ 미생성 | 📋 **Phase 5 신규 작업** |

### 3.7 사용자 개인화 테이블 (P0 🔴)

`db-lite.mdc`: "user_* 테이블은 `user_id` FK + CASCADE DELETE 필수"

| 테이블 | FK | CASCADE | 평가 |
|---|---|---|---|
| `user_portfolios` (V16) | ✅ | ✅ | ✅ |
| `user_decisions` (V16) | ✅ | ✅ | ✅ |
| `user_watchlists` (V16) | ✅ | ✅ | ✅ |
| `daily_briefings` (V17) | ✅ | ✅ | ✅ |
| `notifications` (V17) | ✅ | ✅ | ✅ |
| **`user_custom_themes`** | ❌ 미생성 | - | 📋 Phase 5 신규 작업 |

> 관심종목 최대 개수 제한 (50종목) — Application 레이어 검증 필요. 현재 어댑터 부재로 검증 로직도 부재 (2.4 참조).

---

## 4. Phase 별 잔여 스키마 작업 (PRD v1.3.0 기준)

> 본 섹션은 LOCK.md `DEV-DB-001`, `DEV-DB-002` 와 정렬됩니다. 다른 에이전트가 이미 작업 중일 수 있으니 시작 전 LOCK.md 재확인.

### 4.1 V26 — 시그널 적중률 인프라 (DEV-BE-INF-005 agent-golf, 완료)

> ⚠️ 본래 V25 점유 예정이었으나, golf 가 **V26 으로 작성 + 22:36** 에 commit 하여 V26 점유로 확정. V25 는 결과적으로 비어 있음 (skip).

### 4.2 V27 — 데이터 정합성 강화 (긴급도 P0 🔴, **본 PR 산출물 — V25→V26→V27 직렬 이양**)

| 항목 | 상세 | 사전 점검 |
|---|---|---|
| `articles.content_hash` UNIQUE | INDEX → UNIQUE (비파괴: 중복 0건일 때만 적용, 아니면 SKIP + 경고) | `SELECT content_hash, COUNT(*) FROM articles WHERE content_hash IS NOT NULL GROUP BY content_hash HAVING COUNT(*)>1;` |
| `disclosure_details.dart_rcept_no` UNIQUE | 동일 패턴 | 동일 |
| ArchUnit 규칙 추가 PR | 도메인 → Spring/Hibernate, Jackson/Servlet 의존 금지 + Entity 위치 + Repository=interface | 코드 PR 동반 |
| (선택) `articles.keywords` JSON 타입 강제 | TEXT/JSON 통일 | 별도 작업 슬롯 권장 |

> 비파괴 정책: 본 V27 은 `DELETE` 가 전혀 없고, 중복이 1건이라도 발견되면 `[V27][SKIP]` 경고만 출력하고 INDEX 를 유지한다. 운영 적용은 staging 에서 중복 정리 후 재실행.

> 📜 **이력**: 원래 V25 로 계획 → agent-golf 가 V25 점유 가정 → V26 으로 직렬 이양 → 같은 V26 으로 작성된 `V26__signal_accuracy_check_outcome.sql` 와 파일명 충돌로 Flyway 부팅 차단 → `DEV-STAB-PHASE4-001` 에서 **V27 로 최종 이양**. PRD `Docs/prd/20260517-phase4-stabilization-prd.md` §4.1 참조.

### 4.3 V28 — Phase 5 사용자 커스텀 테마 + 시장 수급 (LOCK.md `DEV-BE-DOM-002~004` 와 정렬)

| 신규 테이블 | 목적 | 컬럼 핵심 |
|---|---|---|
| `user_custom_themes` | 사용자 정의 테마(종목+키워드 조합) | `user_id`, `name`, `slug`, `stock_codes JSON`, `keywords JSON`, `is_active`, created/updated |
| `market_flows` | 시장 수급 시계열 | `stock_code`, `trade_date`, `foreign_net`, `institution_net`, `individual_net`, `program_net`, ... UNIQUE(stock_code, trade_date) |
| `stock_insights` | 종목별 종합 인사이트 (저장된 시그널 스냅샷) | `stock_code`, `signal_type`, `score`, `confidence`, `rationale`, `factors JSON`, ... |
| `stock_insight_history` | 인사이트 이력/백테스트 | `stock_insight_id`, `check_type`, `check_price`, `accuracy_pct`, ... |

### 4.4 V28 — KIND 거래소공시 + 증권사 리서치 수집 메타 (LOCK.md `DEV-BE-INF-003`, `DEV-BE-INF-004`)

- 신규 컬럼 없음 (기존 `disclosure_details`, `research_details` 재사용) — 데이터 파이프라인 작업.
- 단, 채널 시드 확장 필요할 수 있음 (V4 와 동일 패턴으로 시드 V 추가).

### 4.5 V29 — 더미 데이터 정리 (P1 🟡, 운영 진입 전 필수)

- V14 의 `stock_prices` 더미 60일치 정리.
- V13 의 시드 종목 중 운영 대상 외 종목 정리(필요 시).
- 운영 환경에서 더미 데이터 노출 방지.

---

## 5. 변경 작업의 LOCK.md 정렬 가이드

> 현재 진행 중인 작업과 충돌하지 않게 권장 슬롯을 제안합니다. 본 감사 문서는 별도 슬롯 없이 기획 산출물로 머지 가능.

| 새 작업 (제안) | 권장 Lane | 권장 task_id | touch_files | 의존성 |
|---|---|---|---|---|
| **PageQuery / PageResult 도입** | DEV-BE-DOM | `DEV-BE-DOM-AUDIT-001` | `domain/common/`, `domain/article/ArticleRepository.kt`, `domain/cluster/ArticleClusterRepository.kt`, 관련 어댑터/유즈케이스 | LOCK 의 `DEV-BE-DOM-001~004` 와 파일 겹침 가능 — 우선 ArchUnit 규칙만 먼저 추가 후, Pageable 제거는 다음 사이클 |
| **ArchUnit 규칙 강화** | DEV-BE-DOM | `DEV-BE-DOM-AUDIT-002` | `backend/src/test/kotlin/com/telenews/architecture/ArchitectureTest.kt` | 독립적 — 즉시 가능 |
| **V27 무결성 마이그레이션** ✅ 완료 | DEV-DB (직렬) | `DEV-DB-AUDIT-001` → `DEV-STAB-PHASE4-001` | `backend/src/main/resources/db/migration/V27__enforce_dedup_uniqueness.sql` | V25→V26→V27 직렬 이양 (golf 의 V26 충돌 해소) |
| **누락 어댑터 4건 구현** | DEV-BE-INF | `DEV-BE-INF-AUDIT-001` | `infrastructure/persistence/user/`, `infrastructure/persistence/agent/` | LOCK `DEV-BE-DOM-001` (agent-charlie 의 시그널 적중률 작업) 와 파일 겹침 가능 — 시그널 작업 완료 후 진입 |
| **EmbeddingPort 이동** | DEV-BE-DOM | `DEV-BE-DOM-AUDIT-003` | `domain/embedding/EmbeddingPort.kt` → `application/embedding/port/EmbeddingPort.kt` | 작은 작업, 단독 가능 |
| **Article 도메인에 cluster/embedding 필드 추가** ✅ 완료 (2026-05-17) | DEV-BE-DOM | `DEV-BE-DOM-AUDIT-004` | `domain/article/Article.kt`, `infrastructure/persistence/article/ArticleEntity.kt` (+ `application/embedding/usecase/GenerateEmbeddingUseCase.kt`, `infrastructure/persistence/article/ArticleJpaRepository.kt`) | `clusterId`, `embeddingStatus` 도메인 추가 + `embedding_status` 컬럼 String→Enum 강타입 전환 |
| **keywords JSON 직렬화 통일** ✅ 완료 (2026-05-17) | DEV-BE-INF | `DEV-BE-INF-AUDIT-002` | `infrastructure/persistence/article/ArticleEntity.kt`, `infrastructure/persistence/common/StringListJsonConverter.kt` (신규) | Jackson 기반 `AttributeConverter` 도입 — 재사용 가능. 향후 다른 JSON 컬럼(`StockNewsDailySummaryEntity.topKeywords` 등) 통합도 같은 컨버터 적용 권장 |
| **db-lite.mdc 최신화** | DEV-DOC (신규 lane 필요 없음) | — | `.cursor/rules/db-lite.mdc` | 본 PR 과 동시 머지 |

---

## 6. 우선순위 권고 (Recommended Sequencing)

1. **(즉시) 본 감사 문서 + db-lite.mdc 최신화** — 다른 에이전트가 최신 규칙을 보고 작업하도록.
2. **(1순위 / P0) ArchUnit 규칙 강화** (소규모, 작업 충돌 적음) — 향후 누수 방지.
3. ~~**(1순위 / P0) V26 무결성 마이그레이션**~~ ✅ **V27 로 적용 완료** (DEV-STAB-PHASE4-001) — 운영 시 중복 위험 차단. 비파괴 (중복 발견 시 SKIP).
4. **(2순위 / P1) PageQuery 도입 + 도메인 포트 시그니처 정리** — 의존성 누수 제거. 다른 작업과 겹침 큼 → 코디네이터 합의 후.
5. **(2순위 / P1) 누락 어댑터 6건 구현** — Phase 5 기능 미작동 원인. agent-charlie 완료 후.
6. **(3순위 / P2) 키워드 JSON 직렬화, EmbeddingPort 이동, Article 도메인 보강** — 점진.

---

## 7. 변경하지 말아야 할 항목 (Out-of-Scope)

- **V14 더미 데이터 자체** 는 운영 진입 전까지 유지 (Phase 3.5 검증용).
- **LOCK.md In-Progress 작업의 touch_files** 와 겹치는 모든 파일.
- **Phase 4 시그널 적중률 추적 (agent-charlie)** — 본 감사는 명세만 기록.

---

## 8. 변경 이력

| 버전 | 날짜 | 작성자 | 내용 |
|---|---|---|---|
| v1.0.0 | 2026-05-17 | TeleNews Auditor (planning agent) | 최초 작성 — V1~V24 인벤토리 + 클린아키텍처 위반 8건 + 마이그레이션 4개 기획 |
