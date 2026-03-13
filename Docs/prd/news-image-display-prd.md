# 뉴스 이미지 표시 & 상세 콘텐츠 개선 PRD

**문서 버전**: v1.0.0  
**작성일**: 2026-03-13  
**최종 수정일**: 2026-03-13  
**제품명**: TeleNews — 뉴스 카드 이미지 표시 & 상세 페이지 콘텐츠 강화  
**상위 제품**: Telegram News Aggregator (TeleNews)

---

## 1. 제품 개요

### 1.1 목적
뉴스 피드 카드에 **썸네일 이미지**를 함께 표시하고, 뉴스 클릭 시 **상세 페이지**에서 이미지와 전체 콘텐츠가 자연스럽게 보이도록 UI를 개선한다.

### 1.2 배경
- 현재 뉴스 피드 카드는 **텍스트만** 표시 (제목 + 요약 + 키워드 + 메타)
- 이미지가 없는 카드는 시각적 매력이 낮아 사용자 **클릭률(CTR)**이 떨어짐
- RSS 수집 시 이미 `thumbnail_url`을 DB에 저장하고 있으나, **프론트엔드에서 활용하지 않는 상태**
- 큐레이션 카드(`CurationArticleCard`)에서는 이미 이미지를 표시 중이나, 공개 뉴스 피드에서는 미반영
- 뉴스 상세 페이지에서 원본 콘텐츠가 단순 `<p>` 태그로 렌더링되어 가독성이 부족

### 1.3 핵심 가치
| 가치 | 설명 |
|------|------|
| 시각적 매력 | 이미지가 있는 카드 → 스캐너빌리티 향상, CTR 증가 |
| 정보 전달력 | 뉴스 상세에서 이미지 + 본문이 자연스럽게 어우러짐 |
| 일관된 경험 | 관리자 큐레이션 카드와 공개 뉴스 카드의 UI 통일 |
| 기존 인프라 활용 | 백엔드/DB 변경 없이 프론트엔드만 수정 |

---

## 2. 현재 상태 분석

### 2.1 데이터 흐름 (이미 구현됨 ✅)

```
[RSS 피드 수집]
  ↓ (media:thumbnail, enclosure, og:image 추출)
[articles.thumbnail_url 저장]
  ↓ (ArticleResponse DTO → thumbnailUrl 필드)
[GET /api/v1/articles] → { thumbnailUrl: "https://..." }
  ↓ (프론트엔드 Article 인터페이스)
[Article.thumbnailUrl: string | null]  ← 여기까지 완료
  ↓
[❌ ArticleCard에서 미표시]           ← 여기가 문제
[❌ ArticleDetail에서 미표시]         ← 여기가 문제
```

### 2.2 기존 구현 현황

| 레이어 | 파일 | 이미지 필드 | 표시 여부 |
|--------|------|------------|-----------|
| DB 스키마 | `V2__extend_schema_for_curation.sql` | `thumbnail_url VARCHAR(500)` | ✅ 존재 |
| 도메인 엔티티 | `Article.kt` | `thumbnailUrl: String?` | ✅ 존재 |
| JPA 엔티티 | `ArticleEntity.kt` | `@Column(name = "thumbnail_url")` | ✅ 존재 |
| 응답 DTO | `ArticleResponse` | `thumbnailUrl: String?` | ✅ 존재 |
| 프론트 타입 | `entities/article.ts` | `thumbnailUrl: string \| null` | ✅ 존재 |
| 큐레이션 카드 | `CurationArticleCard.tsx` | `next/image` + fallback | ✅ **표시 중** |
| **뉴스 피드 카드** | **`ArticleCard.tsx`** | — | ❌ **미표시** |
| **뉴스 상세** | **`ArticleDetail.tsx`** | — | ❌ **미표시** |
| 카드 스켈레톤 | `ArticleCardSkeleton.tsx` | — | ❌ 이미지 스켈레톤 없음 |

---

## 3. 사용자 스토리

