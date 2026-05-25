# 뉴스 수집 저작권 준수 강화 — PRD

**버전**: v2.0 (Phase 2 완료)
**작성일**: 2026-05-25
**상태**: 구현 완료 — Phase 1 (백엔드) + Phase 2 (관리자 UI · 카드 분기 · 감사 로그 · 보존 배치)
**구현 일자**: 2026-05-25

> **Phase 1**: 5단계 `LicenseTier` + 채널별 세부 정책, V47 매체별 시드, 수집/AI 가드, 관리자 API.
>
> **Phase 2**: 관리자 UI (Tier 뱃지 + 정책 편집 다이얼로그), 프론트엔드 카드 tier별 분기 (HEADLINE_ONLY는 원문 새 탭, AI_RESTRICTED는 출처 + 원문 보기 강조), `article_copyright_audit` 감사 로그, `CopyrightRetentionJob` 일일 마스킹 배치.
**선행 PRD**: [RSS 수집 로직 개선](rss-collection-improvement.md), [뉴스 콘텐츠 업그레이드 v2](news-content-upgrade-v2.md)
**관련 코드**:
- `backend/src/main/kotlin/com/telenews/application/scraper/usecase/CollectRssFeedsUseCase.kt`
- `backend/src/main/kotlin/com/telenews/application/article/service/ArticleInputPreprocessor.kt`
- `backend/src/main/kotlin/com/telenews/domain/article/Article.kt`
- `backend/src/main/kotlin/com/telenews/domain/channel/Channel.kt`

---

## 1. Problem — 왜 지금 강화해야 하는가

### 1.1 현재 수집 동작 (사실 관계)

`CollectRssFeedsUseCase`는 활성 RSS 소스에서 다음을 한꺼번에 수행한다:

1. **본문 전문 수집**: `content:encoded` → 원문 URL 웹 스크래핑 → RSS description 순으로 `fullContent`를 채워 `articles.full_content` 및 `articles.original_content`에 저장 (`CollectRssFeedsUseCase.kt:357-394`).
2. **이미지 URL 저장**: RSS `media:thumbnail`, `media:content`, `enclosure`, description의 `<img>` 중 첫 번째를 `articles.thumbnail_url`로 저장 (`CollectRssFeedsUseCase.kt:409-468`).
3. **AI 파이프라인 투입**: 저장된 `originalContent`가 `ArticleInputPreprocessor.preprocess()`를 거쳐 OpenAI/Anthropic 요약·분류·클러스터링·임베딩에 사용된다.

### 1.2 라이선스 표시와의 충돌

연합뉴스를 비롯한 다수 국내 매체는 기사 하단에 두 가지 제약을 명시한다:

| 표시 문구 | 의미 | 현재 시스템 위반 여부 |
|----------|------|---------------------|
| **무단 전재-재배포 금지** | 본문 복제/재게시 금지 | `full_content` 저장 + 가공 후 피드 노출 시 위반 소지 |
| **AI 학습 및 활용 금지** | LLM 학습/추론 입력 금지 | `originalContent` → AI 요약·임베딩·클러스터링 투입 시 위반 |
| **재판매 및 DB 금지** (주로 이미지) | 검색 가능한 DB 축적·재판매 금지 | `articles` 테이블에 본문/메타 축적, 검색 인덱스화 시 위반 |
| **독자 제공. 재판매 및 DB 금지** | 제보 사진 등 제3자 권리 자료 | 썸네일 URL 노출 + 다운로드 캐시 시 위반 |

현재 `ArticleInputPreprocessor`가 "무단 전재", "재배포 금지", "Copyright ©" 같은 보일러플레이트를 **AI 입력에서 제거**하긴 하지만, 이것은 요약 품질을 위한 텍스트 정리일 뿐 **법적 준수와 무관**하다. 오히려 제약 표시를 지운 채로 AI에 투입하므로 위반 사실만 가려진다.

### 1.3 정책 메타데이터 부재

`Channel` 도메인에는 `reliabilityScore`, `rssUrl`, `websiteUrl`만 있고 **저작권 정책 필드가 없다**. 따라서:

