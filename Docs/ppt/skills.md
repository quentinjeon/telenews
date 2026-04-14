# 🧠 AI Skills — TeleNews 자동 문서 생성 스킬

**목적**: AI 에이전트가 호출할 수 있는 재사용 가능한 스킬 정의  
**작성일**: 2026-03-14  
**위치**: `Docs/ppt/skills.md`

---

## 스킬 목록

| ID | 스킬명 | 입력 | 출력 | 설명 |
|----|--------|------|------|------|
| SKILL-001 | IR 덱 생성 | 스크린샷 + 린 캔버스 | `ir-deck.html` | 투자자 대상 IR 프레젠테이션 |
| SKILL-002 | 서비스 가이드 생성 | 스크린샷 + PRD | `service-guide.html` | 고객사 대상 사용법 가이드 |
| SKILL-003 | BMC 생성 | PRD + 도메인 정보 | `business-model-canvas.md` | 비즈니스 모델 캔버스 문서 |
| SKILL-004 | 린 캔버스 생성 | PRD + 시장 분석 | `lean-canvas.md` | 린 캔버스 문서 |

---

## SKILL-001: IR 덱 생성

### 트리거
```
"screenshots의 내용들을 기반으로 IR 덱을 만들어줘 린캔버스 내용으로"
```

### 입력 소스
- `Docs/screenshots/*.png` — 제품 스크린샷 (13장)
- `Docs/ppt/lean-canvas.md` — 린 캔버스 데이터
- `Docs/prd/telegram-news-aggregator-prd.md` — 제품 PRD

### 출력 형식
- 단일 HTML 파일 (`Docs/ppt/ir-deck.html`)
- Docenty 스타일: 좌측 70% 이미지 / 우측 30% 텍스트
- 키보드 화살표 또는 클릭으로 슬라이드 전환
- 모바일 반응형

### 슬라이드 구성 (12장)

| # | 제목 | 이미지 | 텍스트 핵심 |
|---|------|--------|------------|
| 1 | 표지 | — (타이포그래피) | TeleNews - AI 뉴스 기반 실시간 트레이딩 |
| 2 | 문제 정의 | — (아이콘 그래픽) | 정보 과부하, 속도 격차, 종목 연결 어려움 |
| 3 | 솔루션 | `07-news-feed-categories.png` | AI 뉴스 수집 → 15초 매매 판단 |
| 4 | 제품: 뉴스 피드 | `01-news-feed.png` | 12개 카테고리, 무한 스크롤, AI 요약 |
| 5 | 제품: 관리자 대시보드 | `09-admin-dashboard.png` | 20개 소스, 실시간 모니터링 |
| 6 | 제품: 소스 관리 | `10-source-management.png` | RSS 20개 소스, 10분 주기 자동 수집 |
| 7 | 제품: AI 분류 | `12-classification-rules.png` | 30개 규칙, 12개 테마 자동 분류 |
| 8 | 제품: 큐레이션 | `13-news-curation.png` | 발행 워크플로우, 품질 관리 |
| 9 | 비전 파이프라인 | — (다이어그램) | 기사→테마→종목→매매→에이전트 |
| 10 | 시장 기회 | — (차트 그래픽) | 개인 투자자 1,400만+, 연 20% 성장 |
| 11 | 수익 모델 | — (테이블) | 구독 → 시그널 → 자동매매 수수료 |
| 12 | 팀 & 로드맵 | — (타임라인) | Phase 1~4 마일스톤 |

### 실행 규칙
1. 이미지는 `../screenshots/{filename}` 상대 경로 사용
2. 텍스트는 **3~5 bullet point**, 각 20자 이내
3. 슬라이드 전환: 키보드(← →), 클릭, 스와이프
4. 밝은 배경 고정 (다크 모드 미지원)
5. 인쇄 가능 (Ctrl+P → PDF 저장)
6. 외부 CDN 의존성 없음 (폰트만 Google Fonts 허용)

---

## SKILL-002: 서비스 가이드 생성

### 트리거
```
"screenshots의 내용들을 기반으로 고객사에 이 서비스 가이드 만들어줘"
```

### 입력 소스
- `Docs/screenshots/*.png` — 제품 스크린샷
- `Docs/prd/telegram-news-aggregator-prd.md` — PRD
- `Docs/ppt/Docenty_geo사용자 가이드_260309.pdf` — 레퍼런스 스타일

### 출력 형식
- 단일 HTML 파일 (`Docs/ppt/service-guide.html`)
- Docenty 스타일: 좌측 70% 이미지 / 우측 30% 설명
- 단계별 가이드 (Step-by-step)

### 슬라이드 구성 (10장)

| # | 제목 | 이미지 | 텍스트 핵심 |
|---|------|--------|------------|
| 1 | 서비스 소개 | — (타이포그래피) | TeleNews 개요, 핵심 가치 |
| 2 | 뉴스 피드 사용법 | `07-news-feed-categories.png` | 카테고리 필터, 검색, 무한 스크롤 |
| 3 | 뉴스 상세 보기 | `02-article-detail.png` | AI 요약, 원문 링크, 키워드 |
| 4 | 관리자 로그인 | `08-login.png` | 로그인 방법, 관리자 권한 |
| 5 | 대시보드 | `09-admin-dashboard.png` | 채널 현황, 시스템 상태 확인 |
| 6 | 소스 관리 | `10-source-management.png` | RSS 소스 추가/활성화/비활성화 |
| 7 | 테마 관리 | `11-theme-management.png` | 테마 생성, 소스-테마 매핑 |
| 8 | 분류 규칙 | `12-classification-rules.png` | 키워드/소스 기반 자동 분류 설정 |
| 9 | 뉴스 큐레이션 | `13-news-curation.png` | 검토→발행→반려 워크플로우 |
| 10 | FAQ & 지원 | — (텍스트) | 자주 묻는 질문과 답변 |

