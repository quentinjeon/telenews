# 🧪 Test — agents.md

**테스트 프레임워크**: Kotest 5.9.1 + MockK 1.13.16  
**아키텍처 테스트**: ArchUnit 1.3.0  
**통합 테스트**: Testcontainers 1.20.4 (📋 예정)  
**최종 업데이트**: 2026-03-14 (Phase 2.7 — 분류 규칙 Eval 테스트 추가)

---

## 테스트 전략

| 유형 | 프레임워크 | 대상 | 상태 |
|------|-----------|------|------|
| **단위 테스트** | Kotest DescribeSpec | 도메인 엔티티, UseCase, 유틸리티 | ✅ 44개 통과 |
| **Eval 테스트** | Kotest DescribeSpec | 분류 규칙 매칭 로직 (CategoryRule.matches) | ✅ 30+개 |
| **아키텍처 테스트** | ArchUnit + Kotest | 레이어 의존성 방향 검증 | ✅ 3개 통과 |
| **통합 테스트** | Testcontainers + Spring Boot Test | Repository, Controller 통합 | 📋 예정 |
| **API 테스트** | MockMvc + SpringMockK | REST API 엔드포인트 | 📋 예정 |

---

## domain/ — 도메인 엔티티 테스트

### ChannelTest.kt ✅ (12개)

| 테스트 그룹 | 테스트 | 설명 |
|------------|--------|------|
| **createFromUrl** | 유효한 URL → 채널 생성 | `https://t.me/test_channel` → telegramId = `test_channel` |
| | 유효하지 않은 URL → 예외 | `InvalidChannelUrl` 발생 |
| | t.me 형식 파싱 | `crypto_news_kr` 추출 확인 |
| **activate/deactivate** | 비활성 → 활성화 | status = ACTIVE, updatedAt 갱신 |
| | 활성 → 비활성화 | status = INACTIVE |
| **needsScraping** | INACTIVE → false | 비활성 채널은 스크래핑 불필요 |
| | lastScrapedAt null → true | 한 번도 수집 안 한 채널 |
| | 주기 경과 → true | 600초 전 수집 + 300초 주기 |
| | 주기 미경과 → false | 100초 전 수집 + 300초 주기 |

### ArticleTest.kt ✅ (9개)

| 테스트 그룹 | 테스트 | 설명 |
|------------|--------|------|
| **createDraft** | 초안 생성 | status=DRAFT, title="", publishedAt=null |
| **applySummary** | AI 요약 적용 → SUMMARIZED | title, summary, keywords, category 설정 확인 |
| | importanceScore 범위 제한 | 1.5 입력 → 1.0으로 제한 |
| **publish** | SUMMARIZED → PUBLISHED | publishedAt 설정됨 |
| | 이미 PUBLISHED → 예외 | `ArticleAlreadyPublished` |
| | DRAFT → 발행 불가 | `canPublish()` = false |
| **isHighImportance** | ≥ 0.7 → true | 0.8 테스트 |
| | < 0.7 → false | 0.3 테스트 |
| **archive** | 보관 처리 | status = ARCHIVED |

---

## application/ — UseCase 테스트 (MockK)

### ManageChannelUseCaseTest.kt ✅ (8개)

| 테스트 그룹 | 테스트 | Mock 설정 |
|------------|--------|-----------|
| **getAllChannels** | 전체 목록 반환 (2개) | `findAll()` → 2개 채널 리스트 |
| **getChannelById** | 존재하는 채널 반환 | `findById(1)` → 테스트 채널 |
| | 없으면 `ChannelNotFound` | `findById(999)` → null |
| **createChannel** | 새 채널 등록 | `existsByTelegramId()` → false, `save()` → id 할당 |
| | 중복 → `ChannelAlreadyExists` | `existsByTelegramId()` → true |
| **updateChannel** | 이름 수정 | `findById()` → 기존 채널, `save()` → 반환 |
| | 없으면 예외 | `findById(999)` → null |
| **activateChannel** | INACTIVE → ACTIVE | status 변경 확인 |
| **deactivateChannel** | ACTIVE → INACTIVE | status 변경 확인 |
| **deleteChannel** | 삭제 | `deleteById()` 호출 verify |
| | 없으면 예외 | `findById(999)` → null |

---

## infrastructure/ — 인프라 테스트

### JwtTokenProviderTest.kt ✅ (10개)

