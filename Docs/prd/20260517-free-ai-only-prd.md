# 📄 PRD: 무료 AI(Ollama) 전면 적용

**작성일**: 2026-05-17
**버전**: v1.1.0
**기획자**: TeleNews AI 인프라
**관련 ADR**: ADR-044 (Ollama 단독 전환), ADR-045 (모델 워밍업 + keep_alive), ADR-046 (CPU 배치 사이즈 정책), ADR-047 (macOS 네이티브 Ollama 채택)

---

## 1. 개요 (Overview)

### 1.1 문제 정의
- 현재 AI 요약(OpenAI GPT-4o-mini), 콘텐츠 정제(Layer 1), 콘텐츠 생성(Layer 2)이 모두 OpenAI API에 의존
- OPENAI_API_KEY 미설정 또는 결제 한도 도달 시 모든 AI 기능이 fallback(원문 200자)으로 떨어져 품질 급락
- 비용·과금 부담으로 사용자가 “무료 AI만 사용” 요구

### 1.2 해결 목표
- 모든 LLM 호출을 **로컬 Ollama(무료)** 로 전환
- 임베딩(bge-m3)과 동일한 인프라(Ollama HTTP API) 재활용
- OpenAI 어댑터는 **Fallback/디스크 보존**용으로만 남기되, 빈 충돌 없이 비활성

### 1.3 기대 효과
- API 사용료 0원
- 외부 의존성 제거 → 네트워크 단절·rate-limit 영향 없음
- 한국어 응답 품질 일정 수준(qwen2.5 계열) 확보
- 모든 프롬프트는 기존 PromptTemplateLoader 그대로 사용 → 무중단 전환

---

## 2. 솔루션 비전

```
┌──────────────────────────────────────────────────────┐
│  AiSummarizerPort / ContentRefinerPort / GeneratorPort│
└──────────────────┬───────────────────────────────────┘
                   │ @Primary
                   ▼
┌──────────────────────────────────────────────────────┐
│  OllamaSummarizerAdapter / Refiner / Generator       │
│  - 공통: OllamaChatClient (HTTP /api/chat)          │
│  - JSON 모드(format=json)                            │
│  - keep_alive=30m                                    │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
            ┌──────────────┐
            │ Ollama 서버  │
            │ qwen2.5:1.5b │ (chat — 무료)
            │ bge-m3       │ (embedding — 무료, 기존)
            └──────────────┘
```

---

## 3. 사용자 페르소나 & 시나리오

| 페르소나 | 시나리오 |
|---------|---------|
| 운영 관리자 | API 키 없이 백엔드 부팅만으로 AI 요약·콘텐츠 생성이 동작해야 함 |
| 큐레이터 | 자동 요약된 기사가 적절한 카테고리·감성·중요도로 분류돼 큐레이션 페이지에 정상 표시 |
| 외부 채널 운영자 | 콘텐츠 만들기 마법사에서 트위터 스레드/블로그 마크다운이 한국어로 자연스럽게 생성 |

---

## 4. 핵심 기능 정의

### 4.1 OllamaChatClient (공통)
- `POST {baseUrl}/api/chat`
- 입력: `model`, `messages[]`, `format`(json), `options`(num_predict, temperature, num_ctx, keep_alive)
- 응답: `message.content` 문자열
- 실패 시 `null` 반환 → 어댑터별 Fallback

### 4.2 OllamaSummarizerAdapter
- `AiSummarizerPort` 구현 (@Primary)
- content_type별 프롬프트(NEWS/DISCLOSURE/RESEARCH) → PromptTemplateLoader 사용
- JSON 응답 → AI-OUTPUT 스키마 매핑(`title`, `summary`, `keywords`, `category`, `importanceScore`, `sentiment`, `stockTags`, `disclosureType`, `targetPrice`, `investmentOpinion`)

### 4.3 OllamaContentRefinerAdapter (Prompt Layer 1)
- `ContentRefinerPort` 구현 (@Primary)
- 입력: ContentJobSource 리스트 → core_message + key_points JSON 출력

### 4.4 OllamaContentGeneratorAdapter (Prompt Layer 2)
- `ContentGeneratorPort` 구현 (@Primary)
- OutputFormat별 프롬프트 분기(TWITTER/BLOG/NEWSLETTER/REPORT)
- 트위터 280자 검증, 블로그 word_count 검증 유지

### 4.5 OllamaWarmupRunner
- `ApplicationReadyEvent` 트리거
- 부팅 후 `num_predict=1` 짧은 호출로 모델 메모리 적재(cold-start 회피)
- 30분 keep_alive → 30분 무호출 시 메모리 해제

### 4.6 OpenAI 어댑터 (선택적 Fallback)
- `@Component("openAiSummarizerAdapter")` 등 qualifier 명시
- 기본 주입 대상에서 제외(빈 충돌 방지)
- API 키 설정 시에도 `@Primary` Ollama가 우선 사용
- 향후 Ollama 장애 시 수동 fallback 가능하도록 코드 잔존

---

## 5. 설정 (application.yml + 환경변수)

