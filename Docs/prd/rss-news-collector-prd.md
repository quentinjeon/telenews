# RSS 뉴스 수집기 PRD (Product Requirements Document)

**문서 버전**: v1.1.0  
**작성일**: 2026-03-13  
**최종 수정일**: 2026-03-13  
**제품명**: TeleNews RSS News Collector  
**상위 제품**: Telegram News Aggregator (TeleNews)

---

## 1. 제품 개요

### 1.1 목적
텔레그램 채널 외에 한국 및 해외 주요 언론사의 RSS 피드를 자동으로 수집하여, 관리자가 큐레이션한 후 뉴스피드에 발행하는 시스템을 구축한다.
유
### 1.2 배경
- 텔레그램 채널만으로는 뉴스 소스의 다양성이 부족
- 공신력 있는 언론사 뉴스를 금융/투자 관점에서 큐레이션할 필요
- 향후 종목별 뉴스 필터링을 위한 데이터 파이프라인 기반 필요

### 1.3 핵심 가치
| 가치 | 설명 |
|------|------|
| 뉴스 다양성 | 한국+미국 주요 언론사 20개 이상 자동 수집 |
| 품질 검증 | RSS 피드 유효성 실시간 검증 + 미리보기 |
| 테마 분류 | 경제/IT/부동산 등 테마별 뉴스 분류 체계 |
| 관리자 통제 | 소스 등록/테마 할당/큐레이션 워크플로우 |

---

## 2. 사용자 페르소나

### P1: 관리자 (Admin)
- 뉴스 소스를 등록하고 테마를 할당하며 수집된 뉴스를 검토/발행
- RSS URL을 입력하면 즉시 검증 결과와 미리보기를 확인하고 싶음
- 소스별 수집 주기를 커스텀하고 싶음

### P2: 최종 사용자 (Reader)
- 금융/투자 트렌드 뉴스를 한곳에서 보고 싶음
- 테마별(경제, IT, 부동산 등)로 필터링하고 싶음
- 향후 관심 종목 기반 뉴스를 받고 싶음

---

## 3. 등록 대상 RSS 소스 목록

### 3.1 한국 언론사

| # | 언론사 | RSS URL | 테마 | 설명 |
|---|--------|---------|------|------|
| 1 | 연합뉴스 | `https://www.yna.co.kr/rss/news.xml` | 종합 | 국내 최대 통신사 |
| 2 | 연합뉴스 경제 | `https://www.yna.co.kr/rss/economy.xml` | 경제 | 경제 전문 피드 |
| 3 | 한국경제 | `https://www.hankyung.com/feed/all-news` | 경제/금융 | 경제 전문지 |
| 4 | 매일경제 | `https://www.mk.co.kr/rss/30000001/` | 경제/금융 | 경제 전문지 |
| 5 | 조선일보 | `https://www.chosun.com/arc/outboundfeeds/rss/?outputType=xml` | 종합 | 종합 일간지 |
| 6 | 중앙일보 | `https://rss.joins.com/joins_news_list.xml` | 종합 | 종합 일간지 |
| 7 | 동아일보 | `https://rss.donga.com/total.xml` | 종합 | 종합 일간지 |
| 8 | 경향신문 | `https://www.khan.co.kr/rss/rssdata/total_news.xml` | 종합 | 종합 일간지 |
| 9 | SBS 뉴스 | `https://news.sbs.co.kr/news/SSection.do?plink=RSSREADER` | 종합 | 방송사 뉴스 |
| 10 | 전자신문 | `https://rss.etnews.com/Section901.xml` | IT/기술 | IT 전문지 |
| 11 | 이데일리 | `https://www.edaily.co.kr/rss/all.xml` | 경제/금융 | 경제 전문 매체 |
| 12 | 서울경제 | `https://www.sedaily.com/RSS/CM.xml` | 경제/금융 | 경제 전문지 |

### 3.2 미국/해외 언론사

| # | 언론사 | RSS URL | 테마 | 설명 |
|---|--------|---------|------|------|
| 13 | Reuters (Top) | `https://www.reutersagency.com/feed/?best-topics=business-finance` | 경제/금융 | 글로벌 통신사 |
| 14 | CNBC | `https://www.cnbc.com/id/100003114/device/rss/rss.html` | 경제/금융 | 금융 전문 미디어 |
| 15 | BBC News | `http://feeds.bbci.co.uk/news/rss.xml` | 종합/글로벌 | 영국 공영방송 |
| 16 | BBC Business | `http://feeds.bbci.co.uk/news/business/rss.xml` | 경제/금융 | BBC 비즈니스 |
| 17 | CNN | `http://rss.cnn.com/rss/edition.rss` | 종합/글로벌 | 미국 CNN |
| 18 | NYT Business | `https://rss.nytimes.com/services/xml/rss/nyt/Business.xml` | 경제/금융 | 뉴욕타임스 |
| 19 | TechCrunch | `https://techcrunch.com/feed/` | IT/기술 | IT/스타트업 전문 |
| 20 | The Verge | `https://www.theverge.com/rss/index.xml` | IT/기술 | 기술 전문 미디어 |

