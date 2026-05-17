# 뉴스피드 자동 발행 + 열람 히스토리 시스템 PRD

**문서 버전**: v1.1.0  
**작성일**: 2026-03-13  
**제품명**: TeleNews Newsfeed Auto-Publish & History System  
**상위 제품**: Telegram News Aggregator (TeleNews)

---

## 1. 제품 개요

### 1.1 목적
관리자가 큐레이션(검토/편집)한 뉴스를 **자동 발행 규칙**에 따라 고객 뉴스피드에 노출하고,  
고객의 뉴스 열람 행동을 **히스토리로 DB에 저장**하여 개인화 및 분석 기반을 마련한다.

### 1.2 배경
- 현재 791건의 RSS 뉴스가 DRAFT 상태로 수집되었으나, 고객 뉴스피드에는 하나도 노출되지 않음
- 관리자가 수동으로 하나씩 발행하기에는 양이 너무 많음 → **자동 발행 규칙** 필요
- 고객이 어떤 뉴스를 읽었는지 추적하지 않음 → **열람 히스토리** 필요
- 향후 종목별/테마별 개인화 뉴스피드를 위한 데이터 수집 기반 필요

### 1.3 핵심 가치

| 가치 | 설명 |
|------|------|
| 자동화 | 규칙 기반 자동 발행으로 관리자 부담 최소화 |
| 추적성 | 고객 열람 히스토리를 DB에 저장하여 분석 가능 |
| 개인화 기반 | 열람 데이터 + 테마 선호도 → 향후 개인화 피드 기반 |
| 품질 관리 | 중요도/테마/소스 신뢰도 기반 자동 필터링 |

---

## 2. 현재 아키텍처 분석

### 2.1 기존 데이터 흐름
```
[RSS/텔레그램] → DRAFT → (AI 요약) → SUMMARIZED → (관리자 검토) → PUBLISHED → [뉴스피드]
```

### 2.2 현재 문제점
| 문제 | 영향 |
|------|------|
| 수집된 791건이 모두 DRAFT 상태 | 고객에게 뉴스가 하나도 안 보임 |
| 관리자 수동 발행만 가능 | 대량 뉴스 처리 불가 |
| 열람 기록 없음 | 어떤 뉴스가 인기 있는지 모름 |
| 뉴스피드 정렬 = 발행일순 only | 중요도/관련성 기반 정렬 불가 |
| 테마 필터링 미지원 | 고객이 관심 테마만 볼 수 없음 |

### 2.3 개선 후 데이터 흐름
```
[RSS/텔레그램]
     ↓
[DRAFT] ── AI 요약 ──→ [SUMMARIZED]
                            ↓
                   ┌────────┴────────┐
                   ↓                 ↓
            [자동 발행 규칙]    [관리자 수동 검토]
            (importanceScore    (CurateArticle)
             ≥ 기준 + 소스       
             신뢰도 충족)        
                   ↓                 ↓
                   └────────┬────────┘
                            ↓
                      [PUBLISHED]
                            ↓
              ┌─────────────┼─────────────┐
              ↓             ↓             ↓
        [뉴스피드]    [테마별 필터]   [중요도 정렬]
              ↓
        [고객 열람]
              ↓
        [열람 히스토리 DB 저장]
              ↓
        [개인화 분석 데이터]
```

---

## 3. 사용자 페르소나

### P1: 관리자 (Admin)
- 자동 발행 규칙(중요도 기준, 소스 신뢰도 기준)을 설정하고 싶음
- 자동 발행된 뉴스와 수동 발행 뉴스를 구분하고 싶음
- 고객의 열람 통계를 대시보드에서 확인하고 싶음
- 인기 뉴스/테마를 파악하여 큐레이션 전략에 반영하고 싶음

### P2: 최종 사용자 (Reader)
- 뉴스피드에 접속하면 최신 트렌드 뉴스를 바로 보고 싶음
- 관심 테마(경제, IT, 반도체 등)별로 필터링하고 싶음
- 읽은 뉴스와 안 읽은 뉴스를 구분하고 싶음
- 향후 관심 종목 관련 뉴스만 모아보고 싶음

---

## 4. 핵심 기능 명세

### F-001: 자동 발행 규칙 엔진

| 항목 | 설명 |
|------|------|
| **목적** | 수집된 뉴스 중 품질 기준을 충족하는 것을 자동으로 PUBLISHED 상태로 전환 |
| **트리거** | 스케줄러 (5분 주기) 또는 RSS 수집 직후 |
| **규칙 조건** | 아래 publish_rules 테이블에서 활성 규칙을 조합 |

