# 기사 카테고리 자동 분류 규칙 — Eval Cases

**작성일**: 2026-03-14  
**관련 PRD**: [article-classification-rules.md](../Docs/prd/article-classification-rules.md)  
**관련 Design**: [article-classification-rules.md](../Docs/design/article-classification-rules.md)

---

## 규칙 CRUD

### Case 1: 키워드 규칙 생성

**Input**: 관리자가 "새 규칙 추가" 버튼 → 키워드 규칙 생성 폼 입력
- 규칙명: "반도체 키워드 분류"
- 유형: KEYWORD
- 테마: 반도체
- 우선순위: 5
- 키워드: "반도체, DRAM, NAND, HBM"
- 매칭 필드: 제목+본문
- 매칭 모드: OR

**Expected Output**:
- HTTP 201 응답
- DB에 category_rules 레코드 생성
- config JSON에 keywords, matchField, matchMode, caseSensitive 포함
- 프론트엔드 규칙 카드 목록에 즉시 추가
- "분류 규칙이 생성되었습니다." 토스트 표시

---

### Case 2: 소스 기반 규칙 생성

**Input**: 관리자가 소스 기반 규칙 생성
- 규칙명: "TechCrunch → IT/기술"
- 유형: SOURCE_BASED
- 테마: IT/기술
- 소스 ID: "3, 7, 12"

**Expected Output**:
- HTTP 201 응답
- config JSON에 sourceIds 배열 포함
- 규칙 카드에 "소스 기반" 아이콘 + 소스 ID 표시

---

### Case 3: 규칙 수정

**Input**: 기존 "경제 키워드 분류" 규칙 수정
- 키워드에 "기준금리" 추가
- 우선순위 10 → 5 변경

**Expected Output**:
- HTTP 200 응답
- keywords 배열에 "기준금리" 추가됨
- priority가 5로 변경됨
- updatedAt 갱신
- matchField, matchMode 등 미변경 필드는 기존값 유지
- "분류 규칙이 수정되었습니다." 토스트 표시

---

### Case 4: 규칙 활성/비활성 토글

**Input**: 활성 상태인 규칙의 Switch 토글 클릭

**Expected Output**:
- HTTP 200 응답
- isActive: true → false 변경
- 규칙 카드가 반투명(opacity-60) 상태로 변경
- Badge가 "비활성"으로 표시
- "분류 규칙 상태가 변경되었습니다." 토스트 표시

---

### Case 5: 비활성 규칙 삭제

**Input**: 비활성 상태인 규칙의 삭제 버튼 → "확인" 클릭

**Expected Output**:
- HTTP 204 응답
- DB에서 규칙 삭제됨
- 기존 article_themes.rule_id → NULL 설정 (FK ON DELETE SET NULL)
- 기존 분류 결과는 보존됨
- 규칙 카드 목록에서 즉시 제거
- "분류 규칙이 삭제되었습니다." 토스트 표시

---

### Case 6: 활성 규칙 삭제 차단

**Input**: 활성 상태인 규칙의 삭제 버튼 클릭

**Expected Output**:
- 삭제 버튼이 disabled 상태
- 삭제 불가 (활성 규칙은 먼저 비활성화 필요)

---

### Case 7: 존재하지 않는 테마로 규칙 생성

**Input**: themeId = 9999인 규칙 생성 요청

**Expected Output**:
- HTTP 404 응답
- errorCode: "THEME_NOT_FOUND"
- message: "테마를 찾을 수 없습니다: 9999"
- 프론트엔드에 에러 토스트 표시

---

### Case 8: 존재하지 않는 규칙 수정/삭제

**Input**: id = 9999인 규칙 수정 또는 삭제 요청

**Expected Output**:
- HTTP 404 응답
- errorCode: "CATEGORY_RULE_NOT_FOUND"
- message: "분류 규칙을 찾을 수 없습니다: 9999"

---

## 분류 실행

### Case 9: 단일 기사 키워드 분류 — 매칭 성공