### US-001: 뉴스 카드에서 썸네일 보기
> **사용자로서** 뉴스 피드에서 각 기사의 **썸네일 이미지**를 함께 보고 싶다.  
> **이유**: 텍스트만 있는 카드보다 어떤 뉴스인지 **한눈에 파악**할 수 있다.

**인수 조건:**
- [ ] 뉴스 카드에 기사 이미지가 표시된다
- [ ] 이미지가 없는 기사는 카테고리 아이콘 + 색상 기반 **플레이스홀더**를 표시한다
- [ ] 이미지 로딩 실패 시 플레이스홀더로 **fallback** 처리한다
- [ ] 이미지 로딩 중 **스켈레톤**이 표시된다

### US-002: 뉴스 상세에서 이미지 + 전문 보기
> **사용자로서** 뉴스를 클릭하면 **대표 이미지**와 함께 **전체 콘텐츠**가 보이길 원한다.  
> **이유**: 맥락을 잡고 원문을 자세히 읽고 싶다.

**인수 조건:**
- [ ] 상세 페이지 상단에 **히어로 이미지**가 표시된다
- [ ] 이미지가 없는 기사는 히어로 이미지 영역을 숨긴다
- [ ] 원본 콘텐츠가 단락 분리되어 **가독성 좋게** 렌더링된다
- [ ] 원본 URL이 있으면 "**원문 보기**" 링크가 표시된다

---

## 4. 기능 명세

### F-001: 뉴스 카드 썸네일 이미지

| 항목 | 설명 |
|------|------|
| **대상 컴포넌트** | `ArticleCard.tsx` |
| **레이아웃** | 카드 상단에 이미지 → 하단에 텍스트 콘텐츠 (수직 배치) |
| **이미지 크기** | `width: 100%`, `height: 192px (h-48)`, `object-fit: cover` |
| **이미지 컴포넌트** | `next/image` (`fill` + `sizes` 최적화) |
| **플레이스홀더** | 카테고리 이모지 + 배경 그라데이션 (카테고리별 색상) |
| **에러 핸들링** | `onError` → `useState(imgError)` → 플레이스홀더 전환 |
| **로딩 상태** | `ArticleCardSkeleton`에 이미지 영역 스켈레톤 추가 |

**카드 레이아웃 변경:**
```
┌─────────────────────────────┐
│   [썸네일 이미지 / 192px]   │  ← 신규 추가
├─────────────────────────────┤
│ 📌 카테고리  중립  🔥 중요   │
│                             │
│ 기사 제목 (2줄 제한)         │
│                             │
│ 요약 내용 (2줄 제한)         │
│                             │
│ #키워드1 #키워드2 #키워드3    │
├─────────────────────────────┤
│ 🕐 1분 전      중요도 85%    │
└─────────────────────────────┘
```

### F-002: 뉴스 상세 히어로 이미지

| 항목 | 설명 |
|------|------|
| **대상 컴포넌트** | `ArticleDetail.tsx` |
| **위치** | 제목 아래, AI 요약 위 |
| **이미지 크기** | `width: 100%`, `height: auto`, `max-height: 400px`, `rounded-xl` |
| **이미지 컴포넌트** | `next/image` (반응형, `sizes="(max-width: 768px) 100vw, 768px"`) |
| **이미지 없을 때** | 히어로 이미지 영역 자체를 숨김 (조건부 렌더링) |
| **에러 핸들링** | `onError` → 이미지 영역 숨김 |

**상세 페이지 레이아웃 변경:**
```
← 뉴스 목록                            (기존)
📌 카테고리  중립  🔥 중요 뉴스          (기존)

기사 제목 (큰 폰트)                     (기존)
🕐 2026-03-13 14:30  중요도 85%          (기존)

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━  (기존)

┌─────────────────────────────────────┐
│                                     │
│        [히어로 이미지 / 최대 400px]   │  ← 신규 추가
│                                     │
└─────────────────────────────────────┘

┌─ 🤖 AI 요약 ───────────────────────┐  (기존)
│ 요약 내용...                        │
└─────────────────────────────────────┘

🏷️ 핵심 키워드: #키워드1 #키워드2      (기존)

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━  (기존)

📝 원본 메시지                          (기존)
┌─────────────────────────────────────┐
│ 원본 콘텐츠...                       │  (개선: 단락 분리)
└─────────────────────────────────────┘

🔗 원문 보기: https://...               ← 신규 추가 (originalUrl 존재 시)

← 뉴스 목록으로 돌아가기                 (기존)
```