#### 자동 발행 규칙 (기본)

| 규칙 ID | 조건 | 설명 |
|---------|------|------|
| RULE_01 | `sourceReliabilityScore ≥ 0.7` | 신뢰도 높은 소스의 뉴스는 자동 발행 |
| RULE_02 | `importanceScore ≥ 0.6` | AI가 판단한 중요도 높은 뉴스 우선 |
| RULE_03 | `sourceType = NEWS_OUTLET` | RSS 소스 뉴스는 이미 편집된 콘텐츠이므로 자동 발행 가능 |
| RULE_04 | `hasTitle && title.length ≥ 10` | 제목이 있고 충분히 긴 뉴스만 발행 |

#### 발행 모드

| 모드 | 설명 | 기본값 |
|------|------|--------|
| `AUTO` | 규칙에 부합하면 자동 발행 | ✅ |
| `SEMI_AUTO` | 규칙 부합 → REVIEW_PENDING으로 전환 (관리자 최종 확인) | |
| `MANUAL` | 모든 뉴스 수동 발행 (현재 방식) | |

### F-002: 뉴스피드 고급 필터링/정렬

| 항목 | 설명 |
|------|------|
| **정렬 옵션** | 최신순 (기본), 중요도순, 인기순 (조회수) |
| **테마 필터** | 경제, IT/기술, 반도체, AI/인공지능 등 테마별 필터링 |
| **소스 필터** | 특정 언론사/소스별 필터링 |
| **기간 필터** | 오늘, 이번 주, 이번 달 |
| **읽음 상태** | 읽지 않은 뉴스만 보기 (로그인 사용자) |

### F-003: 열람 히스토리 저장

| 항목 | 설명 |
|------|------|
| **이벤트** | 뉴스 상세 페이지 진입 시 기록 |
| **저장 데이터** | 사용자 식별자, 아티클 ID, 열람 시각, 체류 시간(향후), 유입 경로 |
| **중복 처리** | 동일 사용자가 같은 뉴스를 재열람 시 `view_count` 증가 + `last_viewed_at` 갱신 |
| **익명 사용자** | 세션 ID 또는 fingerprint 기반으로 추적 (localStorage) |
| **조회수 집계** | articles 테이블에 `view_count` 컬럼 추가하여 실시간 집계 |

### F-004: 뉴스피드 노출 랭킹 알고리즘

| 항목 | 설명 |
|------|------|
| **목적** | 고객에게 가장 적합한 뉴스를 상위에 표시 |
| **랭킹 공식** | `score = (importanceScore * 0.4) + (recencyScore * 0.3) + (viewScore * 0.2) + (sourceReliability * 0.1)` |
| **recencyScore** | 발행 후 경과 시간에 따라 감소 (24h 이내 = 1.0, 48h = 0.5, 72h+ = 0.2) |
| **viewScore** | `log(viewCount + 1) / log(maxViewCount + 1)` — 조회수 정규화 |
| **갱신 주기** | 뉴스피드 요청 시 실시간 계산 (추후 캐시 적용) |

### F-005: 관리자 대시보드 — 열람 통계

| 항목 | 설명 |
|------|------|
| **인기 뉴스 Top 10** | 조회수 기반 인기 뉴스 목록 |
| **테마별 열람 통계** | 각 테마의 총 조회수, 평균 조회수 |
| **시간대별 열람 추이** | 시간대별 열람 건수 차트 (향후) |
| **소스별 성과** | 어떤 소스의 뉴스가 가장 많이 읽히는지 |

### F-006: 큐레이션 수동 수집 트리거

| 항목 | 설명 |
|------|------|
| **목적** | 관리자가 큐레이션 페이지에서 즉시 RSS 뉴스를 수집할 수 있는 버튼 제공 |
| **UI 위치** | 큐레이션 페이지 헤더 우측 — "📥 수집하기" 버튼 |
| **동작** | 클릭 → `POST /api/v1/admin/rss/collect` 호출 → 수집 결과 토스트 표시 |
| **결과 표시** | `{totalCollected}건 수집, {totalSkipped}건 중복, {errors.length}건 오류` |
| **로딩 상태** | 수집 중일 때 버튼에 스피너 + "수집 중..." 텍스트 표시 |
| **백엔드 API** | ✅ 이미 구현됨 (`AdminRssController.triggerCollection()`) |
| **프론트엔드** | 📋 구현 필요 (curationApi + useCuration hook + CurationQueue UI) |