```yaml
ollama:
  embedding:
    base-url: ${OLLAMA_BASE_URL:http://localhost:11434}
    model: ${OLLAMA_EMBEDDING_MODEL:bge-m3}
    dimensions: 1024
  chat:
    enabled: ${OLLAMA_CHAT_ENABLED:true}
    base-url: ${OLLAMA_BASE_URL:http://localhost:11434}
    model: ${OLLAMA_CHAT_MODEL:qwen2.5:1.5b}
    timeout-seconds: 120
    warmup-enabled: ${OLLAMA_CHAT_WARMUP_ENABLED:true}
```

### 권장 환경별 모델
| 환경 | 모델 | 응답속도(실측) | 비고 |
|------|------|---------------|------|
| Docker(CPU only, x86_64) | `gemma3:1b` | 토큰당 ~2s, 단건 100~350s | 기본값. macOS Docker Desktop은 Metal GPU 미지원 → 실용성 낮음 |
| **macOS 네이티브 ollama (권장)** | `qwen2.5:3b` 또는 `gemma3:4b` | 토큰당 30~80ms, 단건 1~5s | `brew install ollama && ollama serve` 후 Docker 컨테이너 중지 |
| 서버 GPU(NVIDIA) | `qwen2.5:7b`+ | 1~3s/건 | `--gpus all` Docker 옵션 |

### macOS 네이티브 Ollama 전환 가이드 (강력 권장)
```bash
# 1) 호스트에 네이티브 ollama 설치
brew install ollama
brew services start ollama   # 또는 ollama serve &

# 2) 모델 다운로드
ollama pull qwen2.5:3b
ollama pull bge-m3

# 3) Docker 컨테이너 ollama 중지 (포트 충돌 방지)
docker stop telenews-ollama

# 4) 백엔드는 그대로 OLLAMA_BASE_URL=http://localhost:11434 사용
#    품질↑를 위해 .env 또는 환경변수에:
export OLLAMA_CHAT_MODEL=qwen2.5:3b
#    백엔드 재시작
```

---

## 6. 처리 정책

### 6.1 배치 사이즈 축소
- AI 요약 스케줄러: `processArticleUseCase.processUnprocessedMessages(batchSize=3)` (이전 10)
- RSS 요약 스케줄러: `summarizeRssArticlesUseCase.processDraftRssArticles(batchSize=5)` (이전 20)
- 임베딩(bge-m3) 배치는 60 그대로 유지 (임베딩은 빠름)

### 6.2 호출 옵션
- `keep_alive: "30m"` → 모델 메모리 상주
- `format: "json"` → JSON 모드 강제 (구조화 응답)
- `num_predict: 800` (요약) / `1200` (정제) / `2500` (생성)
- `num_ctx: 4096`

### 6.3 Fallback 정책
- Ollama 응답이 null/빈문자열/JSON파싱 실패 → 어댑터별 fallback (원문 일부 + 기본 카테고리)
- 시스템 중단 없음, 로그 WARN만 기록

---

## 7. 영향 받는 파일

### Backend (신규)
- `infrastructure/ai/ollama/OllamaChatClient.kt`
- `infrastructure/ai/ollama/OllamaSummarizerAdapter.kt` (@Primary)
- `infrastructure/ai/ollama/OllamaContentRefinerAdapter.kt` (@Primary)
- `infrastructure/ai/ollama/OllamaContentGeneratorAdapter.kt` (@Primary)
- `infrastructure/ai/ollama/OllamaWarmupRunner.kt`

### Backend (수정)
- `infrastructure/ai/OpenAiSummarizerAdapter.kt` → `@Component("openAiSummarizerAdapter")`
- `infrastructure/ai/content/OpenAiContentRefinerAdapter.kt` → `@Component("openAiContentRefinerAdapter")`
- `infrastructure/ai/content/OpenAiContentGeneratorAdapter.kt` → `@Component("openAiContentGeneratorAdapter")`
- `infrastructure/scheduler/ScrapingScheduler.kt` (배치 사이즈 축소 3 / 5)
- `resources/application.yml` (`ollama.chat.*` 추가)

### 변경 없음(기존 호환)
- 모든 PromptTemplate (DB seed V20 그대로 사용)
- PromptTemplateLoader (Redis → DB → 코드 fallback 3단계)
- AiSummarizerPort / ContentRefinerPort / ContentGeneratorPort 시그니처

---

## 8. 마일스톤

| 단계 | 작업 | 상태 |
|------|------|------|
| M1 | Ollama 모델 다운로드(qwen2.5:1.5b, 3b) | ✅ |
| M2 | OllamaChatClient + 3개 어댑터 구현 | ✅ |
| M3 | OpenAI 어댑터 qualifier 분리(빈 충돌 방지) | ✅ |
| M4 | 워밍업 러너 + keep_alive 설정 | ✅ |
| M5 | application.yml + 스케줄러 배치 조정 | ✅ |
| M6 | 컴파일·재기동·실제 요약 동작 검증 | 🔧 진행 중 |
| M7 | agents.md + PRD 갱신 | 🔧 진행 중 |