**Input**: POST /api/v1/admin/classification/classify/42
- 기사 title: "삼성전자 HBM3E 양산 개시, DRAM 시장 선도"
- 활성 규칙: "반도체 키워드 분류" (keywords: ["반도체", "DRAM", "HBM"])

**Expected Output**:
- HTTP 200 응답
- data에 ArticleTheme 1건 (themeId=반도체, taggedBy=RULE, ruleId=규칙ID)
- article_themes 테이블에 레코드 생성
- 해당 규칙의 matchCount가 1 증가
- "아티클 분류가 완료되었습니다." 토스트

---

### Case 10: 단일 기사 — 다중 테마 매칭

**Input**: 기사 title: "삼성전자 반도체 주가 급등, 코스피 상승 견인"
- 활성 규칙 1: "반도체 키워드" (keywords: ["반도체", "삼성전자"])
- 활성 규칙 2: "주식/증권 키워드" (keywords: ["주가", "코스피"])

**Expected Output**:
- data에 ArticleTheme 2건 (반도체 테마 + 주식/증권 테마)
- 각 테마에 대해 별도의 article_themes 레코드 생성
- 양쪽 규칙의 matchCount 각각 1 증가

---

### Case 11: 단일 기사 — 매칭 없음

**Input**: 기사 title: "오늘의 날씨: 전국 맑음"
- 활성 규칙: 경제, 반도체, IT 관련 키워드만 등록

**Expected Output**:
- HTTP 200 응답
- data: 빈 배열 []
- article_themes에 새 레코드 없음

---

### Case 12: 단일 기사 — 동일 테마 중복 방지

**Input**: 이미 "반도체" 테마에 ADMIN 태그로 매핑된 기사에 대해 분류 실행
- 규칙도 "반도체" 테마를 가리킴

**Expected Output**:
- existsByArticleIdAndThemeId → true → 중복 매핑 스킵
- 기존 ADMIN 태그 유지, 새 RULE 태그 생성 안 됨

---

### Case 13: 미분류 기사 일괄 분류

**Input**: POST /api/v1/admin/classification/classify
- DRAFT 상태 기사 50건 존재
- 활성 규칙 12개

**Expected Output**:
- HTTP 200 응답
- totalProcessed: 50
- classified + unclassified = 50
- byTheme: 테마별 분류 건수 합계
- 프론트엔드에 "미분류 기사 일괄 분류가 완료되었습니다. N개 기사 분류됨." 토스트

---

### Case 14: 활성 규칙 없이 일괄 분류

**Input**: 모든 규칙이 비활성인 상태에서 일괄 분류 요청

**Expected Output**:
- HTTP 200 응답
- totalProcessed: 0, classified: 0, unclassified: 0
- byTheme: {} (빈 맵)
- 로그: "활성 분류 규칙 없음 — 일괄 분류 종료"

---

### Case 15: DRAFT 기사 없이 일괄 분류

**Input**: DRAFT 상태 기사가 0건인 상태에서 일괄 분류 요청

**Expected Output**:
- HTTP 200 응답
- totalProcessed: 0, classified: 0, unclassified: 0

---

### Case 16: 재분류 (기존 RULE 태그 덮어쓰기)

**Input**: 이전에 RULE 태그로 "경제" 테마에 분류된 기사를 규칙 변경 후 재분류

**Expected Output**:
- 기존 RULE 태그(경제) 삭제
- 새 규칙에 따라 새로운 RULE 태그 생성
- ADMIN 태그로 수동 분류된 것은 유지

---

## 분류 통계

### Case 17: 분류 통계 조회

**Input**: GET /api/v1/admin/classification/stats

**Expected Output**:
- HTTP 200 응답
- totalRules: 전체 규칙 수
- activeRules: 활성 규칙 수 (≤ totalRules)
- totalClassified: article_themes 전체 카운트
- unclassifiedArticles: 총 기사 수 - totalClassified (≥ 0)
- byTheme: 테마별 ruleCount, classifiedCount 포함

---

## 키워드 매칭 로직

### Case 18: OR 모드 — 하나라도 포함