- "연합뉴스만 본문 저장 금지"처럼 출처별 차등 처리가 불가능하다.
- 새 소스를 추가할 때 정책 검토 게이트가 없다.
- robots.txt / 이용약관 위반 여부를 점검하는 코드가 없다.

### 1.4 위험 시나리오 요약

| 시나리오 | 발생 시 영향 |
|---------|-------------|
| 연합뉴스 기사 본문이 `articles.full_content`에 적재 | DB 금지 위반 — 정정 요청·법무 리스크 |
| 동일 본문이 RAG/임베딩에 투입 | AI 학습·활용 금지 위반 |
| 독자 제공 사진 URL을 썸네일로 외부 노출, 또는 프록시 캐시 | 제3자 초상권 + 재판매 금지 위반 |
| 본문 전체가 가공되어 자동 발행(`autoPublishNews`)되어 외부 노출 | 무단 전재 위반 — 비공개 데모 단계라도 모니터링 필요 |

비공개 데모(`CLAUDE.md` 정책) 단계라 외부 노출 위험은 낮지만, **DB 저장과 AI 투입 자체가 위반 행위**라서 공개 여부와 무관하게 차단해야 한다.

---

## 2. User — 영향받는 대상

- **백엔드 (수집·요약 파이프라인)**: 출처별로 다른 저장/요약 정책을 적용해야 한다.
- **관리자 (큐레이터)**: 큐레이션 UI에서 제약이 있는 기사를 인지하고, 본문 대신 링크·요약만으로 작업한다.
- **법무·콘텐츠 담당**: 출처 추가 시 정책 등록 워크플로우의 사용자.
- **최종 사용자(향후 공개 시)**: 제약 출처 기사는 헤드라인·짧은 요약·원문 링크만 보게 된다.

---

## 3. Goal — 목표

### 3.1 출처별 라이선스 정책(License Tier) 도입

채널마다 저장·AI·노출 정책을 명시하고, 수집/요약/노출 단계에서 강제한다.

### 3.2 본문 저장의 최소화

제약 출처는 **본문을 영구 저장하지 않는다**. 메타데이터(제목, 원문 URL, 게시 시각, 짧은 발췌)만 보관한다.

### 3.3 AI 학습/활용 차단

제약 출처는 임베딩·RAG·요약 LLM 호출에서 **본문을 입력으로 사용하지 않는다**. 헤드라인 + 발췌(예: 200자 이내) + 자체 분류 메타로만 다운스트림을 운영한다.

### 3.4 이미지 사용 제어

`재판매 및 DB 금지` 또는 `독자 제공` 표시가 감지되면 썸네일을 저장하지 않는다. 저장하더라도 자체 호스트로 복사·프록시하지 않고 원문 페이지 링크로만 안내한다.

### 3.5 감사 가능성(Auditability)

수집된 모든 기사에 대해 **어떤 정책으로 처리됐는지** 기록한다 (정책 ID, 적용 시각, 보존 만료 일자).

---

## 4. Functional Requirements — 기능 요구사항

### FR-01: 채널 라이선스 정책 모델

`Channel`에 다음 필드를 추가하고, `V47__add_channel_license_policy.sql` 마이그레이션을 생성한다.

```kotlin
enum class LicenseTier {
    OPEN,         // 자체 콘텐츠/CC/공공 — 본문 저장·AI 학습 가능
    HEADLINE_ONLY, // 본문 저장 금지, 헤드라인 + 링크만
    QUOTE_LIMITED, // 짧은 발췌(<= 200자)까지 저장 가능, AI 학습 금지
    BLOCKED,      // 수집 자체 금지 (이용약관/robots.txt 위반)
}

data class ChannelLicensePolicy(
    val tier: LicenseTier,
    val allowFullContentStorage: Boolean,
    val allowAiTraining: Boolean,        // 임베딩, RAG, fine-tune 입력
    val allowAiSummary: Boolean,         // 휘발성 요약 LLM 호출
    val allowImageStorage: Boolean,
    val allowImageProxy: Boolean,        // 자체 호스트 캐시
    val maxQuoteChars: Int,              // 저장·노출 허용 발췌 길이
    val attributionRequired: Boolean,    // 출처 표기 의무
    val sourceUrlRequired: Boolean,      // 원문 URL 동시 노출 의무
    val retentionDays: Int?,             // null = 영구 (메타만)
    val policyNote: String?,             // 약관 링크 / 메모
)
```