### F-007: RSS 자동 수집 스케줄러 (이미 구현)

| 항목 | 설명 |
|------|------|
| **목적** | 등록된 RSS 소스에서 주기적으로 새 기사를 자동 수집 |
| **스케줄러** | `ScrapingScheduler.scheduleRssCollection()` |
| **주기** | 10분 (환경변수 `rss.collection.interval-ms`로 변경 가능) |
| **동작** | 활성 RSS 소스 중 수집 주기가 경과한 것만 선별 → 피드 파싱 → 중복 제거 → DRAFT 저장 |
| **텔레그램 스크래핑** | `scheduleScraping()` — 5분 주기 |
| **AI 요약 처리** | `scheduleProcessing()` — 2분 주기 |
| **상태** | ✅ 이미 구현 및 검증 완료 (791건 수집 성공) |

---

## 5. DB 스키마 설계

### 5.1 신규 테이블

```sql
-- 열람 히스토리 테이블
CREATE TABLE article_view_history (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id      BIGINT NOT NULL,
    viewer_id       VARCHAR(100) NOT NULL COMMENT '사용자 식별자 (로그인: userId, 비로그인: sessionId)',
    viewer_type     VARCHAR(20) NOT NULL DEFAULT 'ANONYMOUS' COMMENT 'ADMIN, USER, ANONYMOUS',
    view_count      INT NOT NULL DEFAULT 1 COMMENT '동일 사용자 열람 횟수',
    first_viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_viewed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    referrer        VARCHAR(50) NULL COMMENT '유입 경로: FEED, SEARCH, DIRECT, THEME',

    CONSTRAINT fk_view_history_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    UNIQUE KEY uk_article_viewer (article_id, viewer_id),
    INDEX idx_view_history_article (article_id),
    INDEX idx_view_history_viewer (viewer_id),
    INDEX idx_view_history_viewed_at (last_viewed_at)
);

-- 자동 발행 규칙 테이블
CREATE TABLE publish_rules (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL COMMENT '규칙명',
    description     TEXT COMMENT '규칙 설명',
    rule_type       VARCHAR(30) NOT NULL COMMENT 'SOURCE_RELIABILITY, IMPORTANCE_SCORE, SOURCE_TYPE, TITLE_CHECK',
    condition_json  JSON NOT NULL COMMENT '조건 JSON (예: {"operator":">=","value":0.7})',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    priority        INT NOT NULL DEFAULT 0 COMMENT '우선순위 (낮을수록 먼저 평가)',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_publish_rules_active (is_active),
    INDEX idx_publish_rules_priority (priority)
);

-- 피드 설정 테이블 (관리자가 뉴스피드 노출 전략 설정)
CREATE TABLE feed_settings (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key     VARCHAR(100) NOT NULL UNIQUE COMMENT '설정 키',
    setting_value   VARCHAR(500) NOT NULL COMMENT '설정 값',
    description     TEXT COMMENT '설명',
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### 5.2 기존 테이블 확장

```sql
-- articles 테이블에 조회수/자동발행 관련 컬럼 추가
ALTER TABLE articles
    ADD COLUMN view_count INT NOT NULL DEFAULT 0 COMMENT '총 조회수',
    ADD COLUMN published_by VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT 'AUTO, SEMI_AUTO, MANUAL',
    ADD COLUMN feed_score DOUBLE NOT NULL DEFAULT 0.0 COMMENT '피드 노출 점수 (랭킹용)';

-- 조회수 인덱스
ALTER TABLE articles ADD INDEX idx_articles_view_count (view_count);
ALTER TABLE articles ADD INDEX idx_articles_feed_score (feed_score);
ALTER TABLE articles ADD INDEX idx_articles_published_by (published_by);
```

---

## 6. 시스템 아키텍처

### 6.1 자동 발행 파이프라인

```
[RSS 수집 / 텔레그램 수집]
     ↓
[DRAFT 아티클 생성]
     ↓
[AI 요약 스케줄러] (2분 주기)
     ↓
[SUMMARIZED 상태]
     ↓
[자동 발행 스케줄러] (5분 주기)  ←── publish_rules 테이블 참조
     ↓