**Input**: keywords: ["반도체", "DRAM"], matchMode: OR
- 기사 제목: "삼성 DRAM 생산량 증가"

**Expected Output**:
- "DRAM" 포함 → 매칭 성공 (OR이므로 하나만 있어도 OK)

---

### Case 19: AND 모드 — 모두 포함

**Input**: keywords: ["반도체", "DRAM"], matchMode: AND
- 기사 제목: "삼성 DRAM 생산량 증가" (반도체 미포함)

**Expected Output**:
- "반도체" 미포함 → 매칭 실패 (AND이므로 모두 포함 필요)

---

### Case 20: AND 모드 — 모두 포함 성공

**Input**: keywords: ["반도체", "DRAM"], matchMode: AND
- 기사 제목: "삼성 반도체 DRAM 생산량 증가"

**Expected Output**:
- "반도체" 포함 + "DRAM" 포함 → 매칭 성공

---

### Case 21: 대소문자 무시 (caseSensitive: false)

**Input**: keywords: ["AI"], caseSensitive: false
- 기사 제목: "국내 ai 스타트업 투자 증가"

**Expected Output**:
- lowercase 비교: "ai" contains "ai" → 매칭 성공

---

### Case 22: 대소문자 구분 (caseSensitive: true)

**Input**: keywords: ["AI"], caseSensitive: true
- 기사 제목: "국내 ai 스타트업 투자 증가"

**Expected Output**:
- 대소문자 구분: "ai" ≠ "AI" → 매칭 실패

---

### Case 23: TITLE_ONLY 필드 매칭

**Input**: matchField: TITLE_ONLY, keywords: ["반도체"]
- 기사 제목: "삼성전자 실적 발표"
- 기사 본문: "반도체 사업부 호조..."

**Expected Output**:
- 제목에 "반도체" 미포함 → 매칭 실패 (본문은 검사하지 않음)

---

### Case 24: SOURCE_BASED 매칭

**Input**: sourceIds: [3, 7], 기사의 channelId: 7

**Expected Output**:
- channelId 7이 sourceIds에 포함 → 매칭 성공

---

### Case 25: SOURCE_BASED 매칭 실패

**Input**: sourceIds: [3, 7], 기사의 channelId: 10

**Expected Output**:
- channelId 10이 sourceIds에 미포함 → 매칭 실패

---

## 우선순위

### Case 26: 우선순위에 따른 규칙 적용 순서

**Input**:
- 규칙 A: priority=5 (반도체 테마)
- 규칙 B: priority=10 (경제 테마)
- 규칙 C: priority=20 (IT/기술 테마)

**Expected Output**:
- 규칙 A → B → C 순서로 매칭 검사
- 매칭되는 모든 테마에 매핑 (다중 테마)
- 동일 테마에 대해 먼저 매칭된 규칙만 적용

---

## 프론트엔드 UI

### Case 27: 규칙 목록 정상 로딩

**Input**: 분류 규칙 관리 페이지 진입

**Expected Output**:
- 통계 카드: 총 규칙 수, 분류된 아티클 수 표시
- 규칙 카드 그리드 (최대 3열) 렌더링
- 각 카드에 규칙명, 유형 아이콘, 테마명, 우선순위, 활성/비활성 표시
- 키워드 규칙: 키워드 목록, 매칭 필드/모드 표시
- 소스 기반 규칙: 소스 ID 목록 표시

---

### Case 28: 규칙 없는 상태

**Input**: 등록된 규칙이 0개인 상태에서 페이지 진입

**Expected Output**:
- EmptyState 컴포넌트 표시
- "등록된 분류 규칙이 없습니다" 메시지
- "새로운 분류 규칙을 추가하여 뉴스를 자동으로 분류해보세요." 설명

---

### Case 29: 규칙 유형별 아이콘

**Input**: 각 유형의 규칙 카드 렌더링

**Expected Output**:
- KEYWORD: 노란색 Lightbulb 아이콘
- SOURCE_BASED: 파란색 Database 아이콘
- AI_PROMPT: 초록색 Bot 아이콘