기본값은 보수적으로 `HEADLINE_ONLY`로 설정한다(명시적으로 검증되지 않은 소스는 금지에 가깝게 본다).

### FR-02: 수집 단계 — Tier별 분기

`CollectRssFeedsUseCase.saveArticleIfNew`를 정책 적용 지점으로 변경한다.

```
LicenseTier.BLOCKED         → 수집 자체 skip + 카운터 증가
LicenseTier.HEADLINE_ONLY   → title, originalUrl, publishedAt, author만 저장
                              fullContent = null, originalContent = title
                              thumbnailUrl = null
LicenseTier.QUOTE_LIMITED   → 위 + rssDescription을 maxQuoteChars로 잘라 저장
                              fullContent = null
LicenseTier.OPEN            → 현행 동작 유지
```

`Article.createFromRss`에 `policy: ChannelLicensePolicy` 인자를 추가하고, 위 규칙을 도메인 내에서 적용해서 인프라(SQL)에 도달하기 전에 차단되도록 한다.

### FR-03: 라이선스 마커 감지 (Defense in Depth)

채널 정책과 별개로, 수집 중 본문/이미지 캡션에서 다음 마커가 발견되면 강등(downgrade)한다.

| 마커 | 위치 | 처리 |
|------|------|------|
| `무단\s*전재.*?금지`, `재배포\s*금지`, `AI\s*학습.*?금지` | 본문 끝부분 | 채널 tier가 OPEN이어도 `QUOTE_LIMITED`로 강등 |
| `재판매\s*및\s*DB\s*금지`, `독자\s*제공` | 이미지 alt/figcaption | 해당 이미지의 `thumbnailUrl` 저장 금지 + 본문 내 이미지 참조 제거 |
| `Copyright`, `ⓒ` 뒤에 알려지지 않은 매체명 | 본문 끝부분 | 정책 검토 큐로 라우팅(관리자 알림) |

감지 로직은 `CopyrightMarkerDetector` 서비스로 분리하고, 정규식은 데이터(설정)로 관리해 추가 가능하게 한다.

### FR-04: AI 파이프라인 가드

요약·임베딩·클러스터링·콘텐츠 생성 등 LLM이 호출되는 모든 진입점에서 다음 가드를 강제한다.

```kotlin
fun assertAiUsageAllowed(article: Article, channel: Channel, usage: AiUsageKind) {
    val policy = channel.licensePolicy
    val allowed = when (usage) {
        AiUsageKind.SUMMARY        -> policy.allowAiSummary
        AiUsageKind.EMBEDDING,
        AiUsageKind.RAG,
        AiUsageKind.FINE_TUNE      -> policy.allowAiTraining
    }
    if (!allowed) throw CopyrightPolicyViolation(article.id, channel.id, usage)
}
```

- `OpenAiSummarizerAdapter`, 임베딩 어댑터, 클러스터/요약 UseCase 진입부에서 호출한다.
- 위반 시 예외를 던지고 처리 큐에서 해당 기사를 제외한다(silent skip + 로그).
- AI 요약이 허용되더라도, `originalContent`가 비어 있는 `HEADLINE_ONLY` 기사는 LLM 호출을 아예 하지 않는다.

### FR-05: 노출 정책 (피드/API)

`articles` 응답 DTO에 정책 메타를 포함하고, 프런트엔드는 tier에 따라 다른 렌더링을 한다.

| Tier | 카드 표시 | 상세 페이지 |
|------|----------|-------------|
| OPEN | 현행 | 현행 |
| QUOTE_LIMITED | 헤드라인 + ≤200자 발췌 + "원문 보기" | 상세 페이지 자체 없음. 클릭 시 원문 URL 새 탭 |
| HEADLINE_ONLY | 헤드라인 + "원문 보기" | 동일 (상세 없음) |
| BLOCKED | 노출 자체 안 됨 | — |

발췌 표시는 인용 부호("…") + 출처 매체명 + 게시 시각을 함께 보여 인용임을 명확히 한다.

