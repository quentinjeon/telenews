# 큐레이션 워크플로우 고도화 PRD

**버전**: v1.0.0  
**작성일**: 2026-03-13  
**상태**: 개발 중

---

## 1. 개요

RSS/텔레그램으로 수집된 뉴스 기사의 큐레이션 워크플로우를 고도화한다.

### 핵심 목표
1. **썸네일 이미지 자동 수집**: RSS 피드에서 미디어 이미지를 추출하여 기사 카드에 표시
2. **상태 전환 플로우 간소화**: DRAFT → 발행까지 원클릭으로 빠르게 전환 가능하게 개선
3. **발행된 기사 → 사용자 뉴스피드**: 카테고리별로 자동 분류되어 고객에게 노출

---

## 2. 기능 상세

### 2.1 RSS 수집 시 썸네일 이미지 추출

**현재 문제**: RSS 수집 시 `thumbnailUrl`이 항상 null로 저장됨

**해결 방안**: RSS/Atom 피드 파싱 시 아래 우선순위로 이미지 URL 추출

| 우선순위 | RSS 2.0 태그 | Atom 태그 | 설명 |
|---------|-------------|-----------|------|
| 1 | `<media:thumbnail url="...">` | `<media:thumbnail url="...">` | 미디어 썸네일 (가장 적합) |
| 2 | `<media:content url="..." medium="image">` | `<media:content>` | 미디어 콘텐츠 중 이미지 |
| 3 | `<enclosure url="..." type="image/...">` | — | 첨부 이미지 |
| 4 | `<description>` 내 `<img src="...">` | `<content>` 내 `<img src="...">` | HTML 본문에서 첫 이미지 추출 |

**변경 파일**:
- `CollectRssFeedsUseCase.kt`: `RssItem`에 `thumbnailUrl` 필드 추가, 파싱 로직 확장
- `Article.createFromRss()`: 이미 `thumbnailUrl` 파라미터 지원 (변경 불필요)

**DB 변경**: 없음 (articles.thumbnail_url 컬럼 이미 존재)

### 2.2 큐레이션 상태 전환 플로우 고도화

**현재 문제**: 
- DRAFT 상태에서 바로 발행/검토/반려/보류할 수 없음
- 상태 전환이 너무 제한적이어서 빠른 큐레이션이 불가능

**새 상태 전환 규칙**:

```
DRAFT ─── ┬─→ 발행(PUBLISHED)     ← 바로 발행
           ├─→ 검토(IN_REVIEW)     ← 검토 시작
           ├─→ 반려(REJECTED)      ← 바로 반려
           └─→ 보류(ON_HOLD)       ← 보류

SUMMARIZED ── ┬─→ 검토(IN_REVIEW)
              ├─→ 발행(PUBLISHED)
              ├─→ 반려(REJECTED)
              └─→ 보류(ON_HOLD)

IN_REVIEW ─── ┬─→ 발행(PUBLISHED)
              ├─→ 반려(REJECTED)
              └─→ 보류(ON_HOLD)

ON_HOLD ───── ┬─→ 발행(PUBLISHED)
              ├─→ 검토(IN_REVIEW)
              └─→ 반려(REJECTED)

REVIEW_PENDING ─┬─→ 검토(IN_REVIEW)
                ├─→ 발행(PUBLISHED)
                ├─→ 반려(REJECTED)
                └─→ 보류(ON_HOLD)
```

**변경 파일**:
- `ArticleStatus.kt`: `canPublish()`, `canReview()`, `canReject()`, `canHold()` 메서드에 DRAFT 추가
- `Article.kt`: `startReview()` 메서드에서 DRAFT 상태도 허용
- `CurationArticleCard.tsx`: DRAFT 상태에서도 액션 버튼 표시

### 2.3 큐레이션 카드 UI 고도화

**현재 문제**: 
- 썸네일 이미지가 표시되지 않음
- DRAFT 기사에서 액션 버튼 없음

**개선 사항**:
1. 썸네일 이미지를 카드 좌측/상단에 표시
2. DRAFT 상태에서도 발행/검토/반려/보류 버튼 제공
3. 각 상태에서 가능한 다음 단계 액션 버튼 명확히 표시

### 2.4 발행 → 사용자 뉴스피드 연동

**현재 구조** (이미 구현됨):
- `GET /api/v1/articles` → `PUBLISHED` 상태 기사만 조회
- `GET /api/v1/articles/search?category=ECONOMY` → 카테고리 필터링
- 프론트엔드 뉴스피드에서 `PUBLISHED` 기사를 카테고리 탭으로 분류 표시

**보장 사항**: 어드민에서 "발행" 클릭 시 즉시 `PUBLISHED` 상태로 전환되며, 사용자 뉴스피드에 노출됨

---

## 3. DB 변경사항

### 변경 없음
- `articles.thumbnail_url` 컬럼 이미 존재 (V2 마이그레이션)
- 상태 전환은 도메인 로직 변경만으로 처리

---

## 4. 구현 체크리스트

### Backend
- [x] `RssItem`에 `thumbnailUrl` 필드 추가
- [x] RSS 2.0 파싱: `<media:thumbnail>`, `<media:content>`, `<enclosure>` 추출
- [x] Atom 파싱: `<media:thumbnail>`, `<media:content>` 추출
- [x] HTML 콘텐츠에서 `<img>` 태그 첫 이미지 추출
- [x] `ArticleStatus.canPublish()`: DRAFT 추가
- [x] `ArticleStatus.canReview()`: DRAFT 추가
- [x] `ArticleStatus.canReject()`: DRAFT 추가
- [x] `ArticleStatus.canHold()`: DRAFT 추가
- [x] `Article.startReview()`: DRAFT 상태 허용

### Frontend
- [x] `CurationArticleCard`: 썸네일 이미지 표시 영역 추가
- [x] `CurationArticleCard`: DRAFT 상태 액션 버튼 표시
- [x] 이미지 없을 때 기본 플레이스홀더 표시

---

## 5. 우선순위 및 배포 전략

| 단계 | 내용 | 예상 |
|------|------|------|
| Phase 1 | 썸네일 추출 + 상태 전환 고도화 | 즉시 구현 |
| Phase 2 | 카드 UI 썸네일 표시 | Phase 1과 동시 |
| Phase 3 | 발행 후 뉴스피드 확인 | 테스트 |
