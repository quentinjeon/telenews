# 📄 PRD: AI 콘텐츠 생성 시스템 (Contents Make)

**문서 ID**: contents-make-prd  
**버전**: v1.0.0  
**작성일**: 2026-04-14  
**작성자**: TeleNews 개발팀  
**상태**: 기획 완료 / 개발 대기  
**상위 PRD**: [multi-source-investment-insight-prd.md](./multi-source-investment-insight-prd.md) (v1.3.1)  
**레퍼런스**: [Typefully](https://typefully.com) — 트위터 스레드 편집 UX 참고, [Buffer](https://buffer.com) — 소셜 예약 발행 참고  
**검토 예정일**: 2026-04-28  

---

## 목차

1. [개요](#1-개요-overview)
2. [제품 비전](#2-제품-비전)
3. [사용자 페르소나 및 시나리오](#3-사용자-페르소나-및-시나리오)
4. [핵심 기능 정의](#4-핵심-기능-정의)
5. [DB 설계](#5-db-설계-source-흐름-관점)
6. [AI 프롬프트 레이어 상세 설계](#6-ai-프롬프트-레이어-상세-설계)
7. [API 설계](#7-api-설계)
8. [상태 머신](#8-상태-머신-state-machine)
9. [프론트엔드 설계](#9-프론트엔드-설계)
10. [백엔드 클린 아키텍처 구조](#10-백엔드-클린-아키텍처-구조)
11. [구현 우선순위 및 마일스톤](#11-구현-우선순위-및-마일스톤)
12. [비기능 요구사항](#12-비기능-요구사항)
13. [보안 요구사항](#13-보안-요구사항)
14. [성공 지표](#14-성공-지표)
15. [리스크 및 대응](#15-리스크-및-대응)
16. [변경 이력](#16-변경-이력)

---

## 1. 개요 (Overview)

### 1-1. 문제 정의

TeleNews는 현재 뉴스(NEWS), 공시(DISCLOSURE), 리서치(RESEARCH) 데이터를 수집·AI 요약·큐레이션하여 `articles` 테이블에 저장하고 있다. 그러나 이 데이터는 **내부 피드 소비**에만 사용되고, 외부 플랫폼(트위터, 블로그 등)으로 가공·발행되는 흐름이 없다.

투자 인사이트를 담은 고품질 콘텐츠를 **자동으로 생성하고 발행**할 수 있는 시스템이 필요하다.

### 1-2. 해결 목표

- 카테고리/콘텐츠유형별로 투자 피드 데이터를 **선택**하고
- 선택된 데이터를 **1개의 정제 프롬프트 레이어**를 거쳐 핵심 인사이트로 응축하고
- 목적에 맞는 **출력 포맷**(트위터 스레드, 블로그 포스트 등)으로 변환하는 시스템 구축

### 1-3. 기대 효과

| 효과 | 설명 |
|------|------|
| 콘텐츠 자동화 | 매일 수백 건 뉴스 → 발행 가능한 콘텐츠로 자동 변환 |
| 배포 채널 확장 | 트위터/블로그를 통한 외부 도달 범위 확대 |
| 데이터 활용도 | 수집된 articles 데이터를 수익화 파이프라인에 연결 |
| 운영 자동화 | 관리자 수동 작성 없이 일정 품질의 콘텐츠 자동 생성 |

---

## 2. 제품 비전

### 2-1. 비전 선언문

> **"TeleNews가 매일 수집하는 수백 건의 투자 정보를 고품질 콘텐츠로 자동 변환하여, 관리자가 클릭 한 번으로 트위터·블로그를 통해 투자 인사이트를 외부에 전파할 수 있는 AI 콘텐츠 팩토리를 구축한다."**

### 2-2. 이 기능이 필요한 이유

현재 TeleNews의 `articles` 테이블에는 AI 요약이 완료된 뉴스·공시·리서치 데이터가 축적되고 있지만, **내부 피드 소비에만 한정**되어 있다. 수집된 고품질 데이터를 외부 채널(트위터, 블로그)로 가공·발행하는 파이프라인이 없기 때문에 데이터 자산의 활용도가 낮다.

이 시스템은 기존 수집·AI 요약 파이프라인의 **하류(downstream) 가치 창출 레이어**로, 추가 수집 비용 없이 외부 도달 범위를 확장한다.

---

## 3. 사용자 페르소나 및 시나리오

### 페르소나 A — 콘텐츠 운영자 (Admin)
- 매일 아침 최신 뉴스 중 트위터에 올릴 만한 3~5개를 골라 스레드를 작성하고 싶다
- "오늘 경제 분야 중요도 높은 뉴스 5개로 트위터 스레드 만들어줘"

### 페르소나 B — 마케터 (Admin)
- 주간 투자 인사이트 블로그 포스트를 자동으로 초안 생성하고 싶다
- "이번 주 IT 섹터 뉴스 + 공시 혼합해서 블로그 글 초안 만들어줘"

### 페르소나 C — 개발자 (미래: API 연동)
- 외부 서비스에서 TeleNews의 콘텐츠 생성 API를 호출하여 자동 발행 파이프라인을 구축하고 싶다

---

## 4. 핵심 기능 정의

### 3-1. 소스 선택 방식 (3가지 모드)

#### Mode 1. 수동 선택 (MANUAL)
- 관리자가 어드민 UI에서 articles 목록을 보고 **체크박스로 직접 선택**
- 최소 1개 ~ 최대 20개 선택 가능
- 선택 후 "콘텐츠 생성" 버튼 클릭

#### Mode 2. 최신 N개 자동 선택 (LATEST_N)
- 조건(카테고리, 콘텐츠유형, 중요도 임계값)을 설정하면 **최신 N개를 자동으로 선택**
- 기본값: 최신 5개
- 설정 가능 조건:
  - `content_type`: NEWS / DISCLOSURE / RESEARCH / 혼합
  - `category`: ECONOMY / TECH / STOCK 등 (테마 기반)
  - `min_importance_score`: 0.0~1.0 (기본 0.5)
  - `status`: PUBLISHED / AUTO_PUBLISHED 필터 (발행된 것만)
  - `hours_ago`: 최근 N시간 이내 (기본 24시간)
  - `n`: 선택 개수 (기본 5, 최대 20)

#### Mode 3. 클러스터링 기반 우선순위 선택 (CLUSTERED) — Phase 2+
- 유사 뉴스를 **임베딩 기반으로 클러스터링**하여 대표 기사를 선정
- 클러스터별 중요도 점수를 합산하여 **상위 클러스터의 대표 기사** 선택
- 중복 정보를 제거하고 다양성 있는 소스 조합 구성
- 구현 방식: OpenAI text-embedding-3-small → cosine similarity → K-means

> **Phase 1 범위**: Mode 1(수동) + Mode 2(최신N) 구현  
> **Phase 2 범위**: Mode 3(클러스터링) 추가

---

### 3-2. 프롬프트 레이어 구조

선택된 articles를 2단계로 처리한다.

```
[선택된 articles (1~20개)]
          ↓
┌─────────────────────────────────────┐
│  Prompt Layer 1: 정제 레이어        │
│  - 선택된 기사들의 핵심 인사이트    │
│    를 하나의 응축된 텍스트로 통합   │
│  - 중복 정보 제거, 중요도 재평가   │
│  - 핵심 메시지 1~3개 추출           │
│  - 출력: refined_context (JSON)     │
└─────────────────────────────────────┘
          ↓
┌─────────────────────────────────────┐
│  Prompt Layer 2: 포맷 생성 레이어   │
│  - refined_context를 받아           │
│    목적별 포맷으로 변환             │
│  - TWITTER: 트위터 스레드 (5~10개) │
│  - BLOG: 블로그 포스트 초안        │
│  - NEWSLETTER: 뉴스레터 단락       │
│  - REPORT: 투자 리포트 형식        │
└─────────────────────────────────────┘
          ↓
[generated_contents 테이블 저장]
```

> **현재 PRD 범위**: Prompt Layer 1 (정제) + Layer 2 (트위터 / 블로그) 구현  
> 포맷 레이어는 `output_format` 파라미터로 확장 가능한 구조로 설계

---

### 3-3. 출력 포맷 정의

#### TWITTER (트위터 스레드)
```
[트윗 1/N] 🔥 헤드라인 (메인 인사이트, 280자 이내)

[트윗 2/N] 📊 핵심 데이터 또는 공시 요약 (280자 이내)

[트윗 3/N] 🏦 종목 영향 또는 투자 포인트 (280자 이내)

[트윗 4/N] ⚠️ 리스크 / 주의사항 (280자 이내)

[트윗 N/N] 🔗 출처 링크 + 해시태그 (#TeleNews #투자 #경제)
```
- 트윗 수: 3~8개 (소스 수와 중요도에 따라 자동 결정)
- 각 트윗: 280자 이내 (이모지 포함)
- 해시태그: 카테고리 기반 자동 생성

#### BLOG (블로그 포스트 초안)
```markdown
# [제목] (SEO 최적화, 30~50자)

## 핵심 요약
[2~3문장 리드 문단]

## 주요 내용
### 1. [소주제]
[본문 단락]

### 2. [소주제]
[본문 단락]

## 투자 인사이트
[분석 내용]

## 출처
- [기사 제목] (날짜)
- [공시명] (날짜)
```
- 분량: 500~1500자 (소스 수에 따라 자동 조절)
- 마크다운 형식 출력
- SEO 메타 키워드 자동 생성

---

## 5. DB 설계 (Source 흐름 관점)

### 4-1. 전체 데이터 흐름

```
[수집 파이프라인]
channels → raw_messages → articles (content_type: NEWS/DISCLOSURE/RESEARCH)
                               ↓
                     [콘텐츠 생성 파이프라인]
                               ↓
                  content_generation_jobs (생성 작업 마스터)
                          ↓              ↓
           content_job_sources    content_job_config
           (사용된 articles N:M)  (선택 조건 스냅샷)
                               ↓
                  generated_contents (생성된 최종 콘텐츠)
                               ↓
                  content_publish_logs (발행 이력 — Phase 2)
```

### 4-2. 신규 테이블 정의

#### `content_generation_jobs` — 생성 작업 마스터

```sql
CREATE TABLE content_generation_jobs (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,

    -- 작업 메타데이터
    title               VARCHAR(200) NOT NULL COMMENT '작업 제목 (관리자 식별용)',
    output_format       VARCHAR(30)  NOT NULL COMMENT 'TWITTER / BLOG / NEWSLETTER / REPORT',
    selection_mode      VARCHAR(30)  NOT NULL COMMENT 'MANUAL / LATEST_N / CLUSTERED',

    -- 소스 선택 조건 (LATEST_N / CLUSTERED 모드에서 사용)
    filter_content_type VARCHAR(20)  NULL     COMMENT 'NEWS / DISCLOSURE / RESEARCH / null(ALL)',
    filter_category     VARCHAR(30)  NULL     COMMENT '카테고리 필터 (null=전체)',
    filter_min_score    DECIMAL(3,2) NULL     DEFAULT 0.5 COMMENT '최소 중요도 점수',
    filter_hours_ago    INT          NULL     DEFAULT 24  COMMENT '최근 N시간 이내',
    filter_n            INT          NULL     DEFAULT 5   COMMENT '선택 개수 (LATEST_N 모드)',

    -- 작업 상태
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                        COMMENT 'PENDING / REFINING / GENERATING / COMPLETED / FAILED',

    -- 정제 레이어 결과 (Prompt Layer 1 출력)
    refined_context     JSON         NULL     COMMENT '정제된 핵심 인사이트 (Layer 1 출력)',

    -- 오류 정보
    error_message       TEXT         NULL     COMMENT '실패 시 오류 메시지',
    retry_count         INT          NOT NULL DEFAULT 0,

    -- 생성자
    created_by          BIGINT       NOT NULL COMMENT 'users.id FK',

    -- Soft Delete
    deleted_at          DATETIME     NULL COMMENT 'Soft delete 타임스탬프 (null=유효)',

    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_cgj_users FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_cgj_status (status),
    INDEX idx_cgj_output_format (output_format),
    INDEX idx_cgj_created_by (created_by),
    INDEX idx_cgj_created_at (created_at),
    INDEX idx_cgj_deleted_at (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### `content_job_sources` — 작업에 사용된 articles (N:M 매핑)

```sql
CREATE TABLE content_job_sources (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id      BIGINT NOT NULL COMMENT 'content_generation_jobs.id FK',
    article_id  BIGINT NOT NULL COMMENT 'articles.id FK',

    -- 선택 당시 스냅샷 (articles가 변경되더라도 보존)
    article_title       VARCHAR(500) NOT NULL COMMENT '선택 당시 기사 제목',
    article_summary     TEXT         NOT NULL COMMENT '선택 당시 AI 요약',
    article_content_type VARCHAR(20) NOT NULL COMMENT '선택 당시 content_type',
    article_category    VARCHAR(30)  NOT NULL COMMENT '선택 당시 category',
    article_importance  DECIMAL(3,2) NOT NULL COMMENT '선택 당시 중요도 점수',
    article_sentiment   VARCHAR(20)  NOT NULL COMMENT '선택 당시 sentiment',
    article_published_at DATETIME   NULL     COMMENT '선택 당시 발행일',

    -- 우선순위 (클러스터링 모드에서 활용)
    priority_rank       INT          NOT NULL DEFAULT 1 COMMENT '소스 우선순위 (1=가장 중요)',
    cluster_id          VARCHAR(36)  NULL COMMENT '클러스터 ID (CLUSTERED 모드)',

    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_cjs_job     FOREIGN KEY (job_id)     REFERENCES content_generation_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_cjs_article FOREIGN KEY (article_id) REFERENCES articles(id),
    UNIQUE KEY uk_cjs_job_article (job_id, article_id),
    INDEX idx_cjs_job_id (job_id),
    INDEX idx_cjs_article_id (article_id),
    INDEX idx_cjs_priority (job_id, priority_rank)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### `generated_contents` — 생성된 최종 콘텐츠

```sql
CREATE TABLE generated_contents (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id          BIGINT      NOT NULL COMMENT 'content_generation_jobs.id FK',

    -- 출력 포맷 정보
    output_format   VARCHAR(30) NOT NULL COMMENT 'TWITTER / BLOG / NEWSLETTER / REPORT',

    -- 생성된 콘텐츠 (포맷에 따라 구조가 다름)
    content_body    LONGTEXT    NOT NULL COMMENT '생성된 콘텐츠 본문',
    content_meta    JSON        NULL
                    COMMENT '포맷별 메타 (트위터: tweet_count, 블로그: seo_keywords, word_count 등)',

    -- 품질 평가
    quality_score   DECIMAL(3,2) NULL COMMENT '품질 점수 (0.0~1.0, AI 자체 평가)',

    -- 콘텐츠 상태
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                    COMMENT 'DRAFT / APPROVED / PUBLISHED / REJECTED',
    approved_by     BIGINT      NULL COMMENT '승인자 users.id',
    approved_at     DATETIME    NULL,
    rejection_reason TEXT       NULL COMMENT '반려 사유',

    -- 편집 이력 (관리자가 수정한 경우)
    edited_body     LONGTEXT    NULL COMMENT '관리자 수정 본문 (null이면 content_body 사용)',
    is_edited       BOOLEAN     NOT NULL DEFAULT FALSE,

    -- Soft Delete
    deleted_at      DATETIME    NULL COMMENT 'Soft delete 타임스탬프 (null=유효)',

    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_gc_job         FOREIGN KEY (job_id)      REFERENCES content_generation_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_gc_approved_by FOREIGN KEY (approved_by) REFERENCES users(id),
    INDEX idx_gc_job_id (job_id),
    INDEX idx_gc_status (status),
    INDEX idx_gc_output_format (output_format),
    INDEX idx_gc_created_at (created_at),
    INDEX idx_gc_deleted_at (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### `content_publish_logs` — 외부 플랫폼 발행 이력 (Phase 2)

```sql
CREATE TABLE content_publish_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    content_id      BIGINT      NOT NULL COMMENT 'generated_contents.id FK',
    platform        VARCHAR(30) NOT NULL COMMENT 'TWITTER / TISTORY / NAVER_BLOG / MEDIUM',
    platform_post_id VARCHAR(200) NULL    COMMENT '외부 플랫폼에서 발급한 post ID / URL',
    publish_status  VARCHAR(20) NOT NULL COMMENT 'SUCCESS / FAILED / PENDING',
    error_message   TEXT        NULL,
    published_at    DATETIME    NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_cpl_content FOREIGN KEY (content_id) REFERENCES generated_contents(id),
    INDEX idx_cpl_content_id (content_id),
    INDEX idx_cpl_platform (platform),
    INDEX idx_cpl_publish_status (publish_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 4-3. 기존 테이블과의 관계

```
articles
  ├── content_type: NEWS / DISCLOSURE / RESEARCH    ← 소스 유형 구분
  ├── category: ECONOMY / TECH / STOCK ...          ← 카테고리 필터
  ├── importance_score: 0.0~1.0                     ← 우선순위 기준
  ├── status: PUBLISHED / AUTO_PUBLISHED            ← 소스 대상 필터
  └── summary (AI 요약 텍스트)                       ← Prompt Layer 1 입력

content_job_sources.article_id → articles.id        ← 소스 연결
content_generation_jobs.id ← content_job_sources.job_id
content_generation_jobs.id → generated_contents.job_id
generated_contents.id → content_publish_logs.content_id
users.id → content_generation_jobs.created_by
users.id → generated_contents.approved_by
```

---

## 6. AI 프롬프트 레이어 상세 설계

### 6-1. Prompt Layer 1 — 정제 레이어 (Refinement)

**목적**: 선택된 N개의 articles 요약들을 하나의 응축된 인사이트 JSON으로 변환

**입력 구성**:
```
System: [정제 프롬프트]
User:
[기사 1] 제목: {title}, 카테고리: {category}, 중요도: {importance_score}
요약: {summary}
키워드: {keywords}

[기사 2] ...
```

**시스템 프롬프트**:
```
당신은 투자 인사이트 전문 편집자입니다.
주어진 복수의 투자 관련 뉴스/공시/리서치 요약들을 분석하여,
다음 JSON 형태로 핵심 인사이트를 응축하세요:

{
  "core_message": "이 뉴스들이 전달하는 핵심 메시지 (1~2문장)",
  "key_points": [
    {"point": "핵심 포인트 1", "source_indices": [0, 1], "importance": 0.9},
    {"point": "핵심 포인트 2", "source_indices": [2], "importance": 0.7}
  ],
  "market_impact": "시장/투자 영향 분석 (2~3문장)",
  "risk_factors": ["리스크 요인 1", "리스크 요인 2"],
  "stock_mentions": [{"code": "005930", "name": "삼성전자", "context": "언급 맥락"}],
  "overall_sentiment": "POSITIVE|NEUTRAL|NEGATIVE",
  "overall_importance": 0.0~1.0,
  "suggested_tags": ["#태그1", "#태그2", "#태그3"]
}

규칙:
- 중복 정보는 통합하고 가장 중요한 내용을 우선
- source_indices는 입력 기사의 0-based 인덱스
- 반드시 유효한 JSON만 출력
```

**출력**: `refined_context` JSON → `content_generation_jobs.refined_context`에 저장

#### Layer 1 Fallback 규칙

| 상황 | 처리 방식 |
|------|----------|
| OpenAI API 타임아웃 (30초 초과) | `retry_count` 증가 후 최대 2회 재시도, 이후 `FAILED` 처리 |
| JSON 파싱 실패 (유효하지 않은 JSON 응답) | 재시도 1회, 이후 `refined_context = null`로 `FAILED` 처리 |
| 부분 필드 누락 (`key_points` 등) | 누락 필드에 빈 배열/기본값 주입 후 `GENERATING` 진행 허용 |
| `core_message` 누락 | Fallback: 첫 번째 소스의 `article_title`을 `core_message`로 대체 |
| 모든 소스가 `importanceScore < 0.3` | `overall_importance = 0.3`으로 하한 보정 |

---

### 6-2. Prompt Layer 2 — 포맷 생성 레이어 (Format Generation)

**목적**: `refined_context`를 받아 목적별 포맷의 최종 콘텐츠 생성

#### Layer 2 Fallback 규칙

| 상황 | 처리 방식 |
|------|----------|
| OpenAI API 타임아웃 (45초 초과) | 최대 2회 재시도 후 `FAILED` 처리 |
| JSON 파싱 실패 | `content_body`에 원시 텍스트 응답 저장, `content_meta = null`로 `COMPLETED` 처리 |
| 트위터 포맷에서 280자 초과 트윗 감지 | `content_meta.warnings`에 해당 트윗 인덱스 기록 (자동 자르기 금지 — 편집은 관리자가 수행) |
| 블로그 포맷에서 `word_count < 300` | 재생성 1회 시도, 이후 `content_meta.warnings`에 기록 |
| `refined_context`가 null인 경우 | Layer 2 호출 스킵, 작업 `FAILED` 처리 |

#### TWITTER 포맷 프롬프트

```
당신은 투자 인사이트 트위터 전문 계정의 에디터입니다.
주어진 정제된 인사이트를 트위터 스레드로 변환하세요.

규칙:
- 각 트윗은 280자 이내 (이모지 포함)
- 첫 트윗은 임팩트 있는 헤드라인으로 시작
- 스레드 형식: [1/N], [2/N] ... [N/N]
- 마지막 트윗에 #TeleNews와 카테고리 해시태그 포함
- 반드시 유효한 JSON으로 응답:

{
  "tweet_count": N,
  "tweets": [
    {"index": 1, "text": "트윗 내용 (280자 이내)", "char_count": 150},
    ...
  ],
  "hashtags": ["#투자", "#경제"],
  "estimated_engagement": "HIGH|MEDIUM|LOW"
}
```

#### BLOG 포맷 프롬프트

```
당신은 투자 인사이트 블로그 전문 작가입니다.
주어진 정제된 인사이트를 SEO 최적화된 블로그 포스트 초안으로 변환하세요.

규칙:
- 제목: 30~50자, SEO 최적화
- 구조: 도입부 → 주요 내용 3~5개 소제목 → 투자 인사이트 → 출처
- 마크다운 형식 사용
- 분량: 700~1500자
- 반드시 유효한 JSON으로 응답:

{
  "title": "SEO 제목",
  "meta_description": "검색 결과 설명 (150자 이내)",
  "seo_keywords": ["키워드1", "키워드2"],
  "body_markdown": "## 본문 마크다운...",
  "word_count": 숫자,
  "reading_time_min": 숫자
}
```

---

## 7. API 설계

### 6-1. 엔드포인트 목록

```
# 콘텐츠 생성 작업
POST   /api/v1/admin/content-jobs                # 새 생성 작업 시작
GET    /api/v1/admin/content-jobs                # 작업 목록 조회 (페이지네이션)
GET    /api/v1/admin/content-jobs/{id}           # 작업 상세 (소스 + 생성 결과 포함)
GET    /api/v1/admin/content-jobs/{id}/status    # 작업 상태 폴링

# 소스 후보 미리보기 (생성 전 확인용)
POST   /api/v1/admin/content-jobs/preview-sources  # 선택 조건으로 소스 미리보기

# 생성된 콘텐츠 관리
GET    /api/v1/admin/generated-contents          # 생성 콘텐츠 목록
GET    /api/v1/admin/generated-contents/{id}     # 콘텐츠 상세
PUT    /api/v1/admin/generated-contents/{id}     # 콘텐츠 수정 (edited_body)
POST   /api/v1/admin/generated-contents/{id}/approve  # 승인
POST   /api/v1/admin/generated-contents/{id}/reject   # 반려 (사유 필수)

# 발행 (Phase 2)
POST   /api/v1/admin/generated-contents/{id}/publish  # 외부 플랫폼 발행
```

### 6-2. 주요 Request/Response 예시

#### POST /api/v1/admin/content-jobs (생성 작업 시작)

**Request (MANUAL 모드)**:
```json
{
  "title": "오늘의 경제 트위터 스레드",
  "outputFormat": "TWITTER",
  "selectionMode": "MANUAL",
  "articleIds": [1024, 1025, 1031, 1042, 1055]
}
```

**Request (LATEST_N 모드)**:
```json
{
  "title": "IT섹터 최신 5개 블로그 초안",
  "outputFormat": "BLOG",
  "selectionMode": "LATEST_N",
  "filterContentType": "NEWS",
  "filterCategory": "TECH",
  "filterMinScore": 0.6,
  "filterHoursAgo": 24,
  "filterN": 5
}
```

**Response (202 Accepted)**:
```json
{
  "success": true,
  "data": {
    "jobId": 42,
    "status": "PENDING",
    "estimatedSeconds": 15,
    "pollingUrl": "/api/v1/admin/content-jobs/42/status"
  }
}
```

#### GET /api/v1/admin/content-jobs/{id} (작업 상세)

**Response**:
```json
{
  "success": true,
  "data": {
    "id": 42,
    "title": "오늘의 경제 트위터 스레드",
    "outputFormat": "TWITTER",
    "selectionMode": "MANUAL",
    "status": "COMPLETED",
    "sources": [
      {
        "rank": 1,
        "articleId": 1024,
        "title": "한은 기준금리 동결...",
        "contentType": "NEWS",
        "importanceScore": 0.85,
        "sentiment": "NEUTRAL"
      }
    ],
    "refinedContext": {
      "core_message": "한은 금리 동결 + 미국 물가 지표 호조...",
      "overall_importance": 0.78
    },
    "generatedContent": {
      "id": 101,
      "status": "DRAFT",
      "outputFormat": "TWITTER",
      "contentBody": "[전체 트윗 스레드 텍스트]",
      "contentMeta": {
        "tweet_count": 6,
        "tweets": [...]
      },
      "qualityScore": 0.82
    },
    "createdAt": "2026-04-14T09:00:00"
  }
}
```

---

## 8. 상태 머신 (State Machine)

### content_generation_jobs.status

```
[PENDING]
    ↓ (소스 선택 완료, Layer 1 호출 시작)
[REFINING]   ← Prompt Layer 1 (정제) 실행 중
    ↓ (refined_context 저장 완료, Layer 2 호출 시작)
[GENERATING] ← Prompt Layer 2 (포맷 생성) 실행 중
    ↓ (generated_contents 저장 완료)
[COMPLETED]
    ↓ (API 오류 또는 파싱 실패 시)
[FAILED]     ← retry_count < 2이면 PENDING으로 재시도
```

### generated_contents.status

```
[DRAFT]      ← 생성 완료, 관리자 검토 대기
    ↓ (관리자 승인)        ↓ (관리자 반려)
[APPROVED]             [REJECTED]
    ↓ (발행 — Phase 2)
[PUBLISHED]
```

---

## 9. 프론트엔드 설계

### 9-1. 어드민 메뉴 구조 추가

```
현재: 대시보드 / 소스 관리 / 테마 관리 / 뉴스 큐레이션 / 분류 규칙 / 공시 관리
추가: 콘텐츠 만들기 ← 신설
```

### 9-2. 콘텐츠 만들기 페이지 (/dashboard/contents)

**레이아웃 (3-Step Wizard)**:

```
Step 1. 소스 선택
┌─────────────────────────────────────────────────┐
│ 선택 모드: [수동 선택] [최신 N개] [클러스터링]   │
│                                                   │
│ [수동 선택 모드]                                  │
│ ┌──────────────────────────────────────────────┐ │
│ │ 필터: 카테고리▼  콘텐츠유형▼  기간▼           │ │
│ │ ┌──────────────────────────────────────────┐ │ │
│ │ │ ☐ [중요도 ●●●] 한은 기준금리 동결... NEWS │ │ │
│ │ │ ☐ [중요도 ●●○] 삼성전자 3분기 실적... DISC│ │ │
│ │ │ ☑ [중요도 ●●●] 반도체 수출 호조... NEWS   │ │ │
│ │ └──────────────────────────────────────────┘ │ │
│ └──────────────────────────────────────────────┘ │
│                                                   │
│ [최신 N개 모드]                                   │
│ 카테고리: [경제▼]  콘텐츠유형: [전체▼]           │
│ 최소 중요도: [0.6] 기간: [24시간▼] 개수: [5]     │
│ [소스 미리보기] → 5개 기사 목록 표시               │
│                                         [다음 →]  │
└─────────────────────────────────────────────────┘

Step 2. 출력 설정
┌─────────────────────────────────────────────────┐
│ 출력 형식: [🐦 트위터 스레드] [📝 블로그 초안]   │
│            [📧 뉴스레터] [📊 투자 리포트]         │
│                                                   │
│ 작업 제목: [오늘의 경제 트위터 스레드_________]   │
│                                                   │
│ 선택된 소스 요약:                                 │
│ • 반도체 수출 호조... (중요도 0.85, 긍정)        │
│ • 한은 금리 동결... (중요도 0.78, 중립)          │
│ • 美 ISM 제조업 PMI... (중요도 0.71, 긍정)       │
│                              [← 이전] [생성 시작]│
└─────────────────────────────────────────────────┘

Step 3. 결과 확인 및 편집
┌─────────────────────────────────────────────────┐
│ ✅ 콘텐츠 생성 완료   품질 점수: 0.82/1.0        │
│                                                   │
│ [생성된 트위터 스레드]                            │
│ ┌──────────────────────────────────────────────┐ │
│ │ [1/6] 🔥 반도체 수출 24% 급증+금리동결...    │ │
│ │ [2/6] 📊 삼성전자·SK하이닉스 수혜 전망...    │ │
│ │ [3/6] 💰 한은 기준금리 3.5% 동결 결정...     │ │
│ │ ...                                          │ │
│ └──────────────────────────────────────────────┘ │
│                                                   │
│ [✏️ 수동 편집]  [✅ 승인]  [❌ 반려]  [🔄 재생성]│
└─────────────────────────────────────────────────┘
```

### 9-3. 콘텐츠 목록 페이지 (/dashboard/contents/list)

- 생성된 콘텐츠 카드 목록
- 필터: 상태(DRAFT/APPROVED/PUBLISHED) × 포맷(TWITTER/BLOG)
- 각 카드: 제목, 포맷 뱃지, 상태 뱃지, 소스 수, 품질 점수, 생성일
- 클릭 시 상세 페이지 이동

### 9-4. 프론트엔드 Feature-Sliced 코드 구조 (frontend.mdc 기준)

```
src/
├── app/
│   └── (admin)/
│       └── dashboard/
│           └── contents/
│               ├── page.tsx           # 3-Step Wizard (소스 선택 → 출력 설정 → 결과)
│               └── list/
│                   └── page.tsx       # 생성 콘텐츠 목록
│
├── features/
│   └── content/
│       ├── api/
│       │   └── contentApi.ts          # API 호출 함수 (jobs, contents, preview)
│       ├── components/
│       │   ├── ContentJobWizard.tsx   # 3-Step Wizard 컨테이너
│       │   ├── SourceSelector.tsx     # Step 1: 수동/LATEST_N 소스 선택
│       │   ├── SourcePreviewList.tsx  # 미리보기 기사 목록
│       │   ├── OutputFormatSelector.tsx # Step 2: 출력 포맷 + 제목 입력
│       │   ├── ContentResultPanel.tsx # Step 3: 생성 결과 + 편집/승인/반려
│       │   ├── TwitterThreadPreview.tsx # 트위터 스레드 렌더링
│       │   ├── BlogPostPreview.tsx    # 블로그 마크다운 렌더링
│       │   ├── ContentJobCard.tsx     # 목록 페이지 카드
│       │   └── ContentJobStatusBadge.tsx # 상태 뱃지 (폴링 포함)
│       ├── hooks/
│       │   ├── useContentJobs.ts      # 작업 목록/상세/상태 폴링 (TanStack Query)
│       │   ├── usePreviewSources.ts   # 소스 미리보기 훅
│       │   └── useContentActions.ts   # 승인/반려/수정 뮤테이션
│       ├── stores/
│       │   └── contentJobStore.ts     # Zustand: 위저드 단계, 선택 소스, 출력 설정
│       └── types/
│           └── content.types.ts       # ContentJob, GeneratedContent, OutputFormat 타입
│
└── entities/
    └── content.ts                     # 공유 도메인 타입 정의
```

#### 핵심 타입 정의 (`content.types.ts`)

```typescript
export type OutputFormat = 'TWITTER' | 'BLOG' | 'NEWSLETTER' | 'REPORT';
export type SelectionMode = 'MANUAL' | 'LATEST_N' | 'CLUSTERED';
export type ContentJobStatus = 'PENDING' | 'REFINING' | 'GENERATING' | 'COMPLETED' | 'FAILED';
export type ContentStatus = 'DRAFT' | 'APPROVED' | 'PUBLISHED' | 'REJECTED';

export interface ContentJob {
  id: number;
  title: string;
  outputFormat: OutputFormat;
  selectionMode: SelectionMode;
  status: ContentJobStatus;
  sources: ContentJobSource[];
  refinedContext: RefinedContext | null;
  generatedContent: GeneratedContent | null;
  createdAt: string;
}

export interface GeneratedContent {
  id: number;
  outputFormat: OutputFormat;
  contentBody: string;
  contentMeta: TwitterMeta | BlogMeta | null;
  qualityScore: number | null;
  status: ContentStatus;
  editedBody: string | null;
  isEdited: boolean;
}

export interface TwitterMeta {
  tweet_count: number;
  tweets: { index: number; text: string; char_count: number }[];
  hashtags: string[];
  estimated_engagement: 'HIGH' | 'MEDIUM' | 'LOW';
  warnings?: number[]; // 280자 초과 트윗 인덱스
}

export interface BlogMeta {
  title: string;
  meta_description: string;
  seo_keywords: string[];
  word_count: number;
  reading_time_min: number;
  warnings?: string[];
}
```

#### 렌더링 전략

| 페이지 | 전략 | 이유 |
|--------|------|------|
| `/dashboard/contents` (Wizard) | CSR | 인증 필요, 실시간 상태 폴링 |
| `/dashboard/contents/list` | CSR | 인증 필요, 동적 필터 |

---

## 10. 백엔드 클린 아키텍처 구조

```
application/
└── content/
    ├── usecase/
    │   ├── CreateContentJobUseCase.kt     # 작업 생성 + 소스 선택
    │   ├── PreviewSourcesUseCase.kt       # 소스 미리보기
    │   ├── RefineSourcesUseCase.kt        # Prompt Layer 1 실행
    │   ├── GenerateContentUseCase.kt      # Prompt Layer 2 실행
    │   ├── GetContentJobsUseCase.kt       # 작업 목록/상세 조회
    │   ├── ApproveContentUseCase.kt       # 콘텐츠 승인/반려
    │   └── PublishContentUseCase.kt       # 외부 발행 (Phase 2)
    ├── port/
    │   ├── ContentRefinerPort.kt          # Layer 1 포트
    │   └── ContentGeneratorPort.kt        # Layer 2 포트

domain/
└── content/
    ├── ContentGenerationJob.kt            # 도메인 엔티티
    ├── ContentJobSource.kt                # 소스 매핑 엔티티
    ├── GeneratedContent.kt                # 생성 콘텐츠 엔티티
    ├── OutputFormat.kt                    # Enum (TWITTER, BLOG, ...)
    ├── SelectionMode.kt                   # Enum (MANUAL, LATEST_N, CLUSTERED)
    ├── ContentJobStatus.kt                # Enum
    ├── ContentStatus.kt                   # Enum
    ├── ContentGenerationJobRepository.kt  # 포트
    ├── ContentJobSourceRepository.kt      # 포트
    └── GeneratedContentRepository.kt      # 포트

infrastructure/
└── ai/
    ├── OpenAiContentRefinerAdapter.kt     # Layer 1 구현 (정제)
    └── OpenAiContentGeneratorAdapter.kt   # Layer 2 구현 (포맷 생성)

└── persistence/
    └── content/
        ├── ContentGenerationJobEntity.kt
        ├── ContentJobSourceEntity.kt
        ├── GeneratedContentEntity.kt
        └── 각 JpaRepository + RepositoryImpl

presentation/
└── rest/
    └── admin/
        ├── AdminContentJobController.kt
        └── AdminGeneratedContentController.kt
```

---

## 11. 구현 우선순위 및 마일스톤

### Phase 1 — MVP (핵심 기능)

| 순서 | 항목 | 예상 공수 |
|------|------|----------|
| 1 | DB 마이그레이션 V18: 3개 테이블 (`content_generation_jobs`, `content_job_sources`, `generated_contents`) — `content_publish_logs`는 Phase 2(V19) | 0.5일 |
| 2 | 도메인 엔티티 + Repository 포트 | 0.5일 |
| 3 | JPA 엔티티 + Repository 구현체 | 0.5일 |
| 4 | CreateContentJobUseCase (MANUAL + LATEST_N) | 1일 |
| 5 | PreviewSourcesUseCase | 0.5일 |
| 6 | OpenAiContentRefinerAdapter (Layer 1) | 1일 |
| 7 | OpenAiContentGeneratorAdapter (Layer 2: TWITTER) | 1일 |
| 8 | OpenAiContentGeneratorAdapter (Layer 2: BLOG) | 0.5일 |
| 9 | AdminContentJobController + DTO | 0.5일 |
| 10 | AdminGeneratedContentController (CRUD + 승인/반려) | 0.5일 |
| 11 | 프론트엔드 3-Step Wizard UI | 2일 |
| 12 | 프론트엔드 콘텐츠 목록/상세 | 1일 |
| **합계** | | **~9일** |

### Phase 2 — 고도화

| 항목 | 설명 |
|------|------|
| 클러스터링 모드 | OpenAI 임베딩 + K-means 기반 소스 선택 |
| 외부 발행 연동 | 트위터 API v2 / 티스토리 API 자동 발행 |
| 품질 피드백 루프 | 발행 후 인게이지먼트 지표 수집 → 프롬프트 개선 |
| 템플릿 시스템 | 포맷별 프롬프트 템플릿 어드민 CRUD |
| 예약 발행 | 크론 기반 자동 생성 + 예약 발행 스케줄러 |

---

## 12. 비기능 요구사항

| 항목 | 기준 |
|------|------|
| AI 응답 Timeout | Layer 1: 30초, Layer 2: 45초 |
| 재시도 | 최대 2회, 지수 백오프 |
| 동시 실행 | 사용자당 동시 작업 3개 제한 |
| 콘텐츠 보관 | 생성 콘텐츠 90일 보관 후 아카이브 |
| 비용 관리 | Layer 1 max_tokens: 800, Layer 2 max_tokens: 1500 |
| 접근 제어 | 콘텐츠 생성/승인: ADMIN 권한만 |

---

## 13. 보안 요구사항

| 항목 | 요구사항 |
|------|---------|
| 접근 제어 | 콘텐츠 생성·승인·반려·수정 API 전체 `ADMIN` 권한 필수 (Spring Security `hasRole('ADMIN')`) |
| JWT 인증 | 모든 `/api/v1/admin/content-*` 엔드포인트는 `Authorization: Bearer {accessToken}` 헤더 필수 |
| OpenAI API 키 | `OPENAI_API_KEY`는 AWS Secrets Manager 관리, 절대 코드/로그에 노출 금지 |
| 트위터 API 키 (Phase 2) | `TWITTER_API_KEY`, `TWITTER_API_SECRET`, `TWITTER_ACCESS_TOKEN` — Secrets Manager 관리 |
| Rate Limiting | 콘텐츠 생성 API: ADMIN 사용자당 동시 작업 3개 제한 (Application 레이어에서 검증) |
| AI 응답 로깅 | AI 응답 내용 전체를 운영 로그에 기록 금지 (토큰 비용 식별 정보만 로깅) |
| Soft Delete 권한 | `deleted_at` 설정(삭제)은 ADMIN만 가능, 하드 삭제 API 미제공 |
| 외부 발행 검증 (Phase 2) | 발행 전 `status = APPROVED` 확인 필수, `DRAFT` / `REJECTED` 상태 발행 요청 차단 |

---

## 14. 성공 지표

### 정량 지표 (Phase 1 완료 기준)

| 지표 | 목표값 | 측정 방법 |
|------|--------|----------|
| 콘텐츠 생성 성공률 | ≥ 95% | `COMPLETED / (COMPLETED + FAILED)` |
| Layer 1 평균 응답 시간 | ≤ 15초 | 서버 로그 측정 |
| Layer 2 평균 응답 시간 | ≤ 20초 | 서버 로그 측정 |
| 트위터 포맷 품질 점수 | ≥ 0.75 (AI 자체 평가) | `generated_contents.quality_score` 평균 |
| 블로그 포맷 글자 수 | 700자 이상 | `content_meta.word_count` 평균 |
| 관리자 승인률 | ≥ 70% | `APPROVED / (APPROVED + REJECTED)` |

### 정량 지표 (Phase 2 완료 기준)

| 지표 | 목표값 | 측정 방법 |
|------|--------|----------|
| 트위터 자동 발행 성공률 | ≥ 99% | `content_publish_logs.publish_status = SUCCESS` 비율 |
| 클러스터링 소스 다양성 | 동일 기사 중복 0건 | 클러스터별 대표 기사 중복 검증 |
| 월간 콘텐츠 발행량 | ≥ 60건/월 | `generated_contents.status = PUBLISHED` 집계 |

---

## 15. 리스크 및 대응

| 리스크 | 가능성 | 영향도 | 대응 방안 |
|--------|--------|--------|----------|
| OpenAI API 비용 폭증 (20개 기사 × Layer 1+2) | 중 | 높음 | `max_tokens` 엄격 제한, 사용자당 일일 생성 횟수 제한(10회), 월간 비용 모니터링 알림 |
| AI 생성 콘텐츠 품질 불균일 | 높음 | 중 | 품질 점수 0.6 미만 시 관리자 경고 표시, DRAFT → APPROVED 단계 필수 검토 |
| 트위터 API 정책 변경/요금 인상 (Phase 2) | 중 | 중 | `PublishContentUseCase`를 플랫폼 독립적으로 설계 (`ContentPublisherPort` 어댑터 패턴) |
| 저작권 문제 (기사 요약 → 외부 발행) | 낮음 | 높음 | AI 요약 기반 재창작물임을 출처 명시, 법무 검토 후 약관 정비 |
| articles 데이터 품질 저하 시 생성 품질 하락 | 중 | 중 | `min_importance_score ≥ 0.5` 기본 필터 적용, PUBLISHED/AUTO_PUBLISHED 상태 기사만 소스로 허용 |
| 동시 AI 호출 폭증 (관리자 여러 명 동시 생성) | 낮음 | 중 | 사용자당 동시 작업 3개 제한, Spring `@Async` 스레드 풀 크기 제한 |

---

## 16. 변경 이력

| 버전 | 날짜 | 내용 |
|------|------|------|
| v1.0.0 | 2026-04-14 | 초안 작성 (Phase 1 MVP 범위 정의) |
| v1.0.1 | 2026-04-14 | PRD 검증 보완: 목차·비전·리스크·성공 지표·보안 섹션 추가, DB FK 결함 수정, AI fallback 로직 추가, 프론트엔드 코드 구조 추가 |