---

## Edge Cases

| 상황 | 예상 동작 |
|------|----------|
| 빈 키워드 목록으로 규칙 생성 | 매칭 안 됨 (빈 배열이므로 OR/AND 모두 false) |
| 키워드에 특수문자 포함 | String.contains()로 정확히 매칭 |
| 기사 제목/본문이 null | NPE 없이 빈 문자열로 처리 |
| 매우 긴 키워드 목록 (100개+) | 성능 저하 가능하나 기능 정상 동작 |
| 동시 일괄 분류 요청 | @Transactional로 데이터 정합성 보장 |
| 테마 삭제 시 해당 테마의 규칙 | CASCADE 삭제 (FK 설정) |
| 비활성 규칙 | matches() 메서드에서 즉시 false 반환 |
| 규칙 유형 변경 (수정 시) | 프론트엔드에서 규칙 유형 변경 불가 (Select disabled) |

---

## V6 확충 시드 데이터 검증

### Case 30: SOURCE_BASED 규칙 — 경제 전문 매체

**Input**: 경제 전문 매체(한국경제, 매일경제, CNBC 등) channelId를 가진 기사에 분류 실행

**Expected Output**:
- '경제 전문 매체 소스 분류' 규칙 매칭 (priority 3)
- article_themes에 경제 테마 + taggedBy=RULE 생성
- 기사 내용과 무관하게 소스 기반으로 즉시 매칭

---

### Case 31: SOURCE_BASED 규칙 — IT/기술 전문 매체

**Input**: 전자신문, TechCrunch, The Verge channelId를 가진 기사에 분류 실행

**Expected Output**:
- 'IT/기술 전문 매체 소스 분류' 규칙 매칭 (priority 3)
- article_themes에 IT/기술 테마 + taggedBy=RULE 생성

---

### Case 32: SOURCE_BASED 규칙 — 글로벌 매체

**Input**: BBC News, CNN, Reuters Business channelId를 가진 기사에 분류 실행

**Expected Output**:
- '글로벌 매체 소스 분류' 규칙 매칭 (priority 3)
- article_themes에 글로벌 테마 + taggedBy=RULE 생성

---

### Case 33: SOURCE_BASED + KEYWORD 동시 매칭

**Input**: CNBC(경제 전문 매체)에서 수집된 기사, 제목: "Fed raises interest rates, Wall Street reacts"

**Expected Output**:
- '경제 전문 매체 소스 분류' (priority 3) → 경제 테마 매칭
- '글로벌 영문 핵심 키워드' (priority 12) → 글로벌 테마 매칭 ("Fed", "Wall Street")
- 총 2개 테마에 분류 (경제 + 글로벌)

---

### Case 34: TITLE_ONLY 규칙 — 제목에만 키워드 존재

**Input**: matchField=TITLE_ONLY, keywords=["코스피"]
- 기사 제목: "코스피 3000 돌파, 사상 최고가"
- 기사 본문: "시장 참여자들의 기대감이 높아지고 있다..."

**Expected Output**:
- 제목에 "코스피" 포함 → 매칭 성공

---

### Case 35: TITLE_ONLY 규칙 — 본문에만 키워드 존재 (미매칭)

**Input**: matchField=TITLE_ONLY, keywords=["코스피"]
- 기사 제목: "한국 증시 급등세 지속"
- 기사 본문: "코스피는 전일 대비 2.5% 상승했다..."

**Expected Output**:
- 제목에 "코스피" 미포함 → 매칭 실패 (TITLE_ONLY이므로 본문 미검사)

---

### Case 36: CONTENT_ONLY 규칙 — 본문 전문 용어

**Input**: matchField=CONTENT_ONLY, keywords=["경기동행지수","소비자물가지수"]
- 기사 제목: "한국 경제 현황 보고서"
- 기사 본문: "경기동행지수가 전월 대비 0.3포인트 상승하며..."

**Expected Output**:
- 본문에 "경기동행지수" 포함 → 매칭 성공
- priority 30 (보조 분류)으로 다른 제목 기반 규칙보다 후순위 적용