규칙 평가:
  ├─ 소스 신뢰도 ≥ 0.7? ──→ ✅
  ├─ 제목 길이 ≥ 10? ─────→ ✅
  ├─ 소스 타입 = NEWS_OUTLET? → ✅ (RSS 뉴스는 이미 편집된 콘텐츠)
  └─ 모든 조건 충족?
     ↓
[PUBLISHED 상태] (published_by = 'AUTO')
     ↓
[뉴스피드 노출]
```

### 6.2 열람 히스토리 파이프라인

```
[고객 뉴스 상세 페이지 진입]
     ↓
[프론트엔드: POST /api/v1/articles/{id}/view]
     ↓
[백엔드: ArticleViewService]
  ├─ article_view_history UPSERT (viewer_id 기반)
  ├─ articles.view_count += 1
  └─ 응답: { viewCount, isFirstView }
     ↓
[DB 저장 완료]
```

### 6.3 뉴스피드 랭킹 파이프라인

```
[고객: GET /api/v1/articles?sort=ranked]
     ↓
[GetArticlesUseCase.getRankedFeed()]
     ↓
[랭킹 점수 계산]
  score = (importanceScore * 0.4)
        + (recencyScore * 0.3)
        + (viewPopularity * 0.2)
        + (sourceReliability * 0.1)
     ↓
[점수 기준 내림차순 정렬]
     ↓