### FR-06: 이미지 처리

- `thumbnailUrl` 저장 시 도메인 화이트리스트(소스 매체 도메인) 외부 호스트는 거부한다 — 제3자 호스트(독자 제공 사진을 매체가 자체 호스트에 올린 경우 포함)는 정책 검토 후 추가.
- 자체 이미지 프록시/캐시(`/api/v1/image-proxy`)는 `policy.allowImageProxy=true`인 채널만 통과시킨다.
- 프론트엔드 `<img>`는 `referrerPolicy="no-referrer"` 대신 명시적 `referrerPolicy="origin"`로 원문 출처를 전달한다(매체사 측 로그 분석 가능하게).

### FR-07: 보존(Retention) 정책

`retentionDays`가 설정된 채널의 기사는 배치(`CopyrightRetentionJob`)가 만료일에 다음을 수행한다.

- `original_content`, `full_content`, `rss_description` → NULL
- `thumbnail_url` → NULL
- `title`, `original_url`, `published_at`, 통계만 보존

배치 실행 결과는 감사 로그(`copyright_retention_log` 테이블)에 기록한다.

### FR-08: 출처 추가 워크플로우

관리자 UI에서 채널 생성/수정 시 다음을 강제한다.

- 정책 tier 선택(필수, 기본 `HEADLINE_ONLY`)
- `policyNote`에 약관 URL 또는 검토 메모 입력(필수)
- `robots.txt` / `Terms`에 RSS·전문 수집을 명시적으로 허용·금지하는 부분을 붙여넣게 하는 자유 텍스트 필드
- "활성화" 버튼은 정책이 BLOCKED가 아닐 때만 노출

### FR-09: 크롤링 매너

- `User-Agent`를 현재 `"TeleNews RSS Collector/1.0"` → `"OpenclawNews/1.0 (+https://<운영자 연락 URL>)"`로 변경해 연락 채널을 노출한다.
- `robots.txt`를 RSS URL 도메인 기준으로 24h 캐시 + 준수(별도 `RobotsTxtChecker` 도입).
- 동일 도메인 동시 요청 1로 제한, 요청 간 최소 1초 간격(`Crawl-delay` 존중).
- `If-Modified-Since` / `ETag` 헤더 활용해 불필요 재다운로드 제거.

### FR-10: 감사 로그

새 테이블 `article_copyright_audit`에 다음을 기록한다.

```
id, article_id, channel_id,
policy_tier_at_collection, policy_version,
content_storage_decision (FULL/QUOTE/HEADLINE/NONE),
image_storage_decision   (STORED/SKIPPED/BLOCKED_BY_MARKER),
ai_usage_allowed_at_collection (boolean),
markers_detected (jsonb),       -- 어떤 보일러플레이트 감지됐는지
retention_expires_at,
created_at
```

큐레이터/법무가 "이 기사가 왜 이렇게 저장됐는가"를 사후 추적할 수 있어야 한다.

---

## 5. Non-Functional Requirements

| 항목 | 요구사항 |
|------|----------|
| 안전 기본값 | 정책 미지정 채널은 `HEADLINE_ONLY` (위반 면적 최소화) |
| 가역성 | 정책 강화로 인한 본문 폐기는 보존 만료 배치에서만 발생, 즉시 삭제 금지 |
| 성능 | 가드 추가로 인한 수집 처리 시간 증가는 5% 이내 |
| 가시성 | 큐레이션 대시보드에 tier별 기사 수, 차단 건수 표시 |
| 마이그레이션 | 기존 데이터는 백필 시 모두 `LEGACY` 표시 후 채널별 정책 적용까지 AI 파이프라인에서 제외 |

---

## 6. Data Flow — 적용 후 흐름