---

## 9. 성공 지표 (KPI)
- AI 요약 fallback("OpenAI API 키 미설정" WARN) 발생률 **0%**
- 요약 성공률(`articles.status = SUMMARIZED` 비율) **≥ 95%**
- 한국어 카테고리 정확도(샘플 100건 검수) **≥ 80%**
- Ollama 호출 평균 응답시간 ≤ 30s (Docker CPU) / ≤ 5s (네이티브 Ollama)
- 비용: $0 (OpenAI 호출 0건)

---

## 10. 리스크 & 대응

| 리스크 | 영향 | 대응 |
|---------|------|------|
| Docker CPU 환경에서 느린 응답 | 큐 적체 | 배치 사이즈 축소(3,5) + keep_alive + 워밍업 + 권장: 네이티브 ollama로 전환 |
| 작은 모델(1.5b)의 한국어 품질 한계 | 분류 오류 | content_type별 프롬프트 정교화, 향후 3b/7b로 상향 |
| Ollama 컨테이너 다운 | 전체 AI 중단 | 어댑터별 fallback(원문 일부) + WARN 로그, OpenAI 어댑터로 수동 전환 옵션 유지 |
| 모델 메모리 해제 후 첫 호출 5분 | 사용자 대기 | warmup-enabled=true 로 부팅 워밍업 + 30분 keep_alive |

---

## 11. 운영 매뉴얼

### 11.1 모델 변경
```bash
# 더 큰 모델로 상향
docker exec telenews-ollama ollama pull qwen2.5:3b
# .env 또는 환경변수
export OLLAMA_CHAT_MODEL=qwen2.5:3b
# 백엔드 재시작
```

### 11.2 네이티브 ollama로 전환(macOS)
```bash
brew install ollama
ollama serve &        # 11434 포트
ollama pull qwen2.5:3b bge-m3
# 백엔드는 그대로 OLLAMA_BASE_URL=http://localhost:11434 사용
docker stop telenews-ollama   # 컨테이너 중지
```

### 11.3 모니터링
- `GET /actuator/health` → 백엔드 헬스
- 백엔드 로그: `Ollama chat 응답 model=qwen2.5:1.5b elapsed=Xms`
- Ollama: `docker stats telenews-ollama` (CPU·메모리)

---

## 12. 변경 이력

| 버전 | 날짜 | 내용 |
|------|------|------|
| v1.0.0 | 2026-05-17 | 초안 — OpenAI → Ollama 전면 전환 |
| v1.1.0 | 2026-05-17 | macOS 네이티브 Ollama(Metal GPU) 채택 + 실측 성능 반영 (워밍업 791ms, RSS 요약 26~36s/건). 기본 모델 `qwen2.5:3b`로 상향. 스케줄러 batchSize 조정(텔레그램 AI 처리 3, RSS 요약 4). OllamaSummarizerAdapter 입력 상한 3000자/maxTokens 600 으로 상향. timeout 120s. |

---

## 13. 실측 성능 (2026-05-17, M1 macOS 네이티브 Ollama 0.24.0, qwen2.5:3b)

### 13.1 curl 직접 호출

| 시나리오 | 입력 | maxTokens | 응답 시간 |
|---------|------|-----------|-----------|
| 콜드 워밍업 (`hi` 1토큰) | 1자 | 1 | **18.1s** (모델 적재 포함) |
| 한글 요약 1회 (warm) | 137자 | 300 | **9.1s** |
| 한글 요약 2회 (warm) | 137자 | 300 | **12.2s** |
| bge-m3 임베딩 | 17자 | — | **0.21s** (1024차원) |

### 13.2 백엔드 실 호출 (스케줄러 발화 직후)

| 호출 | 입력 | 출력 토큰 | 응답 시간 |
|------|------|-----------|-----------|
| `OllamaWarmupRunner` (1토큰) | 1자 | 1 | **0.79s** |
| RSS AI 요약 #1 | 722자 | ~515 | **26.78s** |
| RSS AI 요약 #2 | 845자 | ~613 | **36.11s** |

### 13.3 환경별 비교

| 환경 | 모델 | 단건 응답 | 비고 |
|------|------|-----------|------|
| Docker (CPU only, M1 호스트) | gemma3:1b | 100~350s | Metal GPU 미지원 |
| **macOS 네이티브 (현재)** | **qwen2.5:3b** | **5~36s** | Metal GPU 가속 — **3~10배 향상** |
| 서버 GPU(NVIDIA, 미적용) | qwen2.5:7b | 1~3s | 향후 운영 검토 |

### 13.4 운영 권고
- 2분 사이클 스케줄러 배치 사이즈 권장: RSS 요약 4건/사이클, 텔레그램 AI 처리 3건/사이클
- 시간당 ~120~180 건 안정 처리 가능 (사이클 × 배치)
- 응답 시간 변동성: 입력 길이 < 2000자 + 출력 600 토큰 기준 25~40s 사이로 안정
- 모델 keep_alive=30m 유지로 콜드 스타트 제거