[페이지네이션 응답]
```

### 6.4 API 엔드포인트 (신규/변경)

| Method | Path | 인증 | 설명 |
|--------|------|------|------|
| GET | `/api/v1/articles?sort=ranked&theme=economy` | 공개 | 뉴스피드 (랭킹+테마 필터) |
| POST | `/api/v1/articles/{id}/view` | 공개 | 열람 기록 (viewerId 쿠키/헤더) |
| GET | `/api/v1/articles/{id}` | 공개 | 상세 조회 (+ 조회수 포함) |
| GET | `/api/v1/admin/feed/stats` | ADMIN | 열람 통계 (인기뉴스/테마별) |
| GET | `/api/v1/admin/feed/rules` | ADMIN | 자동 발행 규칙 목록 |
| POST | `/api/v1/admin/feed/rules` | ADMIN | 자동 발행 규칙 생성 |
| PUT | `/api/v1/admin/feed/rules/{id}` | ADMIN | 자동 발행 규칙 수정 |
| DELETE | `/api/v1/admin/feed/rules/{id}` | ADMIN | 자동 발행 규칙 삭제 |
| POST | `/api/v1/admin/feed/auto-publish` | ADMIN | 수동 자동 발행 트리거 |
| GET | `/api/v1/admin/feed/settings` | ADMIN | 피드 설정 조회 |
| PUT | `/api/v1/admin/feed/settings` | ADMIN | 피드 설정 변경 |
| GET | `/api/v1/themes/active` | 공개 | 활성 테마 목록 (뉴스피드 필터용) |

---

## 7. 구현 계획

### Phase 1: 자동 발행 (RSS 뉴스 즉시 반영) ⭐ 우선
| 항목 | 설명 |
|------|------|
| DB 마이그레이션 | articles에 view_count, published_by, feed_score 추가 |
| 자동 발행 UseCase | AutoPublishUseCase — 규칙 기반 자동 PUBLISHED 전환 |
| 스케줄러 통합 | 5분 주기로 자동 발행 실행 |
| RSS 수집 즉시 발행 | RSS 소스(NEWS_OUTLET)의 수집 기사 → 즉시 PUBLISHED |

### Phase 2: 열람 히스토리 + 조회수
| 항목 | 설명 |
|------|------|
| DB 마이그레이션 | article_view_history 테이블 생성 |
| 열람 기록 API | POST /api/v1/articles/{id}/view |
| 조회수 표시 | ArticleCard에 조회수 배지 추가 |
| 프론트엔드 연동 | 상세 페이지 진입 시 자동 기록 |

### Phase 3: 테마 필터 + 랭킹 정렬
| 항목 | 설명 |
|------|------|
| 테마 필터 API | GET /api/v1/articles?theme=economy |
| 랭킹 정렬 | sort=ranked 파라미터 → 복합 점수 정렬 |
| 프론트엔드 테마 필터 | Sidebar에서 테마 선택 → 뉴스피드 필터링 |
| 정렬 옵션 UI | 최신순/중요도순/인기순 토글 |

### Phase 4: 관리자 통계 대시보드
| 항목 | 설명 |
|------|------|
| 열람 통계 API | GET /api/v1/admin/feed/stats |
| 인기 뉴스 Top 10 | 대시보드 카드 |
| 테마별 통계 | 차트 |
| 자동 발행 규칙 관리 UI | 규칙 CRUD 화면 |

---

## 8. 구현 현황

| 기능 | 백엔드 | 프론트엔드 | 상태 |
|------|--------|-----------|------|
| RSS 자동 수집 스케줄러 (10분 주기) | ✅ | - | ✅ 완료 |
| 수동 RSS 수집 API | ✅ | - | ✅ 완료 |
| 큐레이션 수동 수집 버튼 ("수집하기") | ✅ | ✅ | ✅ 완료 |
| 큐레이션 통계 카드 | ✅ | ✅ | ✅ 완료 |
| 큐레이션 워크플로우 (검토/발행/반려/보류) | ✅ | ✅ | ✅ 완료 |
| 자동 발행 규칙 엔진 (AutoPublishUseCase) | ✅ | - | ✅ Phase 1 완료 |
| RSS 뉴스 즉시 발행 (5분 스케줄러) | ✅ | - | ✅ Phase 1 완료 |
| articles view_count/published_by/feed_score 확장 | ✅ | - | ✅ Phase 1 완료 |
| 열람 히스토리 테이블 (article_view_history) | ✅ | - | ✅ Phase 2 완료 |
| 열람 기록 API (POST /{id}/view) | ✅ | ✅ | ✅ Phase 2 완료 |
| 조회수 표시 (ArticleCard + ArticleDetail) | - | ✅ | ✅ Phase 2 완료 |
| 자동 발행 뱃지 (publishedBy=AUTO) | - | ✅ | ✅ Phase 2 완료 |
| 테마별 뉴스피드 필터링 | ✅ (기존) | ✅ (기존) | ✅ 완료 |
| 랭킹 정렬 (latest/ranked/popular/important) | ✅ | ✅ | ✅ Phase 3 완료 |
| 정렬 옵션 UI (SortSelector) | - | ✅ | ✅ Phase 3 완료 |
| 열람 통계 대시보드 (/dashboard/feed) | ✅ | ✅ | ✅ Phase 4 완료 |
| 자동 발행 규칙 관리 UI (AdminFeedController) | ✅ | ✅ | ✅ Phase 4 완료 |

---

## 9. 비기능 요구사항

| 항목 | 기준 |
|------|------|
| 자동 발행 주기 | 5분 (configurable) |
| 열람 기록 응답 시간 | < 100ms |
| 뉴스피드 응답 시간 | < 500ms (20건 기준) |
| 열람 히스토리 보존 기간 | 90일 (configurable) |
| 조회수 정확도 | 준실시간 (같은 트랜잭션에서 증가) |
| 익명 사용자 추적 | localStorage 기반 viewerId |

---

## 10. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|--------|------|------|
| 자동 발행으로 품질 낮은 뉴스 노출 | UX 저하 | 소스 신뢰도 + 제목 길이 기본 필터 |
| 열람 히스토리 대량 적재 | DB 부하 | TTL 기반 자동 정리 + 인덱스 최적화 |
| 익명 사용자 중복 카운트 | 조회수 왜곡 | fingerprint 기반 세션 ID 활용 |
| 랭킹 알고리즘 편향 | 특정 뉴스만 노출 | 다양성 보장 로직 (같은 소스 연속 제한) |

---

## 11. 마일스톤

| 단계 | 내용 | 상태 |
|------|------|------|
| M1 | DB 스키마 확장 (view_count, published_by, feed_score) | 📋 예정 |
| M2 | 자동 발행 엔진 + RSS 뉴스 즉시 발행 | 📋 예정 |
| M3 | 열람 히스토리 DB + API | 📋 예정 |
| M4 | 뉴스피드 테마 필터 + 정렬 옵션 | 📋 예정 |
| M5 | 프론트엔드 뉴스피드 UI 개선 | 📋 예정 |
| M6 | 관리자 열람 통계 대시보드 | 📋 예정 |

---

## 변경 이력

| 버전 | 날짜 | 변경 내용 |
|------|------|-----------|
| v1.1.0 | 2026-03-13 | F-006 큐레이션 수동 수집 트리거 + F-007 자동 수집 스케줄러 명세 추가, 구현 현황 업데이트 |
| v1.0.0 | 2026-03-13 | 최초 작성: 자동 발행 규칙, 열람 히스토리, 랭킹 알고리즘, DB 스키마, 구현 계획 |
