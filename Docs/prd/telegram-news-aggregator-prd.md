# 📋 PRD: Telegram News Aggregator (TeleNews)

**버전**: v1.2.0  
**작성일**: 2026-03-13  
**최종 수정일**: 2026-03-13  
**작성자**: Product Team  
**상태**: 개발 진행(In Progress)  
**레퍼런스**: [moneytoring.ai](https://www.moneytoring.ai/)  
**검토 예정일**: 2026-03-20

---

## 1. 제품 개요 (Product Overview)

### 1.1 비전
텔레그램 채널, **주요 신문사/언론사** 등 다양한 소스에서 실시간으로 금융/경제 뉴스를 수집하고, AI가 자동으로 요약·분석한 뒤 **관리자가 큐레이션하여 발행**하는 **금융 뉴스 인사이트 플랫폼**.
[moneytoring.ai](https://www.moneytoring.ai/) 스타일의 뉴스 모니터링 + AI 분석 서비스를 구현하며, **트렌드 뉴스 탐색 → 주식 종목 분석 → 트레이딩** 으로의 확장을 고려한 설계.

### 1.2 미션
**"트렌드 뉴스와 종목 인사이트를, 정보 과부하 없이 빠르게"**

### 1.3 핵심 컨셉
| 영역 | 역할 | 설명 |
|------|------|------|
| **뉴스 소스** | 텔레그램 + 신문사/언론사 | 다양한 채널에서 원본 뉴스를 자동 수집 |
| **어드민 (큐레이션)** | 관리자 작업 공간 | 수집·AI 가공된 콘텐츠를 검토 → 편집 → 발행 |
| **뉴스 피드 (고객)** | 고객이 보는 화면 | 관리자가 발행한 정제된 뉴스만 표시 |

> 💡 **핵심 원칙**: 고객은 "발행된(PUBLISHED)" 콘텐츠만 볼 수 있다. 어드민에서 수집 → AI 처리 → 검토 → 발행 워크플로우를 거쳐야 뉴스 피드에 노출된다.

### 1.4 로드맵
- **v1.0**: 텔레그램 금융 채널 스크래핑 + AI 요약 뉴스 피드 (MVP)
- **v1.5**: 신문사/언론사 뉴스 수집 + 어드민 큐레이션 워크플로우
- **v2.0**: 종목별 뉴스 필터링 + 실시간 시장 데이터 대시보드 + 키워드 알림
- **v3.0**: 트레이딩 시그널 + 자동매매 연동 (향후 확장)

### 1.5 목표 (OKR)
| Objective | Key Result |
|-----------|------------|
| 정보 수집 자동화 | 텔레그램 + 신문사 소스에서 15분 이내 수집 완료 |
| 콘텐츠 큐레이션 효율 | 관리자 검토 → 발행까지 평균 5분 이내 |
| 사용자 편의성 | 평균 세션 시간 5분 이상 |
| 서비스 성장 | 6개월 내 DAU 500명 달성 |
| 콘텐츠 품질 | 요약 정확도 사용자 평가 4.0/5.0 이상 |
| 종목 인사이트 | 주요 종목 커버리지 KOSPI 200 중 상위 50개 이상 |

---

## 2. 문제 정의 (Problem Statement)

### 2.1 현재 문제점
1. **정보 과부하**: 텔레그램 채널 + 신문사/언론사 뉴스가 수십~수백 개에 달해 직접 모니터링 불가능
2. **중요도 판단 어려움**: 소스마다 메시지 양과 품질이 천차만별
3. **시간 낭비**: 관련 없는 긴 기사를 읽는 데 시간 소모
4. **분산된 정보**: 텔레그램, 각 신문사 앱, 포털 등에 정보가 흩어져 있어 통합 뷰 없음
5. **종목별 뉴스 추적 어려움**: 관심 종목과 관련된 뉴스를 한눈에 보기 어려움
6. **날것의 정보**: 수집된 뉴스가 검증/정제 없이 바로 노출되면 품질 이슈 발생

### 2.2 시장 기회
- 텔레그램 월간 활성 사용자: 9억 명 이상 (2025년 기준)
- 한국 텔레그램 주요 사용 채널: 암호화폐, 주식, 뉴스, 스타트업
- 뉴스 큐레이션 앱 시장: 연간 20% 이상 성장
- **주식 투자 정보 시장**: 개인 투자자 급증 (2025년 활성 투자자 1,400만 명+)
- **종목별 뉴스 큐레이션**: 기존 서비스 대비 차별화된 투자 의사결정 지원

### 2.3 사용자 흐름 개요

```
[고객 관점]
트렌드 뉴스 탐색 → 관심 종목 뉴스 필터 → 투자 의사결정 → (추후) 트레이딩

[관리자 관점]
뉴스 수집 (자동) → AI 요약 (자동) → 검토/편집 (수동) → 발행 (수동) → 뉴스 피드 노출
```

---

## 3. 사용자 페르소나 (User Personas)

### 👤 Persona A: 개인 투자자 김현수 (35세, 직장인) — 고객
- **배경**: 주식 10종목 이상 보유, 텔레그램 채널 + 경제 신문 구독
- **니즈**: 보유 종목 관련 뉴스를 빠르게 파악하여 투자 결정에 활용
- **페인 포인트**: 신문사마다 앱 다르고, 텔레그램 알림 너무 많음. 한 곳에서 보고 싶음
- **목표**: 하루 10분 이내로 주요 투자 뉴스 + 보유 종목 관련 뉴스 파악
- **사용 시나리오**: 출근길에 TeleNews 뉴스 피드 확인 → 삼성전자 필터링 → 관련 뉴스 3건 확인

### 👤 Persona B: 트렌드 팔로워 이지영 (28세, 마케터) — 고객
- **배경**: 업계 동향과 시장 트렌드를 팔로우
- **니즈**: 정제된 트렌드 뉴스를 요약된 형태로 빠르게 훑어보기
- **페인 포인트**: 뉴스가 너무 많고, 신뢰할 수 있는 정보를 가려내기 어려움
- **목표**: 아침 출근 전 5분 만에 오늘의 트렌드 파악
- **사용 시나리오**: TeleNews 뉴스 피드에서 카테고리별 주요 뉴스 확인 → 관심 뉴스 원문 링크 클릭

### 👤 Persona C: 콘텐츠 운영자 박민준 (32세, 서비스 관리자) — 어드민
- **배경**: TeleNews 운영팀, 콘텐츠 큐레이션 담당
- **니즈**: 다양한 소스에서 수집된 뉴스를 빠르게 검토하고 발행
- **페인 포인트**: 소스별로 품질이 다르고, 중복/스팸 콘텐츠 필터링이 번거로움
- **목표**: 수집된 뉴스 중 가치 있는 콘텐츠를 30분 이내에 발행
- **사용 시나리오**: 어드민 대시보드 접속 → "검토 대기" 목록 확인 → AI 요약 검토 → 편집 → 발행

---

## 4. 핵심 기능 (Core Features)

### 4.1 뉴스 수집 영역

#### F-001: 텔레그램 채널 스크래핑
- **우선순위**: P0 (MVP 필수)
- **설명**: 관리자가 등록한 텔레그램 채널/그룹의 메시지를 주기적으로 수집
- **소스 타입**: `TELEGRAM`
- **기술**: Telegram Bot API → Phase 2에서 MTProto 추가
- **수집 주기**: 5분 간격 (채널별 설정 가능)
- **수집 데이터**: 텍스트, 링크, 미디어 캡션
- **중복 처리**: Redis로 메시지 ID 기반 중복 제거
- **수락 기준**:
  - [ ] 등록된 채널의 신규 메시지 5분 이내 수집
  - [ ] 중복 메시지 수집 없음
  - [ ] 채널 접근 불가 시 에러 로그 기록

#### F-008: 신문사/언론사 뉴스 수집 ⭐ NEW
- **우선순위**: P0 (v1.5 필수)
- **설명**: 주요 신문사/언론사의 뉴스를 RSS 피드 또는 공개 API를 통해 자동 수집
- **소스 타입**: `NEWS_OUTLET`
- **수집 방식**:
  - **RSS/Atom 피드**: 대부분의 신문사 지원 (1차 구현)
  - **웹 스크래핑**: RSS 미지원 신문사 대상 (2차 구현)
  - **공식 API**: 뉴스 API 제공 언론사 대상 (가능 시)
- **대상 신문사 (초기)**:
  | 신문사 | 수집 방식 | 카테고리 |
  |--------|-----------|----------|
  | 한국경제 | RSS | 경제, 증권 |
  | 매일경제 | RSS | 경제, 증권 |
  | 조선비즈 | RSS | 경제, 산업 |
  | 이데일리 | RSS | 경제, 증권 |
  | 블룸버그 코리아 | RSS | 글로벌, 경제 |
  | 로이터 코리아 | RSS | 글로벌 |
  | 서울경제 | RSS | 경제, 부동산 |
  | TheBlock / CoinDesk | RSS | 암호화폐 |
- **수집 주기**: 10분 간격 (소스별 설정 가능)
- **수집 데이터**: 제목, 본문 (또는 요약), 원문 URL, 발행일, 작성자, 썸네일
- **중복 처리**: 원문 URL 해싱 기반 중복 제거
- **수락 기준**:
  - [ ] 등록된 신문사의 신규 기사 15분 이내 수집
  - [ ] 원문 링크 보존 (저작권 존중)
  - [ ] RSS 파싱 실패 시 에러 로그 기록 + 재시도
  - [ ] 소스별 수집 건수 통계 제공

### 4.2 AI 처리 영역

#### F-002: AI 자동 요약
- **우선순위**: P0 (MVP 필수)
- **설명**: 수집된 메시지/기사를 AI로 요약하여 핵심 내용 추출
- **AI 모델**: OpenAI GPT-4o-mini (비용 효율)
- **요약 스펙**:
  - 3~5문장 한국어 요약
  - 핵심 키워드 3~7개 추출
  - 카테고리 자동 분류 (경제, 증권, IT, 정치, 암호화폐, 부동산, 글로벌, 스타트업, 기타)
  - 중요도 점수 0.0~1.0 산정
  - **관련 종목 자동 태깅** (종목명/종목코드 추출) ⭐ NEW
  - 감성 분석 (긍정/부정/중립) ⭐ NEW
- **수락 기준**:
  - [ ] 원본 메시지 수집 후 5분 이내 요약 완료
  - [ ] 요약 품질 사용자 평가 4.0/5.0 이상
  - [ ] OpenAI API 장애 시 재시도 로직 (3회, 지수 백오프)
  - [ ] 종목 태깅 정확도 80% 이상

### 4.3 어드민 큐레이션 영역 ⭐ NEW

#### F-009: 어드민 콘텐츠 큐레이션 워크플로우 ⭐ NEW
- **우선순위**: P0 (v1.5 필수)
- **설명**: 수집·AI 처리된 콘텐츠를 관리자가 검토하고, 편집한 뒤 발행하는 워크플로우
- **콘텐츠 상태 흐름**:

```
수집 (COLLECTED) → AI 처리 (SUMMARIZED) → 검토 대기 (REVIEW_PENDING)
     → 검토 중 (IN_REVIEW) → 발행 (PUBLISHED) / 반려 (REJECTED) / 보류 (ON_HOLD)
```

- **어드민 대시보드 기능**:
  - **콘텐츠 큐 (Queue)**: 검토 대기 중인 아티클 목록 (소스별/카테고리별 필터)
  - **소스 구분 표시**: 텔레그램 / 신문사 소스를 시각적으로 구분 (아이콘, 뱃지)
  - **미리보기**: AI 요약 + 원본 비교 화면
  - **편집 기능**: 제목, 요약, 카테고리, 키워드, 종목 태그 수정
  - **발행 버튼**: 검토 완료 후 "발행" 클릭 → 뉴스 피드에 즉시 반영
  - **일괄 발행**: 여러 아티클 선택 후 일괄 발행
  - **반려 처리**: 품질 미달/중복 콘텐츠 반려 (사유 기록)
  - **통계 대시보드**: 일별 수집/발행/반려 건수, 소스별 기여도, 평균 처리 시간
- **수락 기준**:
  - [ ] 검토 대기 → 발행까지 3클릭 이내
  - [ ] 소스 타입(텔레그램/신문사)별 필터링 가능
  - [ ] 발행 즉시 뉴스 피드에 반영 (캐시 무효화)
  - [ ] 관리자 발행 이력 로깅

#### F-004: 소스 관리 (관리자)
- **우선순위**: P1
- **설명**: 관리자가 뉴스 수집 소스(텔레그램 채널, 신문사)를 통합 관리
- **기능 목록**:
  - 텔레그램 채널 URL로 추가 (소스 타입: `TELEGRAM`)
  - **신문사 RSS/API URL로 추가** (소스 타입: `NEWS_OUTLET`) ⭐ NEW
  - 소스별 수집 주기 설정
  - 소스 활성/비활성 전환
  - **소스별 수집 통계** (수집 건수, 발행률, 오류율) ⭐ NEW
  - **소스 신뢰도 점수** (발행률 기반 자동 계산) ⭐ NEW
- **수락 기준**:
  - [ ] 소스 추가 후 15분 이내 첫 수집 시작
  - [ ] 비활성 소스는 수집 자동 중단

### 4.4 고객 화면 영역

#### F-003: 뉴스 피드 (고객용)
- **우선순위**: P0 (MVP 필수)
- **설명**: **관리자가 발행한** 뉴스를 시간순으로 정렬하여 카드 형태로 표시
- **핵심 원칙**: `status = 'PUBLISHED'`인 아티클만 노출
- **기능 목록**:
  - 무한 스크롤 페이지네이션 (20개씩)
  - 카테고리 필터링 탭
  - 중요도 기준 정렬
  - **소스 구분 표시** (텔레그램 뱃지 / 신문사 로고) ⭐ NEW
  - 원본 소스 표시 및 원문 링크
  - 북마크 저장
  - **관련 종목 태그 표시** ⭐ NEW
- **수락 기준**:
  - [ ] 페이지 로드 시간 2초 이내
  - [ ] 모바일 반응형 디자인
  - [ ] 발행되지 않은(DRAFT, SUMMARIZED 등) 아티클은 절대 노출되지 않음

#### F-005: 키워드 검색
- **우선순위**: P1
- **설명**: 키워드로 뉴스 아티클 검색
- **기술**: MySQL Full-Text Search → 향후 Elasticsearch 검토
- **기능**:
  - 제목/요약/키워드 통합 검색
  - 날짜 범위 필터
  - 카테고리 필터 조합
  - **소스 타입 필터** (텔레그램 / 신문사 / 전체) ⭐ NEW
  - **종목명 검색** ⭐ NEW
- **수락 기준**:
  - [ ] 검색 결과 응답 시간 500ms 이내
  - [ ] 한국어 검색 지원

#### F-006: 카테고리 분류 뷰
- **우선순위**: P1
- **설명**: 카테고리별 뉴스 탭 및 맞춤형 피드
- **카테고리**: 경제, 증권, IT/기술, 정치, 암호화폐, 부동산, 글로벌, 스타트업, 기타

#### F-010: 종목별 뉴스 필터링 ⭐ NEW
- **우선순위**: P1 (v2.0)
- **설명**: 주식 종목 코드/종목명으로 관련 뉴스를 필터링하여 보여주는 기능
- **목적**: 고객이 관심 종목의 뉴스를 한눈에 파악하여 투자 의사결정 지원
- **기능 목록**:
  - **종목 검색**: 종목명 또는 종목코드(예: 005930, 삼성전자)로 관련 뉴스 필터링
  - **종목 관심 등록**: 자주 보는 종목을 "관심 종목"으로 등록 → 맞춤 피드
  - **종목 뉴스 타임라인**: 특정 종목 관련 뉴스를 시간순으로 보여주는 전용 뷰
  - **종목 감성 트렌드**: 해당 종목 관련 뉴스의 긍정/부정 감성 추이 그래프
  - **연관 종목 추천**: 뉴스에서 함께 언급된 종목 표시
- **데이터 소스**: AI 요약 시 자동 태깅된 종목 정보 + 관리자 수동 태깅
- **수락 기준**:
  - [ ] 종목명/코드 검색 응답 시간 500ms 이내
  - [ ] KOSPI 200 종목 기본 지원
  - [ ] 종목-뉴스 연결 정확도 80% 이상

#### F-007: 알림 기능
- **우선순위**: P2
- **설명**: 특정 키워드 또는 관심 종목 뉴스 발행 시 웹 푸시 알림
- **기술**: Web Push API (VAPID)
- **알림 트리거**: ⭐ UPDATED
  - 키워드 매칭 시
  - **관심 종목 관련 뉴스 발행 시** ⭐ NEW
  - **중요도 0.8 이상 뉴스 발행 시** ⭐ NEW

---

## 5. 비기능 요구사항 (Non-Functional Requirements)

| 항목 | 목표 | 측정 방법 |
|------|------|-----------|
| API 응답 시간 | p95 < 200ms | Prometheus 모니터링 |
| 스크래핑 → 뉴스화 지연 | 10분 이내 | Kafka 처리 시간 측정 |
| 서비스 가용성 | 99.9% uptime | CloudWatch |
| 동시 사용자 | 1,000명 이상 | 부하 테스트 (k6) |
| 데이터 보존 | 12개월 이상 | S3 아카이빙 |
| 보안 | OWASP Top 10 준수 | 보안 감사 |

---

## 6. 기술 아키텍처

### 6.1 시스템 구성도

```
[뉴스 소스]
 ├── [Telegram 채널/그룹] ─── Bot API / MTProto
 └── [신문사/언론사] ──────── RSS / 웹 스크래핑 / API     ⭐ NEW
        │
        ▼
[Scraper Service - Spring Boot + Kotlin Coroutines]
 ├── Telegram Scraper Adapter
 └── News Outlet Scraper Adapter (RSS Parser)            ⭐ NEW
        │ Kafka Topic: raw-messages
        ▼
[AI Summarizer - OpenAI GPT-4o-mini]
 ├── 요약 생성
 ├── 카테고리 분류
 ├── 종목 자동 태깅                                       ⭐ NEW
 └── 감성 분석                                            ⭐ NEW
        │ Kafka Topic: articles
        ▼
[Article Storage → MySQL + Redis Cache]
 └── 상태: COLLECTED → SUMMARIZED → REVIEW_PENDING        ⭐ NEW
        │
        ▼
[REST API - Spring Boot 3.4.3]
 ├── 공개 API (뉴스 피드 - PUBLISHED만 노출)
 └── 어드민 API (큐레이션 워크플로우)                       ⭐ NEW
        │ HTTPS / JWT 인증
        ▼
 ├── [고객 화면: Next.js Frontend - 뉴스 피드]
 └── [어드민 화면: Next.js Frontend - 큐레이션 대시보드]    ⭐ NEW
```

### 6.2 데이터베이스 스키마

#### `news_sources` 테이블 ⭐ NEW (기존 `channels` 확장)
```sql
CREATE TABLE news_sources (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_type          ENUM('TELEGRAM', 'NEWS_OUTLET') NOT NULL COMMENT '소스 타입',
    name                 VARCHAR(255) NOT NULL COMMENT '소스명 (채널명 / 신문사명)',
    -- 텔레그램 전용 필드
    telegram_id          VARCHAR(100) UNIQUE COMMENT '텔레그램 채널 ID',
    telegram_username    VARCHAR(100) COMMENT '@username',
    -- 신문사 전용 필드
    rss_url              VARCHAR(500) COMMENT 'RSS 피드 URL',
    website_url          VARCHAR(500) COMMENT '신문사 웹사이트 URL',
    logo_url             VARCHAR(500) COMMENT '소스 로고 이미지 URL',
    -- 공통 필드
    description          TEXT,
    status               ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    scrape_interval_seconds INT NOT NULL DEFAULT 300 COMMENT '수집 주기 (초)',
    reliability_score    DECIMAL(3,2) DEFAULT 0.00 COMMENT '신뢰도 점수 (발행률 기반)',
    last_scraped_at      DATETIME,
    created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_source_type (source_type),
    INDEX idx_status (status),
    INDEX idx_last_scraped_at (last_scraped_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `raw_messages` 테이블
```sql
CREATE TABLE raw_messages (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_id           BIGINT NOT NULL COMMENT 'news_sources FK',
    source_type         ENUM('TELEGRAM', 'NEWS_OUTLET') NOT NULL COMMENT '소스 타입 (비정규화)',
    -- 텔레그램 전용
    telegram_message_id BIGINT COMMENT '텔레그램 메시지 ID',
    -- 신문사 전용
    original_url        VARCHAR(500) COMMENT '원문 URL',
    original_title      VARCHAR(500) COMMENT '원문 제목',
    author              VARCHAR(200) COMMENT '기자/작성자',
    thumbnail_url       VARCHAR(500) COMMENT '썸네일 이미지 URL',
    -- 공통
    content             LONGTEXT NOT NULL COMMENT '원본 내용',
    media_url           VARCHAR(500),
    sent_at             DATETIME NOT NULL COMMENT '원본 발행/발송 시간',
    processed           BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'AI 처리 여부',
    content_hash        VARCHAR(64) COMMENT '중복 제거용 해시',
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (source_id) REFERENCES news_sources(id),
    UNIQUE KEY uk_source_message (source_id, telegram_message_id),
    UNIQUE KEY uk_content_hash (content_hash),
    INDEX idx_source_type (source_type),
    INDEX idx_processed (processed),
    INDEX idx_sent_at (sent_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `articles` 테이블
```sql
CREATE TABLE articles (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    raw_message_id   BIGINT NOT NULL UNIQUE,
    source_id        BIGINT NOT NULL,
    source_type      ENUM('TELEGRAM', 'NEWS_OUTLET') NOT NULL COMMENT '소스 타입 (비정규화)',
    title            VARCHAR(500) NOT NULL COMMENT 'AI 생성 제목',
    summary          TEXT NOT NULL COMMENT 'AI 요약',
    original_content LONGTEXT NOT NULL COMMENT '원본 콘텐츠',
    original_url     VARCHAR(500) COMMENT '원문 URL (신문사)',
    keywords         JSON COMMENT '핵심 키워드 배열',
    category         VARCHAR(50) NOT NULL DEFAULT 'OTHERS',
    importance_score DECIMAL(3,2) NOT NULL DEFAULT 0.00 COMMENT '중요도 0~1',
    sentiment        ENUM('POSITIVE', 'NEGATIVE', 'NEUTRAL') NOT NULL DEFAULT 'NEUTRAL' COMMENT '감성 분석',
    -- ⭐ 상태 흐름 확장
    status           ENUM('COLLECTED', 'SUMMARIZED', 'REVIEW_PENDING', 'IN_REVIEW', 'PUBLISHED', 'REJECTED', 'ON_HOLD')
                     NOT NULL DEFAULT 'COLLECTED',
    -- ⭐ 큐레이션 관련 필드
    reviewed_by      VARCHAR(100) COMMENT '검토자 (관리자 username)',
    reviewed_at      DATETIME COMMENT '검토 시각',
    reject_reason    TEXT COMMENT '반려 사유',
    published_at     DATETIME,
    created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (raw_message_id) REFERENCES raw_messages(id),
    FOREIGN KEY (source_id) REFERENCES news_sources(id),
    INDEX idx_status (status),
    INDEX idx_source_type (source_type),
    INDEX idx_category (category),
    INDEX idx_published_at (published_at),
    INDEX idx_importance_score (importance_score),
    FULLTEXT INDEX ft_title_summary (title, summary)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `article_stock_tags` 테이블 ⭐ NEW
```sql
CREATE TABLE article_stock_tags (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id    BIGINT NOT NULL,
    stock_code    VARCHAR(20) NOT NULL COMMENT '종목코드 (예: 005930)',
    stock_name    VARCHAR(100) NOT NULL COMMENT '종목명 (예: 삼성전자)',
    market        ENUM('KOSPI', 'KOSDAQ', 'NASDAQ', 'NYSE', 'OTHER') NOT NULL DEFAULT 'KOSPI',
    tagged_by     ENUM('AI', 'ADMIN') NOT NULL DEFAULT 'AI' COMMENT '태깅 주체',
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    INDEX idx_stock_code (stock_code),
    INDEX idx_stock_name (stock_name),
    INDEX idx_article_id (article_id),
    UNIQUE KEY uk_article_stock (article_id, stock_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `stocks` 테이블 ⭐ NEW (종목 마스터 데이터)
```sql
CREATE TABLE stocks (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code    VARCHAR(20) NOT NULL UNIQUE COMMENT '종목코드',
    stock_name    VARCHAR(100) NOT NULL COMMENT '종목명',
    market        ENUM('KOSPI', 'KOSDAQ', 'NASDAQ', 'NYSE', 'OTHER') NOT NULL,
    sector        VARCHAR(100) COMMENT '섹터/업종',
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_stock_name (stock_name),
    INDEX idx_market (market)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `users` 테이블 (Phase 2)
```sql
CREATE TABLE users (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    email        VARCHAR(255) NOT NULL UNIQUE,
    password     VARCHAR(255) COMMENT '해시된 비밀번호',
    nickname     VARCHAR(50) NOT NULL,
    role         ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER',
    is_active    BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `user_watchlist` 테이블 ⭐ NEW (관심 종목, Phase 2)
```sql
CREATE TABLE user_watchlist (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT NOT NULL,
    stock_code   VARCHAR(20) NOT NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_stock (user_id, stock_code),
    INDEX idx_stock_code (stock_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 6.3 Kafka 토픽 정의

| 토픽명 | 파티션 | 보존 기간 | 설명 |
|--------|--------|-----------|------|
| `raw-messages` | 3 | 7일 | 원본 메시지 (텔레그램 + 신문사 통합) |
| `articles` | 3 | 7일 | AI 처리 완료 아티클 |
| `article-published` | 3 | 7일 | 관리자 발행 이벤트 ⭐ NEW |
| `notification-events` | 1 | 1일 | 푸시 알림 이벤트 (Phase 2) |

---

## 7. API 명세 (주요 엔드포인트)

### 7.1 공개 API (고객용 — 인증 불필요)

```
# 뉴스 피드 (PUBLISHED 아티클만)
GET  /api/v1/articles
     Query: page, size, category, sourceType, sortBy (publishedAt|importanceScore)
     Response: PaginatedResponse<ArticleResponse>

GET  /api/v1/articles/{id}
     Response: ApiResponse<ArticleDetailResponse>

POST /api/v1/articles/search
     Body: { keyword, category, sourceType, dateFrom, dateTo, page, size }
     Response: PaginatedResponse<ArticleResponse>

# 종목별 뉴스 (v2.0)
GET  /api/v1/stocks/{stockCode}/articles
     Query: page, size
     Response: PaginatedResponse<ArticleResponse>

GET  /api/v1/stocks/search
     Query: q (종목명/코드 검색)
     Response: List<StockResponse>
```

### 7.2 어드민 API (관리자용 — JWT 인증 필요) ⭐ NEW

```
# 소스 관리 (텔레그램 + 신문사 통합)
GET    /api/v1/admin/sources
       Query: sourceType (TELEGRAM|NEWS_OUTLET), status
       Response: List<SourceResponse>

POST   /api/v1/admin/sources
       Body: { sourceType, name, telegramUrl?, rssUrl?, websiteUrl?, scrapeInterval }
       Response: ApiResponse<SourceResponse>

PUT    /api/v1/admin/sources/{id}
       Body: { name, scrapeInterval, description }
       Response: ApiResponse<SourceResponse>

DELETE /api/v1/admin/sources/{id}
       Response: ApiResponse<Void>

PATCH  /api/v1/admin/sources/{id}/status
       Body: { status: "ACTIVE" | "INACTIVE" }
       Response: ApiResponse<SourceResponse>

# 콘텐츠 큐레이션 워크플로우
GET    /api/v1/admin/articles
       Query: status (REVIEW_PENDING|IN_REVIEW|PUBLISHED|REJECTED), sourceType, category, page, size
       Response: PaginatedResponse<AdminArticleResponse>

GET    /api/v1/admin/articles/{id}
       Response: ApiResponse<AdminArticleDetailResponse>

PUT    /api/v1/admin/articles/{id}
       Body: { title?, summary?, category?, keywords?, stockTags? }
       Response: ApiResponse<AdminArticleResponse>

# 발행/반려/보류
PATCH  /api/v1/admin/articles/{id}/publish
       Response: ApiResponse<AdminArticleResponse>

PATCH  /api/v1/admin/articles/{id}/reject
       Body: { reason }
       Response: ApiResponse<AdminArticleResponse>

PATCH  /api/v1/admin/articles/{id}/hold
       Response: ApiResponse<AdminArticleResponse>

# 일괄 발행
POST   /api/v1/admin/articles/batch-publish
       Body: { articleIds: [1, 2, 3] }
       Response: ApiResponse<BatchResult>

# 통계
GET    /api/v1/admin/stats/overview
       Response: ApiResponse<DashboardStatsResponse>

GET    /api/v1/admin/stats/sources
       Query: dateFrom, dateTo
       Response: List<SourceStatsResponse>
```

### 7.3 인증 API

```
POST /api/v1/auth/login
     Body: { username, password }
     Response: ApiResponse<LoginResponse>

POST /api/v1/auth/refresh
     Body: { refreshToken }
     Response: ApiResponse<LoginResponse>
```

---

## 8. AWS 인프라 계획

```
AWS ap-northeast-2 (서울 리전)

VPC
├── Public Subnet
│   ├── ALB (Application Load Balancer)
│   └── NAT Gateway
├── Private Subnet (애플리케이션)
│   ├── ECS Fargate
│   │   ├── backend-service (Spring Boot, 2 tasks)
│   │   └── frontend-service (Next.js, 2 tasks)
│   └── MSK (Kafka 3.9.0)
└── Private Subnet (데이터)
    ├── RDS MySQL 8.4 (Multi-AZ)
    └── ElastiCache Redis 7.4

CloudFront → ALB → ECS
ECR → ECS (Docker 이미지)
Secrets Manager → ECS (환경 변수)
CloudWatch → Prometheus + Grafana
```

---

## 9. 마일스톤 및 일정

| Phase | 작업 | 기간 | 담당 | 버전 |
|-------|------|------|------|------|
| **Phase 0** | 프로젝트 셋업, MDC 규칙, PRD | 1주 | All | - |
| **Phase 1** | 백엔드 도메인/JPA/DB 설계 | 1주 | Backend | v1.0 |
| **Phase 2** | 텔레그램 스크래퍼 구현 | 2주 | Backend | v1.0 |
| **Phase 3** | AI 요약 서비스 + Kafka | 1주 | Backend | v1.0 |
| **Phase 4** | REST API + Spring Security | 1주 | Backend | v1.0 |
| **Phase 5** | 프론트엔드 UI 구현 (뉴스 피드) | 3주 | Frontend | v1.0 |
| **Phase 6** | 테스트 + 버그 수정 (MVP) | 1주 | All | v1.0 |
| **Phase 7** | AWS 배포 + 모니터링 | 1주 | DevOps | v1.0 |
| **Phase 8** | 신문사 RSS 수집 어댑터 개발 ⭐ | 2주 | Backend | v1.5 |
| **Phase 9** | 어드민 큐레이션 워크플로우 ⭐ | 2주 | Full-Stack | v1.5 |
| **Phase 10** | 종목 태깅 + 필터링 ⭐ | 2주 | Full-Stack | v2.0 |
| **Phase 11** | 종목별 대시보드 + 관심 종목 ⭐ | 2주 | Full-Stack | v2.0 |

**v1.0 MVP 목표**: 2026년 5월 말 (11주)  
**v1.5 목표**: 2026년 6월 말 (+4주)  
**v2.0 목표**: 2026년 7월 말 (+4주)

---

## 10. 성공 지표 (KPI)

| KPI | 목표 | 측정 주기 |
|-----|------|-----------|
| DAU (일간 활성 사용자) | 500명 이상 (6개월 내) | 일간 |
| 뉴스 요약 정확도 | 사용자 평가 4.0/5.0 이상 | 월간 |
| 스크래핑 → 뉴스화 지연 | 10분 이하 | 실시간 |
| API 응답 시간 (p95) | 200ms 이하 | 실시간 |
| 시스템 에러율 | 0.1% 이하 | 일간 |
| 사용자 리텐션 (7일) | 30% 이상 | 주간 |

---

## 11. 리스크 및 대응 방안

| 리스크 | 발생 확률 | 영향도 | 대응 방안 |
|--------|-----------|--------|-----------|
| Telegram API 정책 변경 | 중 | 높음 | 다중 수집 방식 유지 (Bot API + MTProto) |
| OpenAI API 비용 초과 | 중 | 중간 | 요청 제한 + 오픈소스 모델 대안 준비 |
| AI 요약 품질 불만족 | 중 | 높음 | A/B 테스트로 프롬프트 최적화 |
| AWS 비용 초과 | 낮음 | 중간 | 비용 알림 설정, 리소스 자동 스케일링 |
| MySQL 성능 병목 | 낮음 | 높음 | Redis 캐싱, 인덱스 최적화, 읽기 전용 레플리카 |
| **신문사 RSS 중단/변경** ⭐ | 중 | 중간 | 다중 수집 방식, RSS 장애 모니터링 + 자동 알림 |
| **저작권 이슈 (신문사 콘텐츠)** ⭐ | 중 | 높음 | 원문 링크 유지, 요약만 표시, 공정이용 범위 준수, 필요시 제휴 |
| **종목 태깅 오류** ⭐ | 중 | 중간 | 관리자 수동 검수 워크플로우 + AI 프롬프트 개선 |
| **큐레이션 병목 (인력)** ⭐ | 높음 | 중간 | 자동 발행 규칙(높은 신뢰도 소스 + 높은 중요도) 도입 |

---

## 12. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|-----------|--------|
| v1.0.0 | 2026-03-13 | 최초 작성 | Product Team |
| v1.2.0 | 2026-03-13 | 신문사/언론사 뉴스 수집 기능 추가 (F-008), 어드민 큐레이션 워크플로우 추가 (F-009), 종목별 뉴스 필터링 추가 (F-010), 비전/로드맵 업데이트, DB 스키마 확장 (news_sources, article_stock_tags, stocks, user_watchlist), API 명세 확장 (어드민 API, 종목 API), 시스템 아키텍처 확장, 페르소나 업데이트, 마일스톤 v1.5/v2.0 추가 | Product Team |