---

## 4. 테마(카테고리) 분류 체계

### 4.1 기본 테마 목록

| 테마 | 설명 | 대표 소스 |
|------|------|-----------|
| 경제/금융 | 거시경제, 금융시장, 환율, 금리 | 한경, 매경, CNBC, Reuters |
| IT/기술 | 테크 뉴스, AI, 반도체, 스타트업 | 전자신문, TechCrunch, The Verge |
| 종합 | 종합 뉴스, 사회, 정치 포함 | 연합뉴스, 조선, 중앙, BBC |
| 부동산 | 부동산 시장, 정책, 개발 | (향후 추가) |
| 글로벌 | 해외 뉴스, 국제 관계 | BBC, CNN, NYT |
| 주식/투자 | 주식시장, 투자 전략, 종목 분석 | (향후 추가) |
| 암호화폐 | 비트코인, 블록체인, Web3 | (향후 추가) |

### 4.2 소스-테마 매핑 규칙
- 하나의 소스는 **1개 이상** 테마에 매핑 가능 (N:M)
- 관리자가 **관리자 대시보드**에서 실시간으로 할당/해제 가능
- 향후 AI 기반 자동 테마 분류 도입 예정

---

## 5. 핵심 기능 명세

### F-001: RSS URL 검증 + 미리보기
| 항목 | 설명 |
|------|------|
| 입력 | RSS 피드 URL |
| 처리 | HTTP 요청 → XML 파싱 → RSS 2.0 / Atom 형식 확인 |
| 출력 | 유효성 여부, 피드 제목, 설명, 기사 수, 최근 기사 3건 미리보기 |
| 에러 | HTTP 오류, 파싱 실패, 비RSS 형식 → 에러 메시지 반환 |
| API | `POST /api/v1/channels/validate-rss` |

### F-002: RSS 소스 등록
| 항목 | 설명 |
|------|------|
| 입력 | 소스명, RSS URL, 웹사이트 URL(선택), 설명(선택), 로고(선택), 수집 주기 |
| 검증 | RSS URL 중복 확인, URL 유효성 |
| 처리 | `news_sources` 테이블에 `source_type=NEWS_OUTLET`로 저장 |
| API | `POST /api/v1/channels/news-outlets` |

### F-003: RSS 피드 자동 수집
| 항목 | 설명 |
|------|------|
| 트리거 | 스케줄러 (소스별 수집 주기에 따라) |
| 처리 | 활성 RSS 소스 순회 → 피드 파싱 → 새 기사 추출 → `articles` 테이블 저장 |
| 중복 방지 | 기사 URL(link) 기반 중복 체크 |
| 상태 | 수집된 기사는 `COLLECTED` 상태로 저장 |

### F-004: 테마 CRUD 관리
| 항목 | 설명 |
|------|------|
| 기능 | 테마 생성/수정/삭제/활성화·비활성화 |
| 검증 | 테마명 중복 확인 |
| API | `GET/POST/PUT/DELETE /api/v1/admin/themes` |

### F-005: 소스-테마 할당
| 항목 | 설명 |
|------|------|
| 기능 | 소스에 테마 매핑 추가/제거 |
| UI | 소스 관리 테이블에서 테마 할당 다이얼로그 |
| API | `PUT /api/v1/admin/themes/source/{sourceId}` |

### F-006: 테마별 뉴스피드 필터링 (향후)
- 사용자가 테마를 선택하면 해당 테마의 소스에서 수집된 뉴스만 표시
- Sidebar 카테고리와 연동

---

## 6. 시스템 아키텍처

### 6.1 RSS 수집 파이프라인
```
[RSS 소스 등록]
     ↓
[스케줄러: 주기별 실행]
     ↓
[RSS Feed Parser] → HTTP GET → XML 파싱 (RSS 2.0 / Atom)
     ↓
[중복 체크] → link URL 기반
     ↓
[articles 저장] → status: COLLECTED
     ↓
[큐레이션 워크플로우]
     ↓
관리자 검토 → PUBLISHED / REJECTED
     ↓
[뉴스피드 노출]
```

### 6.2 API 엔드포인트

| Method | Path | 인증 | 설명 |
|--------|------|------|------|
| POST | `/api/v1/channels/validate-rss` | ADMIN | RSS URL 검증 |
| POST | `/api/v1/channels/news-outlets` | ADMIN | RSS 소스 등록 |
| GET | `/api/v1/channels?sourceType=NEWS_OUTLET` | 공개 | RSS 소스 목록 |
| POST | `/api/v1/admin/rss/collect` | ADMIN | 수동 RSS 수집 트리거 |
| GET | `/api/v1/admin/themes` | ADMIN | 테마 목록 |
| POST | `/api/v1/admin/themes` | ADMIN | 테마 생성 |
| PUT | `/api/v1/admin/themes/{id}` | ADMIN | 테마 수정 |
| DELETE | `/api/v1/admin/themes/{id}` | ADMIN | 테마 삭제 |
| PUT | `/api/v1/admin/themes/source/{sourceId}` | ADMIN | 소스-테마 할당 |

### 6.3 DB 스키마