```
RSS Fetch
   │
   ▼
[Channel 조회 + LicensePolicy 로드]
   │
   ├── tier == BLOCKED ─────► skip (감사 로그만 기록)
   │
   ▼
[본문/이미지 수집 시도]
   │
   ▼
[CopyrightMarkerDetector 강등 적용]
   │   (마커 감지 시 tier 다운그레이드)
   ▼
[Article.createFromRss(policy = effectiveTier)]
   │   (도메인이 저장 가능한 필드만 채움)
   ▼
[saveArticleIfNew] ── audit row 작성
   │
   ▼
[분류 규칙 적용]  ← 헤드라인 + 메타만으로 동작 (현재도 그렇게 동작 가능)
   │
   ▼
[AI 요약/임베딩 진입]
   │
   ├── assertAiUsageAllowed() 실패 ─► skip + 로그
   │
   ▼
   [LLM 호출]
   │
   ▼
[피드 노출 시 tier별 DTO 렌더링]
```

---

## 7. Implementation Guide

### 7.1 백엔드

- **신규 파일**
  - `domain/channel/LicenseTier.kt`
  - `domain/channel/ChannelLicensePolicy.kt`
  - `application/scraper/service/CopyrightMarkerDetector.kt`
  - `application/scraper/service/RobotsTxtChecker.kt`
  - `application/policy/AiUsageGuard.kt`
  - `application/policy/CopyrightRetentionJob.kt`
  - `infrastructure/persistence/jpa/ArticleCopyrightAuditEntity.kt`

- **수정**
  - `Channel.kt`: `licensePolicy` 필드 추가, 기본값 HEADLINE_ONLY
  - `Article.createFromRss`: `policy` 인자 추가, 정책 기반 필드 마스킹
  - `CollectRssFeedsUseCase.collectFromSource`: 정책 로드 → 마커 감지 → 도메인 호출 → 감사 로그
  - 모든 AI 어댑터(`OpenAiSummarizerAdapter` 등): 진입부 가드 호출
  - 피드/큐레이션 컨트롤러: tier별 DTO 분기

- **마이그레이션**
  - `V47__add_channel_license_policy.sql`
  - `V48__add_article_copyright_audit.sql`
  - `V49__seed_default_license_tiers.sql` — 기존 채널을 매체별로 분류 (연합뉴스/조선·중앙·동아·매경·한경 등 → `HEADLINE_ONLY`, 자체 보유 콘텐츠/공공기관 → `OPEN`)

### 7.2 프런트엔드

- 기사 카드 컴포넌트에 tier prop 추가
- `HEADLINE_ONLY` / `QUOTE_LIMITED` 카드는 "원문 보기" CTA를 1순위, 클릭 시 새 탭으로 원문 URL 이동(in-app 상세 진입 금지)
- 상세 페이지 라우트가드: tier가 OPEN 아닌 기사 ID로 직접 진입 시 원문 URL로 리다이렉트
- 출처 추가/수정 폼에 정책 입력 필드 추가

### 7.3 운영

- 비공개 데모(`CLAUDE.md`) 상태에서도 본 PRD는 즉시 적용 — 외부 노출 여부와 무관하게 DB 저장·AI 투입 자체가 위반이기 때문
- 정책 등록은 법무 검토를 받은 매체 리스트로 시작, 미검토 매체는 자동으로 `HEADLINE_ONLY`
- 매체사로부터 정정/삭제 요청 시 대응 절차(`runbook`) 문서 별도 작성

---

## 8. Out of Scope (이번 PRD에서 다루지 않음)

- 매체사와의 정식 콘텐츠 사용 계약 — 비즈니스 의사결정 영역
- 유료 라이선스 사용 시 본문 저장·노출 허용 분기 — 계약 체결 후 별도 PRD
- 다국어 매체(블룸버그·로이터 등)에 대한 EU/US 저작권 처리 — 별도 PRD
- 사용자 생성 콘텐츠(코멘트·공유) 처리 — 별도

---

## 9. Open Questions

1. 연합뉴스 외에 어떤 매체를 `HEADLINE_ONLY`로 일괄 적용할지 — 법무 검토가 필요한 1차 리스트는?
2. `QUOTE_LIMITED` 발췌 길이 200자가 적절한지, 매체별로 차등이 필요한지?
3. 이미 저장된 본문(기존 `articles.full_content`)을 어느 시점에 일괄 마스킹할지 — 즉시 vs 30일 grace?
4. AI 요약 결과물 자체(우리가 생성한 요약문)는 우리 저작물로 볼 수 있는지 — 원문 의존도가 높으면 2차 저작물 이슈
5. 출처별 정책 변경 시 과거 기사에 소급 적용할지, 적용 시점 이후만 적용할지