| 테스트 그룹 | 테스트 | 설명 |
|------------|--------|------|
| **Access Token** | 생성 + 검증 | `isValid()` = true |
| | 사용자명 추출 | `getUsername()` = "admin" |
| | 역할 추출 | `getRole()` = "ADMIN" |
| | 타입 확인 | `getTokenType()` = "access" |
| **Refresh Token** | 생성 | 비어있지 않은 문자열, 유효 |
| | 타입 확인 | `getTokenType()` = "refresh" |
| | 사용자명 추출 | subject 확인 |
| **검증 실패** | 잘못된 토큰 → false | `isValid("invalid.token")` |
| | 빈 문자열 → false | `IllegalArgumentException` catch |
| | 만료된 토큰 → false | expiryMs=0으로 생성 |
| **Claims** | 유효 → Claims 객체 | subject, role, type 확인 |
| | 잘못된 → null | `getClaims("bad.token")` |

---

## architecture/ — 아키텍처 테스트 (ArchUnit)

### ArchitectureTest.kt ✅ (3개)

| 테스트 | 규칙 | 설명 |
|--------|------|------|
| domain → 외부 의존 금지 | `..domain..` ↛ `..application..`, `..infrastructure..`, `..presentation..` | 도메인 순수성 보장 |
| application → 인프라/프레젠테이션 의존 금지 | `..application..` ↛ `..infrastructure..`, `..presentation..` | 유즈케이스 독립성 |
| domain → JPA 어노테이션 금지 | `..domain..` ↛ `jakarta.persistence..` | 프레임워크 비의존 |

---

## eval/ — 분류 규칙 Eval 테스트

### ClassificationRulesEvalTest.kt ✅ (30+개)

| 테스트 그룹 | 테스트 | 설명 |
|------------|--------|------|
| **Case 18-20: OR/AND 모드** | OR 모드 매칭 성공 | 키워드 하나라도 포함 → 매칭 |
| | AND 모드 부분 매칭 실패 | 일부 키워드만 포함 → 미매칭 |
| | AND 모드 모두 포함 성공 | 모든 키워드 포함 → 매칭 |
| **Case 21-22: 대소문자** | caseSensitive=false | 소문자 ai → AI 규칙 매칭 |
| | caseSensitive=true | 소문자 ai ≠ AI 미매칭 |
| **Case 23: TITLE_ONLY** | 제목 미포함 → 미매칭 | 본문에만 있으면 무시 |
| | 제목 포함 → 매칭 | 제목에 키워드 존재 시 매칭 |
| **Case 24-25: SOURCE_BASED** | channelId 포함 → 매칭 | sourceIds에 포함 |
| | channelId 미포함 → 미매칭 | sourceIds에 없음 |
| **Case 26: 우선순위** | priority 정렬 확인 | 숫자 낮은 순서대로 |
| **Case 33-45: V6 시드 검증** | SOURCE_BASED + KEYWORD 동시 매칭 | 다중 테마 시뮬레이션 |
| | TITLE_ONLY 매칭/미매칭 | 제목 vs 본문 |
| | CONTENT_ONLY 매칭/미매칭 | 본문 전문 용어 |
| | 영문 caseSensitive 매칭 | Bitcoin vs bitcoin |
| | AND 모드 복합 규칙 | 반도체+투자 |
| | 우선순위 계층 검증 | SOURCE > TITLE > KEYWORD > CONTENT |
| | 다중 유형 다중 테마 | TechCrunch + OpenAI → IT + AI |
| **Edge Cases** | 빈 키워드 OR/AND | OR: false, AND: true (Kotlin all) |
| | 비활성 규칙 | isActive=false → 항상 false |
| | null sourceId | SOURCE_BASED + null → false |

---

## 📋 예정 테스트

| 테스트 | 유형 | 설명 |
|--------|------|------|
| `ArticleRepositoryIntegrationTest` | 통합 | Testcontainers MySQL + JPA 동작 검증 |
| `ChannelRepositoryIntegrationTest` | 통합 | CRUD + 유니크 제약 테스트 |
| `ArticleControllerTest` | API | MockMvc + SpringMockK로 REST 검증 |
| `AuthControllerTest` | API | 로그인/토큰갱신 API 테스트 |
| `GetArticlesUseCaseTest` | 단위 | 검색/페이지네이션 로직 테스트 |
| `ProcessArticleUseCaseTest` | 단위 | AI 요약 파이프라인 테스트 |
| `ScrapeChannelsUseCaseTest` | 단위 | 스크래핑 + 중복 제거 테스트 |