### F-003: 이미지 플레이스홀더

| 항목 | 설명 |
|------|------|
| **사용 시점** | `thumbnailUrl`이 `null`이거나 로딩 실패 시 |
| **디자인** | 카테고리별 그라데이션 배경 + 카테고리 이모지 (큰 사이즈) |
| **예시** | 💰 경제 → `from-amber-100 to-amber-50` 배경에 💰 이모지 |

**카테고리별 플레이스홀더 색상:**
| 카테고리 | 이모지 | 그라데이션 |
|----------|--------|------------|
| ECONOMY | 💰 | `from-amber-100 to-amber-50` |
| STOCK | 📈 | `from-green-100 to-green-50` |
| CRYPTO | ₿ | `from-orange-100 to-orange-50` |
| FOREX | 💱 | `from-blue-100 to-blue-50` |
| REAL_ESTATE | 🏠 | `from-cyan-100 to-cyan-50` |
| TECH | 💻 | `from-violet-100 to-violet-50` |
| STARTUP | 🚀 | `from-pink-100 to-pink-50` |
| POLITICS | 🏛️ | `from-slate-200 to-slate-100` |
| GLOBAL | 🌍 | `from-teal-100 to-teal-50` |
| OTHERS | 📌 | `from-gray-100 to-gray-50` |

### F-004: 스켈레톤 업데이트

| 항목 | 설명 |
|------|------|
| **대상** | `ArticleCardSkeleton.tsx` |
| **변경** | 카드 최상단에 `h-48` 이미지 스켈레톤 추가 |
| **형태** | `Skeleton className="h-48 w-full rounded-t-lg"` |

---

## 5. 기술 구현 계획

### 5.1 변경 범위

| 변경 유형 | 파일 | 작업 내용 |
|-----------|------|----------|
| 🔧 수정 | `frontend/src/features/articles/components/ArticleCard.tsx` | 썸네일 이미지 추가 + fallback + `next/image` |
| 🔧 수정 | `frontend/src/features/articles/components/ArticleDetail.tsx` | 히어로 이미지 + 원문 링크 추가 |
| 🔧 수정 | `frontend/src/features/articles/components/ArticleCardSkeleton.tsx` | 이미지 스켈레톤 추가 |
| ✅ 불필요 | `frontend/src/entities/article.ts` | 이미 `thumbnailUrl` 존재 |
| ✅ 불필요 | 백엔드 전체 | 이미 `thumbnailUrl` 응답 중 |
| ✅ 불필요 | DB 마이그레이션 | 이미 `thumbnail_url` 컬럼 존재 |

### 5.2 Next.js Image 최적화

```typescript
// next.config.ts에 외부 이미지 도메인 허용 추가 필요
images: {
  remotePatterns: [
    { protocol: 'https', hostname: '**' },  // RSS 소스 이미지 도메인이 다양하므로
  ],
}
```

### 5.3 이미지 에러 핸들링 전략

```
thumbnailUrl 존재?
├── YES → <Image src={thumbnailUrl} onError={setImgError(true)} />
│          └── 로딩 실패? → 플레이스홀더 (카테고리 이모지)
└── NO  → 플레이스홀더 (카테고리 이모지 + 그라데이션)
```

---

## 6. 비기능 요구사항

| 항목 | 기준 |
|------|------|
| 이미지 로딩 성능 | `next/image` lazy loading + `sizes` 속성으로 최적화 |
| 플레이스홀더 전환 | 이미지 로딩 실패 시 50ms 이내 fallback |
| 레이아웃 시프트 | 이미지 영역 높이 고정(`h-48`)으로 CLS 방지 |
| 반응형 | 모바일/태블릿/데스크톱 이미지 크기 자동 조절 |
| 접근성 | `alt` 속성에 기사 제목 설정 |
| 외부 이미지 도메인 | `unoptimized` 또는 `remotePatterns: **` (RSS 소스 다양) |

