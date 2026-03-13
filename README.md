# 📡 TeleNews — 텔레그램 금융 뉴스 AI 큐레이션 플랫폼

> 텔레그램 채널 + RSS 신문사 피드에서 뉴스를 자동 수집하고, AI가 요약·분류하여 금융 뉴스 피드로 제공합니다.

---

## 📸 주요 화면

### 뉴스 피드 (메인)

이미지 썸네일과 함께 카테고리별 뉴스를 한눈에 확인할 수 있습니다.

![뉴스 피드](Docs/screenshots/01-news-feed.png)

### 기사 상세 페이지

히어로 이미지, AI 요약, 원본 메시지, 원문 기사 링크를 제공합니다.

![기사 상세 - 상단](Docs/screenshots/02-article-detail.png)

![기사 상세 - 원본 콘텐츠](Docs/screenshots/03-article-detail-content.png)

### 관리자 대시보드

전체 채널 현황, 시스템 상태를 한눈에 파악할 수 있습니다.

![관리자 대시보드](Docs/screenshots/04-admin-dashboard.png)

### 소스 · 테마 관리

RSS 소스 등록/관리, 테마 분류, 소스-테마 매핑을 지원합니다.

![소스 · 테마 관리](Docs/screenshots/05-channel-management.png)

### 뉴스 큐레이션

AI가 수집·요약한 뉴스를 검토/발행/반려/보류 워크플로우로 관리합니다.

![뉴스 큐레이션](Docs/screenshots/06-news-curation.png)

---

## 🏗️ 기술 스택

| 영역 | 기술 |
|------|------|
| **Backend** | Spring Boot 3.4.3 · Kotlin 2.1.20 · Java 21 LTS |
| **Frontend** | Next.js 15.2 (App Router) · React 19 · TypeScript 5.8 |
| **Database** | MySQL 8.4.4 LTS |
| **AI** | OpenAI GPT-4o-mini |
| **상태관리** | Zustand 5.0 (클라이언트) · TanStack Query 5.70 (서버) |
| **UI** | Tailwind CSS 4.0 · shadcn/ui |
| **인증** | JWT (Spring Security 6.4) |
| **인프라** | Docker Compose · AWS (ECS, RDS, S3, CloudFront) |

## 🏛️ 아키텍처

```
┌─────────────────────────────────────────────────────┐
│                   Frontend (Next.js)                │
│   App Router · SSR · Zustand · TanStack Query       │
└─────────────────────┬───────────────────────────────┘
                      │ REST API (JSON)
┌─────────────────────▼───────────────────────────────┐
│                 Backend (Spring Boot)               │
│                                                     │
│  ┌──────────────────────────────────────────────┐   │
│  │ Presentation    Controllers · Security · CORS│   │
│  ├──────────────────────────────────────────────┤   │
│  │ Application     UseCases · DTOs · Ports      │   │
│  ├──────────────────────────────────────────────┤   │
│  │ Domain          Entities · Repository Ports  │   │
│  ├──────────────────────────────────────────────┤   │
│  │ Infrastructure  JPA · Telegram · OpenAI · JWT│   │
│  └──────────────────────────────────────────────┘   │
└──────────┬───────────────┬──────────────────────────┘
           │               │
     ┌─────▼─────┐   ┌────▼────┐
     │  MySQL DB  │   │ OpenAI  │
     │  8.4.4 LTS│   │ GPT API │
     └───────────┘   └─────────┘
```

## 📂 프로젝트 구조

```
snu_eng_study_grade1/
├── backend/                    # Spring Boot Kotlin (Clean Architecture)
│   ├── src/main/kotlin/com/telenews/
│   │   ├── domain/             # 순수 도메인 (Article, Channel, RawMessage, Theme)
│   │   ├── application/        # UseCase + Port (비즈니스 로직)
│   │   ├── infrastructure/     # JPA, Telegram, OpenAI, JWT, Scheduler
│   │   └── presentation/       # REST API, Security, CORS
│   └── build.gradle.kts
├── frontend/                   # Next.js 15 (Feature-Sliced Design)
│   ├── src/
│   │   ├── app/                # App Router 페이지
│   │   ├── features/           # 기능별 모듈 (articles, auth, channels)
│   │   ├── shared/             # 공용 컴포넌트, API, 훅
│   │   └── entities/           # 도메인 타입
│   └── package.json
├── Docs/prd/                   # PRD 문서
├── docker-compose.yml          # 로컬 개발환경 (MySQL, Redis, Kafka)
└── README.md
```

## 🚀 시작하기

### 사전 요구사항

- Java 21 LTS
- Node.js 20+
- Docker & Docker Compose
- MySQL 8.4+

### 1. 인프라 실행

```bash
docker-compose up -d
```

### 2. 백엔드 실행

```bash
cd backend
./gradlew bootRun
```

백엔드가 `http://localhost:8080`에서 실행됩니다.

### 3. 프론트엔드 실행

```bash
cd frontend
npm install
npm run dev
```

프론트엔드가 `http://localhost:3000`에서 실행됩니다.

### 4. API 문서

Swagger UI: `http://localhost:8080/swagger-ui/index.html`

## 📋 주요 기능

| 기능 | 설명 | 상태 |
|------|------|------|
| RSS 뉴스 수집 | 20개 신문사 RSS 피드 자동 수집 (10분 주기) | ✅ |
| AI 요약 | GPT-4o-mini로 자동 요약·분류·감성분석 | ✅ |
| 뉴스 피드 | 카테고리별 필터링, 이미지 썸네일, 무한 스크롤 | ✅ |
| 기사 상세 | 히어로 이미지, AI 요약, 원본 메시지, 원문 링크 | ✅ |
| 관리자 대시보드 | 채널 현황, 시스템 상태 모니터링 | ✅ |
| 소스 관리 | RSS 소스 등록/검증, 테마 분류, 활성화/비활성화 | ✅ |
| 뉴스 큐레이션 | 검토/발행/반려/보류/일괄발행 워크플로우 | ✅ |
| JWT 인증 | 관리자 로그인, 토큰 자동 갱신 | ✅ |
| 텔레그램 수집 | Bot API 연동 (채널 메시지 수집) | ✅ |

## 📄 라이선스

이 프로젝트는 학습 목적으로 제작되었습니다.
