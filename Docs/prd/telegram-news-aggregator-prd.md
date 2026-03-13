# 📋 PRD: Telegram News Aggregator (TeleNews)

**버전**: v1.1.0  
**작성일**: 2026-03-13  
**작성자**: Product Team  
**상태**: 개발 진행(In Progress)  
**레퍼런스**: [moneytoring.ai](https://www.moneytoring.ai/)  
**검토 예정일**: 2026-03-20

---

## 1. 제품 개요 (Product Overview)

### 1.1 비전
텔레그램의 다양한 채널과 그룹에서 실시간으로 금융/경제 정보를 수집하고, AI가 자동으로 요약·분석하여 사용자에게 **큐레이션된 금융 뉴스 인사이트**를 제공하는 플랫폼.
[moneytoring.ai](https://www.moneytoring.ai/) 스타일의 금융 뉴스 모니터링 + AI 분석 서비스를 구현하며, **추후 트레이딩 기능 확장**을 고려한 설계.

### 1.2 미션
**"정보 과부하(Information Overload) 없이, 금융 시장의 핵심만 빠르게"**

### 1.3 로드맵
- **v1.0**: 텔레그램 금융 채널 스크래핑 + AI 요약 뉴스 피드 (MVP)
- **v2.0**: 실시간 시장 데이터 대시보드 + 키워드 알림
- **v3.0**: 트레이딩 시그널 + 자동매매 연동 (향후 확장)

### 1.3 목표 (OKR)
| Objective | Key Result |
|-----------|------------|
| 정보 수집 자동화 | 등록 채널의 메시지 10분 이내 뉴스화 |
| 사용자 편의성 | 평균 세션 시간 5분 이상 |
| 서비스 성장 | 6개월 내 DAU 500명 달성 |
| 콘텐츠 품질 | 요약 정확도 사용자 평가 4.0/5.0 이상 |

---

## 2. 문제 정의 (Problem Statement)

### 2.1 현재 문제점
1. **정보 과부하**: 텔레그램 채널이 수십~수백 개에 달해 직접 모니터링 불가능
2. **중요도 판단 어려움**: 채널마다 메시지 양과 품질이 천차만별
3. **시간 낭비**: 관련 없는 긴 메시지를 읽는 데 시간 소모
4. **분산된 정보**: 여러 앱/채널에 정보가 흩어져 있어 통합 뷰 없음

### 2.2 시장 기회
- 텔레그램 월간 활성 사용자: 9억 명 이상 (2025년 기준)
- 한국 텔레그램 주요 사용 채널: 암호화폐, 주식, 뉴스, 스타트업
- 뉴스 큐레이션 앱 시장: 연간 20% 이상 성장

---

## 3. 사용자 페르소나 (User Personas)

### 👤 Persona A: 투자자 김현수 (35세, 직장인)
- **배경**: 암호화폐/주식 관련 텔레그램 채널 20개+ 구독
- **니즈**: 중요 뉴스를 빠르게 파악하여 투자 결정에 활용
- **페인 포인트**: 긴 메시지를 읽을 시간이 없음, 채널마다 알림이 너무 많음
- **목표**: 하루 10분 이내로 주요 투자 뉴스 파악

### 👤 Persona B: 스타트업 대표 이지영 (40세, CEO)
- **배경**: 업계 동향 파악을 위해 여러 채널 모니터링
- **니즈**: 요약된 형태로 매일 브리핑 받기
- **페인 포인트**: 중요한 내용과 광고성 내용 구분이 어려움
- **목표**: 아침 출근 전 10분 만에 업계 트렌드 파악

### 👤 Persona C: 미디어 리서처 박민준 (28세, 연구원)
- **배경**: 특정 키워드 관련 텔레그램 채널 추적
- **니즈**: 키워드 기반 알림 및 아카이브 기능
- **페인 포인트**: 과거 메시지 검색이 어려움
- **목표**: 특정 주제 관련 정보를 체계적으로 수집

---

## 4. 핵심 기능 (Core Features)

### F-001: 텔레그램 채널 스크래핑
- **우선순위**: P0 (MVP 필수)
- **설명**: 관리자가 등록한 텔레그램 채널/그룹의 메시지를 주기적으로 수집
- **기술**: Telegram Bot API → Phase 2에서 MTProto 추가
- **수집 주기**: 5분 간격 (채널별 설정 가능)
- **수집 데이터**: 텍스트, 링크, 미디어 캡션
- **중복 처리**: Redis로 메시지 ID 기반 중복 제거
- **수락 기준**:
  - [ ] 등록된 채널의 신규 메시지 5분 이내 수집
  - [ ] 중복 메시지 수집 없음
  - [ ] 채널 접근 불가 시 에러 로그 기록

### F-002: AI 자동 요약
- **우선순위**: P0 (MVP 필수)
- **설명**: 수집된 메시지를 AI로 요약하여 핵심 내용 추출
- **AI 모델**: OpenAI GPT-4o-mini (비용 효율)
- **요약 스펙**:
  - 3~5문장 한국어 요약
  - 핵심 키워드 3~7개 추출
  - 카테고리 자동 분류 (경제, IT, 정치, 암호화폐, 스타트업, 기타)
  - 중요도 점수 0.0~1.0 산정
- **수락 기준**:
  - [ ] 원본 메시지 수집 후 5분 이내 요약 완료
  - [ ] 요약 품질 사용자 평가 4.0/5.0 이상
  - [ ] OpenAI API 장애 시 재시도 로직 (3회, 지수 백오프)

### F-003: 뉴스 피드
- **우선순위**: P0 (MVP 필수)
- **설명**: 요약된 뉴스를 시간순으로 정렬하여 카드 형태로 표시
- **기능 목록**:
  - 무한 스크롤 페이지네이션 (20개씩)
  - 카테고리 필터링 탭
  - 중요도 기준 정렬
  - 원본 채널 표시 및 링크
  - 북마크 저장
- **수락 기준**:
  - [ ] 페이지 로드 시간 2초 이내
  - [ ] 모바일 반응형 디자인
  - [ ] 10개 이상 카테고리 동시 표시

### F-004: 채널 관리 (관리자)
- **우선순위**: P1
- **설명**: 관리자가 스크래핑할 채널을 추가/삭제/관리
- **기능 목록**:
  - 텔레그램 채널 URL로 추가
  - 채널별 스크래핑 주기 설정
  - 채널 활성/비활성 전환
  - 채널별 수집 통계 확인
- **수락 기준**:
  - [ ] 채널 추가 후 5분 이내 첫 스크래핑 시작
  - [ ] 비활성 채널은 스크래핑 자동 중단

### F-005: 키워드 검색
- **우선순위**: P1
- **설명**: 키워드로 뉴스 아티클 검색
- **기술**: MySQL Full-Text Search → 향후 Elasticsearch 검토
- **기능**:
  - 제목/요약/키워드 통합 검색
  - 날짜 범위 필터
  - 카테고리 필터 조합
- **수락 기준**:
  - [ ] 검색 결과 응답 시간 500ms 이내
  - [ ] 한국어 검색 지원

### F-006: 카테고리 분류 뷰
- **우선순위**: P1
- **설명**: 카테고리별 뉴스 탭 및 맞춤형 피드
- **카테고리**: 경제, IT/기술, 정치, 암호화폐, 스타트업, 기타

### F-007: 알림 기능
- **우선순위**: P2
- **설명**: 특정 키워드 등장 시 웹 푸시 알림
- **기술**: Web Push API (VAPID)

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
[Telegram 채널/그룹]
        │ Bot API (Phase 1) / MTProto (Phase 2)
        ▼
[Scraper Service - Spring Boot + Kotlin Coroutines]
        │ Kafka Topic: raw-messages
        ▼
[AI Summarizer - OpenAI GPT-4o-mini]
        │ Kafka Topic: articles
        ▼
[Article Publisher → MySQL + Redis Cache]
        │
        ▼
[REST API - Spring Boot 3.4.3]
        │ HTTPS / JWT 인증
        ▼
[Next.js 15.2 Frontend - AWS CloudFront + ECS]
```

### 6.2 데이터베이스 스키마

#### `channels` 테이블
```sql
CREATE TABLE channels (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    telegram_id     VARCHAR(100) NOT NULL UNIQUE COMMENT '텔레그램 채널 ID',
    name            VARCHAR(255) NOT NULL COMMENT '채널명',
    username        VARCHAR(100) COMMENT '@username',
    description     TEXT,
    status          ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    scrape_interval INT NOT NULL DEFAULT 300 COMMENT '스크래핑 주기 (초)',
    last_scraped_at DATETIME,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_last_scraped_at (last_scraped_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `raw_messages` 테이블
```sql
CREATE TABLE raw_messages (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    channel_id          BIGINT NOT NULL,
    telegram_message_id BIGINT NOT NULL COMMENT '텔레그램 메시지 ID',
    content             TEXT NOT NULL COMMENT '원본 내용',
    media_url           VARCHAR(500),
    sent_at             DATETIME NOT NULL COMMENT '텔레그램 발송 시간',
    processed           BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'AI 처리 여부',
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_channel_message (channel_id, telegram_message_id),
    FOREIGN KEY (channel_id) REFERENCES channels(id),
    INDEX idx_processed (processed),
    INDEX idx_sent_at (sent_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### `articles` 테이블
```sql
CREATE TABLE articles (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    raw_message_id   BIGINT NOT NULL UNIQUE,
    channel_id       BIGINT NOT NULL,
    title            VARCHAR(500) NOT NULL COMMENT 'AI 생성 제목',
    summary          TEXT NOT NULL COMMENT 'AI 요약',
    keywords         JSON COMMENT '핵심 키워드 배열',
    category         VARCHAR(50) NOT NULL DEFAULT 'OTHERS',
    importance_score DECIMAL(3,2) NOT NULL DEFAULT 0.00 COMMENT '중요도 0~1',
    status           ENUM('DRAFT', 'SUMMARIZED', 'PUBLISHED') NOT NULL DEFAULT 'DRAFT',
    published_at     DATETIME,
    created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (raw_message_id) REFERENCES raw_messages(id),
    FOREIGN KEY (channel_id) REFERENCES channels(id),
    INDEX idx_status (status),
    INDEX idx_category (category),
    INDEX idx_published_at (published_at),
    INDEX idx_importance_score (importance_score),
    FULLTEXT INDEX ft_title_summary (title, summary)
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

### 6.3 Kafka 토픽 정의

| 토픽명 | 파티션 | 보존 기간 | 설명 |
|--------|--------|-----------|------|
| `raw-messages` | 3 | 7일 | 원본 텔레그램 메시지 |
| `articles` | 3 | 7일 | AI 처리 완료 아티클 |
| `notification-events` | 1 | 1일 | 푸시 알림 이벤트 (Phase 2) |

---

## 7. API 명세 (주요 엔드포인트)

### 뉴스 아티클 API

```
GET  /api/v1/articles
     Query: page, size, category, sortBy (publishedAt|importanceScore)
     Response: PaginatedResponse<ArticleResponse>

GET  /api/v1/articles/{id}
     Response: ApiResponse<ArticleDetailResponse>

POST /api/v1/articles/search
     Body: { keyword, category, dateFrom, dateTo, page, size }
     Response: PaginatedResponse<ArticleResponse>
```

### 채널 관리 API (관리자)

```
GET    /api/v1/channels
       Response: List<ChannelResponse>

POST   /api/v1/channels
       Body: { telegramUrl, name, scrapeInterval }
       Response: ApiResponse<ChannelResponse>

DELETE /api/v1/channels/{id}
       Response: ApiResponse<Void>

PATCH  /api/v1/channels/{id}/status
       Body: { status: "ACTIVE" | "INACTIVE" }
       Response: ApiResponse<ChannelResponse>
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

| Phase | 작업 | 기간 | 담당 |
|-------|------|------|------|
| **Phase 0** | 프로젝트 셋업, MDC 규칙, PRD | 1주 | All |
| **Phase 1** | 백엔드 도메인/JPA/DB 설계 | 1주 | Backend |
| **Phase 2** | 텔레그램 스크래퍼 구현 | 2주 | Backend |
| **Phase 3** | AI 요약 서비스 + Kafka | 1주 | Backend |
| **Phase 4** | REST API + Spring Security | 1주 | Backend |
| **Phase 5** | 프론트엔드 UI 구현 | 3주 | Frontend |
| **Phase 6** | 테스트 + 버그 수정 | 1주 | All |
| **Phase 7** | AWS 배포 + 모니터링 | 1주 | DevOps |

**총 예상 기간**: 11주  
**MVP 목표 날짜**: 2026년 5월 말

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

---

## 12. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|-----------|--------|
| v1.0.0 | 2026-03-13 | 최초 작성 | Product Team |