---

### Case 37: 영문 키워드 caseSensitive=true 매칭

**Input**: keywords=["Bitcoin","Ethereum"], caseSensitive=true
- 기사: "Bitcoin surges past $100K as institutional demand grows"

**Expected Output**:
- "Bitcoin" 대소문자 정확히 일치 → 매칭 성공

---

### Case 38: 영문 키워드 caseSensitive=true 미매칭

**Input**: keywords=["Bitcoin"], caseSensitive=true
- 기사: "비트코인(bitcoin) 시세 급등"

**Expected Output**:
- "bitcoin" ≠ "Bitcoin" (대소문자 구분) → 매칭 실패

---

### Case 39: AND 모드 — 반도체 투자 복합 규칙

**Input**: keywords=["반도체","투자"], matchMode=AND
- 기사: "삼성전자, 반도체 사업에 300조 투자 결정"

**Expected Output**:
- "반도체" 포함 + "투자" 포함 → 매칭 성공

---

### Case 40: AND 모드 — 부분 매칭 실패

**Input**: keywords=["반도체","투자"], matchMode=AND
- 기사: "반도체 공급 부족으로 가격 상승"

**Expected Output**:
- "반도체" 포함 + "투자" 미포함 → 매칭 실패

---

### Case 41: 우선순위 계층 — SOURCE_BASED > TITLE_ONLY > KEYWORD > CONTENT_ONLY

**Input**: 한국경제(경제 전문 매체)에서 수집된 기사
- 제목: "GDP 성장률 3% 달성"
- 본문: "경기동행지수 호조..."

**Expected Output**:
- priority 3: '경제 전문 매체 소스 분류' (SOURCE_BASED) → 경제 매칭
- priority 8: '경제 제목 핵심 키워드' (TITLE_ONLY, "GDP") → 경제 매칭 (중복, 스킵)
- priority 10: '경제 키워드 분류' (TITLE_AND_CONTENT) → 경제 매칭 (중복, 스킵)
- priority 30: '경제 본문 확장 키워드' (CONTENT_ONLY) → 경제 매칭 (중복, 스킵)
- 최종: 경제 테마 1건만 생성 (중복 방지)

---

### Case 42: 전체 시드 데이터 로딩 검증

**Input**: V5 + V6 마이그레이션 실행 후 category_rules 테이블 조회

**Expected Output**:
- 총 30개 레코드
  - KEYWORD 타입: 27개 (V5: 12개 + V6: 15개)
  - SOURCE_BASED 타입: 3개 (V6)
- 모든 규칙의 is_active = true
- 모든 규칙의 match_count = 0
- theme_id 외래키 정합성 유지
- 우선순위 범위: 3 ~ 30

---

### Case 43: SOURCE_BASED config JSON 검증

**Input**: '경제 전문 매체 소스 분류' 규칙의 config JSON 확인

**Expected Output**:
- `{"sourceIds":[...]}` 형태
- sourceIds 배열에 연합뉴스 경제, 한국경제, 매일경제 등 9개 소스 ID 포함
- 모든 ID가 channels 테이블에 존재하는 유효한 ID

---

### Case 44: SOURCE_BASED 규칙이 없는 소스의 기사

**Input**: 조선일보(종합 일간지, SOURCE_BASED 규칙 미포함)에서 수집된 기사
- 제목: "비트코인 1억원 돌파"

**Expected Output**:
- SOURCE_BASED 규칙에 미매칭 (조선일보 ID가 어떤 sourceIds에도 없음)
- KEYWORD 규칙 '암호화폐 제목 핵심 키워드' (priority 8) → 암호화폐 매칭
- KEYWORD 규칙 '암호화폐 키워드 분류' (priority 10) → 암호화폐 매칭 (중복, 스킵)

---

### Case 45: 다중 유형 규칙으로 다중 테마 매칭

**Input**: TechCrunch(IT 전문 매체)에서 수집된 기사
- 제목: "OpenAI raises $6B in new funding round"