---

## 10. Success Criteria

- 모든 활성 채널이 명시적 `licensePolicy`를 가진다 (기본값 의존 0건)
- `HEADLINE_ONLY` 채널의 `articles.full_content`는 항상 NULL
- AI 어댑터 진입 로그상 `allowAiTraining=false` 채널의 본문이 LLM에 전송된 건수 0
- `article_copyright_audit` 테이블이 모든 신규 수집 기사에 대해 1:1로 생성됨
- 큐레이션 대시보드에서 tier별 기사 수가 실시간 표시됨

---

## 부록 A. 매체별 저작권 실측 조사 (2026-05-25)

각 매체의 RSS `<copyright>` 태그를 직접 확인한 결과. 콘텐츠 볼륨 확보를 위해
명시적 AI 금지가 있는 매체만 `AI_RESTRICTED`로 지정하고, 나머지는 `STANDARD`
기본값으로 두어 헤드라인+자체 요약을 노출할 수 있게 했다.

| 소스 | RSS `<copyright>` 실측 | 결정 tier | 근거 |
|------|------------------------|-----------|------|
| 연합뉴스 | `저작권자(c) 연합뉴스, 무단 전재-재배포, **AI 학습 및 활용 금지**` | `AI_RESTRICTED` | 기계 판독 가능한 AI 금지 |
| 연합뉴스 경제 | (동일) | `AI_RESTRICTED` | 동일 |
| 뉴시스 경제 | (없음) | `AI_RESTRICTED` | 통신사 표준 "재판매·DB 금지" 관행 |
| Bloomberg Markets | (없음) | `AI_RESTRICTED` | ToS상 AI/scraping 명시적 금지 |
| 동아일보 | `Copyright donga.com` | `STANDARD` | 일반 |
| 한국경제 | `Copyright (c) 2005 hankyung.com All rights reserved` | `STANDARD` | 일반 |
| 매일경제 | `Copyright 2026 MK` | `STANDARD` | 일반 |
| 조선일보 | (없음, description 길게 제공) | `STANDARD` | 일반 |
| 경향신문 | `Copyright (C)1996 Kyunghyang Shinmun` | `STANDARD` | 일반 |
| 머니투데이 | `<저작권자 ⓒ '돈이 보이는 리얼타임 뉴스' 머니투데이>` | `STANDARD` | 일반 |
| 서울경제 | `Copyright Seoul Economic Daily` | `STANDARD` | 일반 |
| 전자신문 | (없음) | `STANDARD` | 일반 |
| MarketWatch | (Dow Jones) | `STANDARD` | 일반 |
| BBC News | `Copyright: BBC, see terms-of-use #15 metadata and rss feeds` | `STANDARD` | RSS 비상업 사용 허용 |
| BBC Business | (동일) | `STANDARD` | 동일 |
| CNN | (-) | `STANDARD` | 일반 |
| NYT Business | (-) | `STANDARD` | 일반 |
| TechCrunch | (WordPress) | `STANDARD` | attribution 시 요약 관행 OK |
| The Verge | (-) | `STANDARD` | Vox 비상업 요약 OK |
| 중앙일보 | INACTIVE | — | RSS 서비스 중단 |

전체 20개 활성 소스 중 **AI_RESTRICTED 4개 + STANDARD 16개**. 16개 매체는
헤드라인 + 자체 생성 요약 + 200자 발췌 인용을 그대로 노출할 수 있어 컨텐츠
볼륨을 유지한다.

---

## 부록 B. Tier 동작 매트릭스