### 실행 규칙
1. Docenty 가이드 스타일 참고 (이미지 좌측, 설명 우측)
2. 각 슬라이드에 **"이렇게 하세요"** 형식의 Step 안내
3. 간결한 bullet point 위주
4. 인쇄 가능 (PDF 저장)

---

## SKILL-003: BMC (비즈니스 모델 캔버스) 생성

### 트리거
```
"비즈니스 모델 캔버스 작성해줘"
```

### 입력 소스
- `Docs/prd/telegram-news-aggregator-prd.md`
- `Docs/prd/article-classification-rules.md`

### 출력 형식
- Markdown 파일 (`Docs/ppt/business-model-canvas.md`)
- 9-Block BMC 구조

### 구성
| 블록 | 내용 |
|------|------|
| 고객 세그먼트 | 개인 투자자, 기관 트레이더, 핀테크 기업 |
| 가치 제안 | AI 뉴스 분석 → 15초 매매 판단 |
| 채널 | 웹앱, 모바일, API, 텔레그램 봇 |
| 고객 관계 | 자동화 서비스, 프리미엄 구독 |
| 수익원 | 구독료, 시그널 API, 자동매매 수수료 |
| 핵심 자원 | AI 모델, 뉴스 소스 네트워크, 분류 규칙 엔진 |
| 핵심 활동 | 뉴스 수집, AI 분류, 종목 매칭, 매매 시그널 |
| 핵심 파트너 | 통신사, 증권사, 데이터 제공사 |
| 비용 구조 | AI API, 서버, 데이터 수집, 인건비 |

---

## SKILL-004: 린 캔버스 생성

### 트리거
```
"린 캔버스 작성해줘"
```

### 입력 소스
- `Docs/prd/telegram-news-aggregator-prd.md`

### 출력 형식
- Markdown 파일 (`Docs/ppt/lean-canvas.md`)

### 구성
| 블록 | 내용 |
|------|------|
| 문제 | 뉴스 과부하, 수동 분석 한계, 속도 경쟁 |
| 고객 세그먼트 | 개인 투자자, 데이 트레이더 |
| 고유 가치 제안 | 뉴스 → 종목 → 매매까지 15초 |
| 솔루션 | AI 뉴스 수집·분류·종목매칭·자동매매 |
| 채널 | 웹, 텔레그램, API |
| 수익원 | 구독, 시그널 API, 자동매매 수수료 |
| 비용 구조 | AI, 서버, 데이터, 인건비 |
| 핵심 지표 | 수집 속도, 분류 정확도, 매매 수익률 |
| 경쟁 우위 | 규칙 엔진 + AI 하이브리드, 15초 파이프라인 |

---

## 공통 HTML 템플릿 규칙

### 레이아웃 (Docenty 스타일)
```
┌────────────────────────────────────────────────────────┐
│  TeleNews                              슬라이드 1/12    │
├──────────────────────────────┬─────────────────────────┤
│                              │                         │
│                              │  📌 제목                 │
│                              │                         │
│   [스크린샷 이미지 70%]        │  핵심 텍스트 30%         │
│                              │  • 불릿 포인트 1         │
│                              │  • 불릿 포인트 2         │
│                              │  • 불릿 포인트 3         │
│                              │                         │
├──────────────────────────────┴─────────────────────────┤
│  ◀  ●●○○○○○○○○○○  ▶                                    │
└────────────────────────────────────────────────────────┘
```

### CSS 핵심
```css
.slide { display: flex; height: 100vh; width: 100vw; }
.slide-image { width: 70%; background-size: contain; background-repeat: no-repeat; background-position: center; }
.slide-text { width: 30%; padding: 3rem; display: flex; flex-direction: column; justify-content: center; }
```

### 네비게이션
- 키보드: ← (이전) / → (다음)
- 클릭: 좌측 영역 = 이전, 우측 영역 = 다음
- 진행 표시: 하단 dot indicator
- URL 해시: `#slide-3` 형태로 직접 접근

### 스타일 가이드
- 폰트: Pretendard (한글) + Inter (영문) — Google Fonts CDN
- 제목: 1.8rem, font-weight 700
- 본문: 1rem, line-height 1.8
- 색상: 흰 배경 `#FFFFFF`, 텍스트 `#1A1A1A`, 강조 `#000000`
- 불릿: `•` 기호, margin-left 1rem

### 이미지 참조 규칙
- 상대 경로: `../screenshots/{filename}.png`
- 이미지 없는 슬라이드: CSS 그래디언트 + 대형 텍스트/아이콘으로 대체

### 인쇄 지원
```css
@media print {
  .slide { page-break-after: always; height: auto; min-height: 100vh; }
  .nav-controls { display: none; }
}
```