**Expected Output**:
- SOURCE_BASED: 'IT/기술 전문 매체 소스 분류' (priority 3) → IT/기술 매칭
- KEYWORD: 'AI 영문 키워드' (priority 12, "OpenAI") → AI 매칭
- KEYWORD: '스타트업 키워드 분류' (priority 15, "투자유치"는 없지만 영문 매칭 없음)
- 최종: IT/기술 + AI 테마 2건 분류

---

## Article.category 자동 업데이트 (Option B)

> 분류 규칙 매칭 시 `Article.category`를 최고 우선순위 매칭 테마의 slug 기반으로 자동 업데이트.
> 이를 통해 프론트엔드 카테고리 탭 필터가 분류 규칙과 연동된다.

### Case 46: 테마 slug → ArticleCategory 매핑 정확성

**Input**: `ArticleCategory.fromThemeSlug()` 호출

**Expected Output**:

| Theme slug | ArticleCategory | 설명 |
|------------|-----------------|------|
| economy | ECONOMY | 직접 매핑 |
| stock | STOCK | 직접 매핑 |
| crypto | CRYPTO | 직접 매핑 |
| real-estate | REAL_ESTATE | 직접 매핑 |
| tech | TECH | 직접 매핑 |
| semiconductor | TECH | 반도체 → IT/기술 |
| ai | TECH | AI → IT/기술 |
| startup | STARTUP | 직접 매핑 |
| energy | OTHERS | 전용 카테고리 없음 |
| bio-health | OTHERS | 전용 카테고리 없음 |
| politics | POLITICS | 직접 매핑 |
| global | GLOBAL | 직접 매핑 |
| unknown-slug | OTHERS | 알 수 없는 slug → 기본값 |

---

### Case 47: RSS 수집 시 Article.category 자동 결정

**Input**: RSS 피드에서 새 기사 수집됨
- 제목: "반도체 공급 부족 해소 전망"
- 활성 규칙: "반도체 키워드 분류" (priority 5, themeId → 반도체, slug=semiconductor)

**Expected Output**:
- `CollectRssFeedsUseCase.classifyArticleByRules()` 호출됨
- article_themes에 반도체 테마 매핑 생성
- `Article.category`가 OTHERS → **TECH**로 업데이트됨
- DB articles 테이블의 category 컬럼 = 'TECH'

---

### Case 48: 다중 테마 매칭 시 최고 우선순위 테마가 category 결정

**Input**: 기사에 2개 규칙이 매칭됨
- 규칙 A: priority=3, 테마=글로벌(slug=global) → GLOBAL
- 규칙 B: priority=10, 테마=경제(slug=economy) → ECONOMY

**Expected Output**:
- article_themes에 글로벌 + 경제 2개 테마 매핑
- `Article.category` = **GLOBAL** (priority 3이 더 높으므로)
- category가 ECONOMY가 아닌 GLOBAL로 설정됨

---

### Case 49: 재분류 시 Article.category 업데이트

**Input**: POST /api/v1/admin/classification/classify/{articleId}
- 기존 category: OTHERS
- 매칭 규칙의 테마 slug: economy

**Expected Output**:
- 기존 RULE 태그 삭제 + 새 태그 생성
- `Article.category`가 OTHERS → ECONOMY로 변경됨
- DB에 즉시 반영

---

### Case 50: 전체 재분류 API (reclassify-all)

**Input**: POST /api/v1/admin/classification/reclassify-all
- 발행(PUBLISHED) + DRAFT 기사 총 2000건
- 활성 규칙 30개

**Expected Output**:
- HTTP 200 응답
- totalProcessed: 2000+
- classified: 1000+ (규칙에 매칭되는 기사 수)
- unclassified: 나머지
- byTheme: 테마별 분류 건수
- 발행 기사의 category도 업데이트됨
- 프론트엔드 카테고리 탭에서 실제 필터링 가능

---

### Case 51: 카테고리 필터로 발행 기사 조회