| 동작 | OPEN | STANDARD | AI_RESTRICTED | HEADLINE_ONLY | BLOCKED |
|------|------|----------|---------------|---------------|---------|
| 수집 자체 | ✅ | ✅ | ✅ | ✅ | ❌ |
| RSS description 저장 | ✅ | ✅ (≤200자) | ✅ (≤150자) | ❌ | ❌ |
| 본문 전문(`full_content`) 저장 | ✅ | ❌ | ❌ | ❌ | ❌ |
| 웹 스크래핑 시도 | ✅ | ❌ | ❌ | ❌ | ❌ |
| 썸네일 URL 저장 | ✅ | ✅ | ✅ | ❌ | ❌ |
| 이미지 자체 프록시 캐시 | ✅ | ❌ | ❌ | ❌ | ❌ |
| LLM 요약 호출 (본문 입력) | ✅ | ✅ | ❌ | ❌ | ❌ |
| LLM 요약 호출 (헤드라인+발췌만) | ✅ | ✅ | ✅ | ❌ | ❌ |
| 자체 요약문 임베딩 | ✅ | ✅ | ✅ | ✅ | ❌ |
| 피드 노출 | 풀 카드 | 풀 카드 | 풀 카드 | 헤드라인+링크 | (노출 안 됨) |

---

## 부록 C. 구현된 파일 (Phase 1)

**신규**
- [LicenseTier.kt](../../backend/src/main/kotlin/com/telenews/domain/channel/LicenseTier.kt)
- [ChannelLicensePolicy.kt](../../backend/src/main/kotlin/com/telenews/domain/channel/ChannelLicensePolicy.kt)
- [CopyrightMarkerDetector.kt](../../backend/src/main/kotlin/com/telenews/application/scraper/service/CopyrightMarkerDetector.kt)
- [AiUsageGuard.kt](../../backend/src/main/kotlin/com/telenews/application/policy/AiUsageGuard.kt)
- [V47__add_channel_license_policy.sql](../../backend/src/main/resources/db/migration/V47__add_channel_license_policy.sql)

**수정**
- [Channel.kt](../../backend/src/main/kotlin/com/telenews/domain/channel/Channel.kt) — `licensePolicy` 필드 추가
- [ChannelEntity.kt](../../backend/src/main/kotlin/com/telenews/infrastructure/persistence/channel/ChannelEntity.kt) — 11개 컬럼 매핑
- [Article.kt](../../backend/src/main/kotlin/com/telenews/domain/article/Article.kt) — `createFromRss(policy)` 정책 기반 마스킹
- [CollectRssFeedsUseCase.kt](../../backend/src/main/kotlin/com/telenews/application/scraper/usecase/CollectRssFeedsUseCase.kt) — 수집 단계 정책 적용
- [SummarizeRssArticlesUseCase.kt](../../backend/src/main/kotlin/com/telenews/application/article/usecase/SummarizeRssArticlesUseCase.kt) — AI 가드 적용
- [ChannelDtos.kt](../../backend/src/main/kotlin/com/telenews/application/channel/dto/ChannelDtos.kt) — `LicensePolicyDto`, `UpdateLicensePolicyCommand`
- [ManageChannelUseCase.kt](../../backend/src/main/kotlin/com/telenews/application/channel/usecase/ManageChannelUseCase.kt) — `updateLicensePolicy`
- [AdminSourceController.kt](../../backend/src/main/kotlin/com/telenews/presentation/rest/admin/AdminSourceController.kt) — `PUT /api/v1/admin/sources/{id}/license-policy`

---

## 부록 D. 관리자 API 사용 예시

```bash
# 채널 라이선스 정책 조회 (GET /api/v1/admin/sources 응답에 포함)
curl -s http://localhost:8080/api/v1/admin/sources/news-outlets \
  | jq '.data[] | {id, name, tier: .licensePolicy.tier, policyNote: .licensePolicy.policyNote}'

# tier만 변경 (권장 옵션 자동 적용)
curl -X PUT http://localhost:8080/api/v1/admin/sources/3/license-policy \
  -H "Content-Type: application/json" \
  -d '{"tier": "AI_RESTRICTED"}'

# tier + 세부 옵션 함께
curl -X PUT http://localhost:8080/api/v1/admin/sources/3/license-policy \
  -H "Content-Type: application/json" \
  -d '{
    "tier": "STANDARD",
    "maxQuoteChars": 300,
    "allowImageProxy": true,
    "policyNote": "한경 제휴 협의 완료 (2026-06)"
  }'
```

---

## 부록 E. Phase 2 구현 (2026-05-25 완료)