```sql
-- 이미 구현됨 (V1~V3 마이그레이션)
news_sources     -- 소스 마스터 (TELEGRAM / NEWS_OUTLET)
themes           -- 테마 마스터
source_themes    -- 소스-테마 매핑 (N:M)
articles         -- 수집된 기사 (큐레이션 상태 포함)
```

---

## 7. 구현 현황

| 기능 | 백엔드 | 프론트엔드 | 상태 |
|------|--------|-----------|------|
| RSS URL 검증 API | ✅ | ✅ | 완료 |
| RSS 소스 등록 API | ✅ | ✅ | 완료 |
| RSS 소스 목록 (탭 분리) | ✅ | ✅ | 완료 |
| 테마 CRUD API | ✅ | ✅ | 완료 |
| 소스-테마 할당 API | ✅ | ✅ | 완료 |
| RSS 피드 자동 수집 스케줄러 | ✅ | - | 완료 |
| 수동 RSS 수집 트리거 API | ✅ | - | 완료 |
| 초기 언론사 시드 데이터 | ✅ | - | 완료 |
| 소스·테마 통합 관리 페이지 | - | ✅ | 완료 |
| 큐레이션 카드 소스명 표시 | - | ✅ | 완료 |
| 테마별 뉴스피드 필터링 | 📋 | 📋 | 향후 |
| 종목별 뉴스 필터링 | 📋 | 📋 | 향후 |

### 7.1 실제 수집 테스트 결과 (2026-03-13)

| 항목 | 결과 |
|------|------|
| 등록 소스 수 | 20개 (한국 12 + 해외 8) |
| 활성 소스 수 | 15개 (오류 5개 비활성화) |
| 첫 수집 결과 | **791건** DRAFT 상태 기사 수집 성공 |
| 중복 방지 | 24건 중복 스킵 정상 동작 |
| 실패 소스 | 서울경제(404), SBS뉴스(404), Reuters(404), 중앙일보(HTML파싱에러), 이데일리(HTML파싱에러) |
| 수집 소요 시간 | ~20초 (20개 소스 순차 처리) |

### 7.2 어드민 UI 개편 (v1.1)
- **소스·테마 통합 관리 페이지**: 기존 별도 "테마 관리" 메뉴 → "소스·테마 관리" 하나의 페이지에 탭으로 통합
  - `소스 목록` / `텔레그램` / `RSS 소스` / `테마 관리` / `소스-테마 매핑` 5개 탭
- **큐레이션 카드**: 각 기사에 소스 언론사명(channelName) 배지 표시
- **네비게이션 정리**: 사이드바/레이아웃에서 중복 메뉴 제거

---

## 8. 비기능 요구사항

| 항목 | 기준 |
|------|------|
| RSS 수집 주기 | 소스별 커스텀 (기본 10분, 최소 1분, 최대 24시간) |
| RSS 파싱 타임아웃 | 30초 |
| RSS 수집 동시성 | 최대 5개 소스 병렬 수집 |
| 피드 용량 제한 | 응답 본문 최대 10MB |
| 중복 체크 | 기사 URL(link) 기반 |
| 에러 처리 | 3회 연속 실패 시 소스 자동 비활성화 경고 |

---

## 9. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|--------|------|------|
| RSS URL 변경/폐지 | 수집 실패 | 주기적 헬스체크 + 알림 |
| 대량 기사 수집 | DB 부하 | 배치 사이즈 제한 + 인덱스 최적화 |
| 인코딩 이슈 | 깨진 텍스트 | UTF-8 강제 + fallback 처리 |
| Rate Limiting | 수집 차단 | User-Agent 설정 + 수집 간격 조절 |
| 파싱 실패 | 데이터 누락 | RSS 2.0 + Atom 양방향 지원 |

---

## 10. 마일스톤

| 단계 | 내용 | 상태 |
|------|------|------|
| M1 | RSS 소스 등록/검증 API + 관리자 UI | ✅ 완료 |
| M2 | 테마 관리 + 소스-테마 매핑 | ✅ 완료 |
| M3 | RSS 피드 자동 수집 스케줄러 | ✅ 완료 |
| M4 | 초기 언론사 20개 시드 데이터 | ✅ 완료 |
| M5 | 실제 RSS 수집 테스트 (791건 수집 성공) | ✅ 완료 |
| M6 | 어드민 UI 통합 (소스·테마 관리 + 큐레이션 소스 표시) | ✅ 완료 |
| M7 | 테마별 뉴스피드 필터링 | 📋 예정 |
| M8 | 종목별 뉴스 필터링 | 📋 예정 |

---

## 변경 이력

| 버전 | 날짜 | 변경 내용 |
|------|------|-----------|
| v1.0.0 | 2026-03-13 | 최초 작성: RSS 소스 목록, 테마 체계, 기능 명세, 아키텍처 |
| v1.1.0 | 2026-03-13 | 실제 수집 테스트 결과 반영(791건), 어드민 UI 통합(소스·테마 관리 페이지), 수동 RSS 수집 API, 큐레이션 소스명 표시, 오류 소스 비활성화 |