**Input**: GET /api/v1/articles?category=TECH
- 재분류 후 TECH 카테고리 기사가 40건 존재

**Expected Output**:
- HTTP 200 응답
- totalElements: 40
- data.articles 배열의 모든 항목이 category="TECH"
- 프론트엔드 "IT/기술" 탭에 해당 기사 목록 표시

---

### Case 52: 매칭 없는 기사의 category 유지

**Input**: 어떤 규칙에도 매칭되지 않는 기사에 대해 재분류 실행

**Expected Output**:
- Article.category = OTHERS 유지 (변경 없음)
- article_themes에 새 레코드 없음
- 프론트엔드 "기타" 탭에서 조회 가능

---

### Case 53: 에너지/바이오 테마 매칭 시 category

**Input**: 기사가 에너지 테마(slug=energy)에 매칭됨

**Expected Output**:
- article_themes에 에너지 테마 매핑 생성
- `Article.category` = **OTHERS** (에너지는 전용 ArticleCategory 없음)
- 향후 ArticleCategory에 ENERGY 추가 시 매핑 변경 가능

---

### Case 54: category 변경 없이 동일 카테고리 재분류

**Input**: 이미 category=ECONOMY인 기사에 대해 재분류
- 매칭 규칙의 테마도 경제(slug=economy) → ECONOMY

**Expected Output**:
- `newCategory == article.category` → save 호출 안 됨
- 불필요한 DB 쓰기 방지
- article_themes만 갱신

---

## 분류 통계 정확성

### Case 55: totalClassified는 유니크 기사 수

**Input**: 분류 통계 API 호출 (`GET /api/v1/admin/classification/stats`)
- article_themes 테이블에 3,000개 매핑 행 존재
- 실제 유니크 기사 수: 1,648개 (1:N 매핑으로 한 기사가 여러 테마에 분류)

**Expected Output**:
- `totalClassified` = **1,648** (유니크 기사 수, COUNT(DISTINCT article_id))
- `totalMappings` = **3,000** (전체 테마 매핑 수, 1:N 중복 포함)
- `totalClassified`는 절대 `totalMappings`보다 클 수 없음

---

### Case 56: totalMappings는 테마별 classifiedCount 합산

**Input**: 분류 통계 API 호출

**Expected Output**:
- `totalMappings` = `byTheme.sumOf { classifiedCount }` (테마별 합산과 일치)
- 각 `byTheme[].classifiedCount`는 해당 테마에 매핑된 기사 수 (테마 내에서는 유니크)
- 한 기사가 3개 테마에 매핑되면 3개 테마 각각의 classifiedCount에 1씩 증가

---

### Case 57: unclassifiedArticles 정확성

**Input**: 분류 통계 API 호출
- 전체 기사 수 (DRAFT + SUMMARIZED + PUBLISHED): 2,508건
- 유니크 분류 기사 수: 1,648건

**Expected Output**:
- `unclassifiedArticles` = **860** (전체 - 유니크 분류)
- 음수가 되지 않음 (`coerceAtLeast(0)` 적용)

---

### Case 58: 프론트엔드 통계 카드 표시

**Input**: 분류 규칙 관리 페이지 접속 → 통계 카드 영역 확인

**Expected Output**:
- "분류된 기사" 카드: **1,648** (유니크 기사 수) 표시
- "분류된 기사" 카드 하단: "테마 매핑 3,000건" 서브텍스트 표시
- "미분류 기사" 카드: **860** 표시
- 관리자가 한눈에 "실제 몇 개 기사가 분류되었는지"와 "테마 매핑이 몇 건인지" 구분 가능

---

### Case 59: 신규 기사 수집 후 통계 변화

**Input**: RSS 수집으로 10건의 새 기사 수집 → 그 중 7건이 규칙에 매칭 (총 15개 테마 매핑)

**Expected Output**:
- `totalClassified` += **7** (유니크 신규 분류)
- `totalMappings` += **15** (신규 매핑 건수)
- `unclassifiedArticles` += **3** (미분류 신규)
- 테마별 classifiedCount도 각각 정확하게 증가