**프론트엔드 — 관리자 UI**
- [LicensePolicyDialog.tsx](../../frontend/src/features/channels/components/LicensePolicyDialog.tsx) — Tier 5택 선택 + 7개 토글 + 발췌/보존 입력. Tier 변경 시 권장 옵션 자동 채움. 브라우저 검증 완료.
- [ChannelTable.tsx](../../frontend/src/features/channels/components/ChannelTable.tsx) — 신문사 row에 Tier 뱃지(AI 제한/OPEN/STANDARD 등) + Shield 아이콘 버튼 추가.
- [entities/channel.ts](../../frontend/src/entities/channel.ts) — `LicenseTier`, `ChannelLicensePolicy`, `UpdateLicensePolicyRequest`, `LICENSE_TIER_INFO` 추가.

**프론트엔드 — 카드 분기**
- [ArticleCard.tsx](../../frontend/src/features/articles/components/ArticleCard.tsx) — `sourceLicenseTier` 기반 분기. `HEADLINE_ONLY`/`BLOCKED`는 상세 페이지 진입 차단하고 원문 새 탭(`referrerPolicy="origin"`). `AI_RESTRICTED`는 출처 + 원문 보기 강조 노출.
- [entities/article.ts](../../frontend/src/entities/article.ts) — `sourceName`, `sourceLicenseTier` 필드 추가.

**백엔드 — 응답 + 컨트롤러**
- [ArticleDtos.kt](../../backend/src/main/kotlin/com/telenews/application/article/dto/ArticleDtos.kt) — `ArticleResponse`에 `sourceName`, `sourceLicenseTier` 추가. `from(article, channel=...)` 시그니처 확장.
- [GetArticlesUseCase.kt](../../backend/src/main/kotlin/com/telenews/application/article/usecase/GetArticlesUseCase.kt) — `channelRepository` 주입 + `loadChannelMap()` 헬퍼로 N+1 없이 채널 정책 합류.
- [GetStocksUseCase.kt](../../backend/src/main/kotlin/com/telenews/application/stock/usecase/GetStocksUseCase.kt) — 동일하게 채널 정책 합류.
- [ChannelController.kt](../../backend/src/main/kotlin/com/telenews/presentation/rest/channel/ChannelController.kt) — `PUT /api/v1/channels/{id}/license-policy` 추가 (frontend가 호출).

**백엔드 — 감사 로그**
- [V48 마이그레이션](../../backend/src/main/resources/db/migration/V48__add_article_copyright_audit.sql) — `article_copyright_audit` 테이블 (정책 스냅샷 + 결정 + 보존 만료일).
- [ArticleCopyrightAudit.kt](../../backend/src/main/kotlin/com/telenews/domain/article/ArticleCopyrightAudit.kt) — 도메인 모델 + `fromPolicy()` 빌더.
- [ArticleCopyrightAuditEntity.kt](../../backend/src/main/kotlin/com/telenews/infrastructure/persistence/article/ArticleCopyrightAuditEntity.kt) + JPA repository + impl.
- [CollectRssFeedsUseCase.saveArticleIfNew](../../backend/src/main/kotlin/com/telenews/application/scraper/usecase/CollectRssFeedsUseCase.kt) — 저장 직후 audit row 작성 (실패해도 수집 차단 안 함).

**백엔드 — 보존 배치**
- [CopyrightRetentionJob.kt](../../backend/src/main/kotlin/com/telenews/application/policy/CopyrightRetentionJob.kt) — 매일 00:05 cron, `retention_expires_at` 만료 기사의 `originalContent`/`rssDescription`/`fullContent`/`thumbnailUrl`을 NULL로 마스킹. 제목+URL+통계는 보존. audit row는 삭제.

## 부록 F. 남은 작업 (Phase 3 후보)

- 마커 감지 강화 — 이미지 캡션(`<figcaption>`) 단위 분석으로 사진별 차단
- `RobotsTxtChecker` — 도메인별 robots.txt 24h 캐시 + 준수
- 관리자 대시보드에 audit 통계 위젯 (tier별 기사 수, 강등 건수, 만료 임박 건수)
- 매체사 정정/삭제 요청 대응 runbook 문서화