---

## 7. 테스트 체크리스트

| # | 테스트 케이스 | 기대 결과 |
|---|-------------|-----------|
| T-01 | `thumbnailUrl` 있는 뉴스 카드 | 이미지가 카드 상단에 표시 |
| T-02 | `thumbnailUrl` 없는 뉴스 카드 | 카테고리 이모지 플레이스홀더 표시 |
| T-03 | 이미지 URL이 404인 뉴스 카드 | `onError` → 플레이스홀더 전환 |
| T-04 | `thumbnailUrl` 있는 뉴스 상세 | 히어로 이미지 표시 |
| T-05 | `thumbnailUrl` 없는 뉴스 상세 | 이미지 영역 숨김 |
| T-06 | `originalUrl` 있는 뉴스 상세 | "원문 보기" 링크 표시 |
| T-07 | `originalUrl` 없는 뉴스 상세 | 원문 링크 숨김 |
| T-08 | 스켈레톤 로딩 | 이미지 스켈레톤 포함 카드 표시 |
| T-09 | 모바일 반응형 | 이미지 크기 자동 조절 |
| T-10 | 무한 스크롤 성능 | 이미지 lazy loading 정상 (뷰포트 밖 미로드) |

---

## 8. 영향도 분석

### 8.1 백엔드 영향: 없음 ✅
- `thumbnailUrl` 필드가 이미 도메인 → JPA → DTO → API 응답에 포함
- DB `articles.thumbnail_url` 컬럼 이미 존재
- RSS 수집 시 이미 이미지 URL 저장 중

### 8.2 프론트엔드 영향: 최소
- 변경 파일 3개: `ArticleCard.tsx`, `ArticleDetail.tsx`, `ArticleCardSkeleton.tsx`
- 추가 의존성 없음 (`next/image`는 Next.js 내장)
- `next.config.ts`에 `remotePatterns` 설정 추가 필요 가능

### 8.3 기존 기능 호환성
- 이미지 없는 기사도 플레이스홀더로 정상 표시 → **하위 호환 100%**
- 큐레이션 카드(`CurationArticleCard`)는 영향 없음 (이미 별도 구현)

---

## 9. 마일스톤

| 단계 | 내용 | 예상 | 상태 |
|------|------|------|------|
| M1 | PRD 작성 | 즉시 | ✅ 완료 |
| M2 | `ArticleCard.tsx` — 썸네일 이미지 추가 | 즉시 | ✅ 완료 |
| M3 | `ArticleDetail.tsx` — 히어로 이미지 + 원문 링크 추가 | 즉시 | ✅ 완료 |
| M4 | `ArticleCardSkeleton.tsx` — 이미지 스켈레톤 | 즉시 | ✅ 완료 |
| M5 | `next.config.ts` — 이미지 도메인 설정 확인 | 즉시 | ✅ 이미 설정됨 |
| M6 | `entities/article.ts` — `CATEGORY_GRADIENT_MAP` 추가 | 즉시 | ✅ 완료 |
| M7 | `features/agents.md` — 문서 동기화 | 즉시 | ✅ 완료 |
| M8 | 검증 (실제 이미지 있는 RSS 기사 확인) | 즉시 | 📋 예정 |

---

## 10. 레퍼런스

### 10.1 기존 이미지 구현 (참고)
- `CurationArticleCard.tsx`에서 이미 `next/image` + `onError` + `ImageOff` fallback 패턴 사용 중
- 동일한 패턴을 `ArticleCard`와 `ArticleDetail`에 적용

### 10.2 디자인 레퍼런스
- [moneytoring.ai](https://www.moneytoring.ai/) — 금융 뉴스 카드에 이미지 + 제목 + 요약 표시
- Google News / Naver News — 뉴스 카드 썸네일 레이아웃

---

## 변경 이력

| 버전 | 날짜 | 변경 내용 |
|------|------|-----------|
| v1.0.0 | 2026-03-13 | 최초 작성: 뉴스 카드 이미지 표시 + 상세 페이지 콘텐츠 개선 PRD |
