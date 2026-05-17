# 무료 AI(Ollama) 전환 — Eval Cases

**작성일**: 2026-05-17
**버전**: v1.0.0
**관련 PRD**: [20260517-free-ai-only-prd.md](../Docs/prd/20260517-free-ai-only-prd.md) (v1.1.0)
**관련 ADR**: ADR-044 (Ollama 단독 전환), ADR-045 (워밍업 + keep_alive), ADR-046 (CPU 배치 정책 + timeout), ADR-048 (macOS 네이티브 Ollama 채택)

> 📌 본 문서는 Phase 4.10 (OpenAI → Ollama 전환 + macOS 네이티브 Metal GPU 채택) 변경분을
> 운영자가 직접 회귀/에러 검증할 수 있도록 정리한 체크리스트다.
> 각 케이스의 "기대 결과"가 모두 PASS여야 본 변경분이 안전하다고 본다.

---

## 0. 사전 환경 (Prerequisite)

| 항목 | 확인 명령어 | 기대 결과 | PASS |
|------|-----------|----------|:----:|
| Homebrew | `brew --version` | 5.x.x 이상 | ☐ |
| 네이티브 ollama 설치 | `which ollama && ollama --version` | `/opt/homebrew/bin/ollama`, 0.24.x 이상 | ☐ |
| Docker `telenews-ollama` 중지 | `docker ps --filter name=telenews-ollama --format '{{.Status}}'` | 비어있거나 `Exited` | ☐ |
| 네이티브 ollama 데몬 가동 | `brew services info ollama` | `started` | ☐ |
| 포트 11434 점유 (호스트) | `lsof -nP -iTCP:11434 -sTCP:LISTEN` | `ollama` 단일 프로세스 | ☐ |
| 모델 적재 | `ollama list` | `qwen2.5:3b`, `bge-m3:latest` 두 줄 노출 | ☐ |
| `.env` 환경변수 | `grep OLLAMA /Users/junyongsub/snu_eng_study_grade1/.env` | `OLLAMA_CHAT_MODEL=qwen2.5:3b`, `OLLAMA_BASE_URL=http://localhost:11434` | ☐ |
| MySQL/Redis/Kafka | `docker ps --format 'table {{.Names}}\t{{.Status}}'` | telenews-mysql/redis/kafka 모두 healthy | ☐ |

> ❌ 실패 시: 1~3번은 PRD §11.2 가이드대로 재설치, 4~6번은 `brew services restart ollama && ollama pull qwen2.5:3b bge-m3`

---

## 1. Ollama 서버 단독 검증

### Case 1.1: ollama API 헬스
**Input**: `curl -s -o /dev/null -w "%{http_code}\n" http://localhost:11434/api/tags`
**Expected**: `200`
- 실패 시: ollama 데몬 미가동. `brew services start ollama` 재실행
- PASS ☐

### Case 1.2: qwen2.5:3b 한글 요약 (warm)
**Input**:
```bash
curl -s -X POST http://localhost:11434/api/chat \
  -H "Content-Type: application/json" \
  -d '{"model":"qwen2.5:3b","stream":false,"format":"json","keep_alive":"30m",
       "options":{"temperature":0.3,"num_predict":300},
       "messages":[
         {"role":"system","content":"한국 경제 뉴스 요약. JSON {\"title\":\"\",\"summary\":\"\",\"keywords\":[]} 만 출력."},
         {"role":"user","content":"삼성전자가 3분기 영업이익 10.5조원을 기록했다."}
       ]}' | python3 -c "import sys,json;d=json.load(sys.stdin);print(d['message']['content'][:400])"
```
**Expected**:
- 응답 시간 10~20s 이하 (워밍업 후 두 번째 호출 기준 5~12s)
- 출력이 정상 JSON `{title, summary, keywords}` 구조
- 한국어 응답
- PASS ☐

### Case 1.3: bge-m3 임베딩 (1024차원)
**Input**:
```bash
curl -s -X POST http://localhost:11434/api/embed \
  -H "Content-Type: application/json" \
  -d '{"model":"bge-m3","input":"삼성전자 실적 발표"}' \
  | python3 -c "import sys,json;d=json.load(sys.stdin);print('dim=',len(d['embeddings'][0]))"
```
**Expected**: `dim= 1024`, 응답 1초 이내
- PASS ☐

---

## 2. 백엔드 부팅·헬스 검증

### Case 2.1: 백엔드 부팅 성공
**Input**: 백엔드 재시작 (또는 `tail -f /tmp/backend-restart.log`)
**Expected (로그)**:
- `Started TeleNewsApplicationKt in <10>s`
- `Tomcat started on port 8080`
- `Ollama chat 모델 워밍업 시작 model=qwen2.5:3b`
- `Ollama chat 모델 워밍업 완료 model=qwen2.5:3b elapsed=<1500>ms`
- 어떤 `ERROR`/`APPLICATION FAILED` 로그도 없음
- PASS ☐

### Case 2.2: 헬스 엔드포인트
**Input**: `curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/actuator/health`
**Expected**: `200`, 본문 `{"status":"UP"}`
- PASS ☐

### Case 2.3: 워밍업 시간 회귀 검증
**Input**: `grep "워밍업 완료" /tmp/backend-restart.log | tail -1`
**Expected**: `elapsed=<5000>ms` (macOS 네이티브 기준 1초 이내가 정상, 5초 초과 시 모델 미적재 의심)
- PASS ☐

### Case 2.4: Bean 자동 주입 — `@Primary`는 Ollama
**Input**: `grep -E "Adapter|@Primary" /tmp/backend-restart.log | head -5`
**Expected**: 별도 BeanDefinitionOverrideException 없이 부팅. `OllamaSummarizerAdapter`, `OllamaContentRefinerAdapter`, `OllamaContentGeneratorAdapter`가 활성 (충돌 시 부팅 단계에서 실패함)
- PASS ☐

---

## 3. AI 어댑터 동작 검증 — 정상 경로

### Case 3.1: RSS AI 요약 단건 처리
**Input**: 스케줄러 발화 대기 또는 강제 호출
```bash
grep -E "Ollama chat (호출 시작|응답)|RSS AI 요약 완료" /tmp/backend-restart.log | tail -20
```
**Expected**:
- `Ollama chat 호출 시작 model=qwen2.5:3b userLen=<N> maxTokens=600 json=true`
- `Ollama chat 응답 model=qwen2.5:3b elapsed=<14000~36000>ms tokens~<400~700>`
- 동일 사이클 종료 시 `RSS AI 요약 완료: 총=<N>건, 성공=<N>건, 실패=0건`
- PASS ☐

### Case 3.2: 응답 시간 SLA — 평균 ≤ 30s
**Input**:
```bash
grep "Ollama chat 응답" /tmp/backend-restart.log | tail -10 \
  | awk -F"elapsed=" '{print $2}' | awk -F"ms" '{s+=$1;n++} END{print "avg=",s/n,"ms over",n,"calls"}'
```
**Expected**: `avg= 13000~30000 ms` (macOS 네이티브 기준), 최대값도 60s 이하
- PASS ☐

### Case 3.3: 콘텐츠 정제 Layer 1 (`ContentRefiner`)
**Input**: 어드민 UI `/dashboard/contents`에서 "수동 모드"로 기사 3건 선택 → 생성 시작
**Expected**:
- 로그에 `Ollama chat 호출 시작 ... maxTokens=1200` 형태로 한 번 호출
- 콘텐츠 작업 상태가 `REFINING` → `GENERATING` → `COMPLETED` 로 전이
- 생성된 콘텐츠가 `/dashboard/contents/list`에 표시
- 작업 1건당 총 소요 시간 30~120s
- PASS ☐

### Case 3.4: 콘텐츠 생성 Layer 2 (`ContentGenerator`) — TWITTER 포맷
**Input**: Case 3.3에서 `outputFormat=TWITTER` 선택
**Expected**:
- 생성된 트윗 본문이 280자 이내 자동 검증 통과
- DRAFT 상태로 저장 후 승인/반려 가능
- PASS ☐

### Case 3.5: 콘텐츠 생성 Layer 2 — BLOG 포맷
**Input**: Case 3.3에서 `outputFormat=BLOG` 선택
**Expected**:
- 생성된 블로그 글이 `word_count` 검증 통과 (기본 800자 이상)
- title, subtitle, body 분리 저장
- PASS ☐

### Case 3.6: 임베딩 생성 회귀
**Input**: `grep "임베딩 생성 완료" /tmp/backend-restart.log | tail -5`
**Expected**: 1분 사이클마다 `총={N}, 성공={N}, 실패=0` (PENDING 잔량 처리)
- PASS ☐

### Case 3.7: 하이브리드 분류 회귀
**Input**: `grep "하이브리드 분류 스케줄러" /tmp/backend-restart.log | tail -5`
**Expected**: 2분 사이클마다 `classified=<N>, others=<N>, skipped=<N>` 로그 + 백엔드 에러 없음
- PASS ☐

### Case 3.8: 자동 발행 회귀
**Input**: `grep "자동 발행 완료" /tmp/backend-restart.log | tail -5`
**Expected**: 5분 사이클마다 `발행=<N>건, 스킵=<N>건, 실패=0건`. 발행된 기사가 `/` 메인 피드에 노출
- PASS ☐

---

## 4. 에러/Fallback 시나리오 (반드시 한 번씩 수동 재현)

### Case 4.1: Ollama 데몬 다운 → 어댑터 fallback
**Input**:
```bash
brew services stop ollama
# 60초 대기 후 백엔드 로그 관찰
brew services start ollama
```
**Expected**:
- 백엔드 로그에 `Ollama chat 호출 실패 model=qwen2.5:3b: Connection refused` 또는 `Connect timed out` 경고
- `Ollama chat 응답 없음 — fallback 사용 contentType=NEWS` 경고
- 어댑터가 `createFallbackResult()`로 원문 200자 fallback 결과 반환 — **백엔드는 절대 죽지 않음**
- 데몬 복귀 후 다음 사이클부터 정상 처리
- PASS ☐

### Case 4.2: Ollama 응답 시간 초과 (120s timeout)
**Input**: 매우 긴 입력(예: 5000자 이상) + maxTokens 2000으로 강제 호출 (또는 timeout 5초로 임시 변경)
**Expected**:
- 백엔드 로그에 `Ollama chat 호출 실패 ... Read timed out` 경고
- `RestTemplate readTimeout=120s` 가 발동, 그 이상 hang하지 않음
- fallback 결과 반환
- PASS ☐

### Case 4.3: Ollama 응답이 빈 문자열
**Input**: 어댑터 측에서 강제로 `null`/`""` 반환 시나리오 (단위 테스트 또는 수동 mock)
**Expected**:
- `Ollama chat 응답 없음 — fallback 사용 contentType={type}` 경고
- `createFallbackResult()` 호출, 카테고리는 NEWS=OTHERS / 그 외=STOCK, importanceScore 기본값
- PASS ☐

### Case 4.4: JSON 파싱 실패 (모델이 free-text 반환)
**Input**: `format=json` 설정에도 모델이 깨진 JSON을 반환하는 경우
**Expected**:
- `Ollama 응답 파싱 실패 contentType={type}: {msg}` 경고
- `extractJson()`이 `{...}` 부분만 추출 시도 → 실패 시 fallback
- 백엔드 안 죽음
- PASS ☐

### Case 4.5: OpenAI 어댑터 비활성 검증 (잔존 코드 안전성)
**Input**: `grep -E "openAiSummarizer|openAiContentRefiner|openAiContentGenerator" /tmp/backend-restart.log | head -5`
**Expected**:
- 어댑터 자체는 `@Component("openAi*Adapter")`로 등록되지만 `@Primary`가 아니므로 자동 주입 대상이 아님
- `OpenAI API Key not configured` 같은 경고는 표시될 수 있지만, 실제 호출은 발생하지 않음 (포트는 Ollama 어댑터가 점유)
- PASS ☐

### Case 4.6: 데이터베이스 일관성 — fallback 결과로 저장된 기사 추적
**Input**: `keywords` 컬럼이 빈 배열인 RSS 기사 카운트
```sql
SELECT COUNT(*) FROM articles
WHERE source_type = 'NEWS_OUTLET'
  AND status IN ('SUMMARIZED','AUTO_PUBLISHED')
  AND created_at > NOW() - INTERVAL 1 HOUR
  AND (keywords IS NULL OR keywords = '[]' OR JSON_LENGTH(keywords) = 0);
```
**Expected**: 정상 운영에서는 5% 미만. 20% 초과 시 fallback이 너무 자주 트리거되는 것이므로 timeout 또는 모델 다운 의심
- PASS ☐

---

## 5. 성능 / 처리량 검증

### Case 5.1: 시간당 처리량 SLA
**Input**:
```bash
# 1시간 동안 백엔드 운영 후
grep "RSS AI 요약 완료" /tmp/backend-restart.log \
  | awk -F"성공=" '{print $2}' | awk -F"건" '{s+=$1} END{print "총 성공 건수=",s}'
```
**Expected**: **시간당 60건 이상** (사이클당 4건 × 15사이클/시간) — 단, 잔여 큐가 없으면 그 이하일 수 있음
- PASS ☐

### Case 5.2: 워밍업 효과 — 30분 keep_alive 유지
**Input**: 부팅 후 25~30분 idle → 다시 한 건 호출
**Expected**: `elapsed=` 값이 14~25s 사이로 빠르게 응답 (재적재 발생 시 18s+α)
- 30분 초과 시 `keep_alive` 만료로 다음 호출이 5~10s 추가될 수 있음 — 정상
- PASS ☐

### Case 5.3: 메모리 점유율
**Input**: `ps -p $(pgrep -f "ollama serve" | head -1) -o rss=,%mem,command | head -1`
**Expected**: RSS 메모리 ~2~3GB (qwen2.5:3b가 약 2GB) — 워밍업 후 안정
- PASS ☐

### Case 5.4: CPU/GPU 부하 (Metal GPU 활용 확인)
**Input**: 호출 발생 직후 `sudo powermetrics --samplers gpu_power -n 1 -i 1000 2>/dev/null | grep "GPU Power"` 또는 활성 상태 모니터에서 ollama-runner 프로세스 확인
**Expected**: GPU Power 활성 (수 W), CPU 점유율도 모두 100%는 아님 (Metal로 분산)
- PASS ☐

---

## 6. 기능 회귀 — 기존 기능 영향 없음

### Case 6.1: 메인 피드 정상 노출
**Input**: 브라우저로 `http://localhost:3000/` 진입
**Expected**: 기사 카드 무한스크롤 정상, 정렬(최신/추천/인기/중요도) 정상, 콘텐츠 유형 필터 정상
- PASS ☐

### Case 6.2: 어드민 대시보드
**Input**: `/dashboard/feed`, `/dashboard/classification`, `/dashboard/prompts`, `/dashboard/contents` 모두 진입
**Expected**: 페이지 렌더 + API 200 정상. 5XX 없음
- PASS ☐

### Case 6.3: 프롬프트 템플릿 관리 (Phase 4.6)
**Input**: `/dashboard/prompts/SUMMARIZE_NEWS`에서 드라이런 실행
**Expected**:
- 드라이런 호출이 Ollama 경유로 이뤄짐 (OpenAI 키 없어도 정상 동작) ← Phase 4.10 핵심 효과
- `prompt_dry_run_logs`에 1건 INSERT
- PASS ☐

### Case 6.4: 종목 차트 분석 (Phase 3.5)
**Input**: `/analysis` 페이지에서 종목 검색 후 캔들 클릭
**Expected**: 차트 + 뉴스 패널 정상 표시 — AI 기능과 무관하므로 영향 없음
- PASS ☐

### Case 6.5: DART 공시 수집 (Phase 3)
**Input**: `/dashboard/sources`에서 DART 수동 트리거 또는 10분 스케줄 대기
**Expected**: 수집 성공, `disclosure_details` 저장, 자동 요약 정상 동작
- PASS ☐

### Case 6.6: 클러스터링 (Phase 4.8)
**Input**: `grep "클러스터링 완료" /tmp/backend-restart.log | tail -5`
**Expected**: `흡수=<N>, 신규=<N>, 스킵=<N>` 정상 로그. 클러스터 발행 규칙도 정상 발화
- PASS ☐

---

## 7. 문서 / 설정 일관성 검증

### Case 7.1: `.env` 동기화
**Input**: `grep -E "^OLLAMA_" /Users/junyongsub/snu_eng_study_grade1/.env`
**Expected (정확히 일치)**:
```
OLLAMA_BASE_URL=http://localhost:11434
OLLAMA_CHAT_MODEL=qwen2.5:3b
OLLAMA_CHAT_TIMEOUT_SECONDS=120
OLLAMA_CHAT_WARMUP_ENABLED=true
OLLAMA_EMBEDDING_MODEL=bge-m3
```
- PASS ☐

### Case 7.2: `application.yml` 기본값 일치
**Input**: `grep -A2 "ollama:" backend/src/main/resources/application.yml`
**Expected**:
- `chat.model: ${OLLAMA_CHAT_MODEL:qwen2.5:3b}` (기본값 qwen2.5:3b)
- `chat.timeout-seconds: ${OLLAMA_CHAT_TIMEOUT_SECONDS:120}`
- PASS ☐

### Case 7.3: 코드 기본값 일치
**Input**:
```bash
grep -E "model:[a-z]" backend/src/main/kotlin/com/telenews/infrastructure/ai/ollama/*.kt
```
**Expected**: `OllamaChatClient`/`OllamaWarmupRunner`의 `@Value` 기본값이 `qwen2.5:3b` (`gemma3:1b` 흔적 없음)
- PASS ☐

### Case 7.4: agents.md 갱신
**Input**: `grep -E "Phase 4.10|ADR-048" /Users/junyongsub/snu_eng_study_grade1/agents.md`
**Expected**:
- Phase 4.10 행에 `✅ 완료` + `qwen2.5:3b 네이티브 Ollama` 명시
- ADR-048 (macOS 네이티브 Ollama 채택) 행 존재
- PASS ☐

### Case 7.5: PRD v1.1.0 갱신
**Input**: `grep -E "^\| v1.1.0|## 13. 실측" Docs/prd/20260517-free-ai-only-prd.md`
**Expected**: v1.1.0 변경 이력 + 13장(실측 성능) 존재
- PASS ☐

---

## 8. 롤백 시나리오 (사고 발생 시 복구 절차)

### Case 8.1: 즉시 OpenAI 어댑터로 복귀
**Step**:
1. `OpenAiSummarizerAdapter.kt`, `OpenAiContentRefinerAdapter.kt`, `OpenAiContentGeneratorAdapter.kt`의 `@Component` 어노테이션을 `@Component @Primary`로 변경
2. `OllamaSummarizerAdapter.kt` 등의 `@Primary`를 제거
3. `.env`에 유효한 `OPENAI_API_KEY` 설정
4. 백엔드 재시작
**Expected**: 다음 사이클부터 OpenAI 경유 호출 발생, 모든 AI 어댑터 호출이 OpenAI로 라우팅
- PASS ☐

### Case 8.2: Docker ollama로 복귀 (네이티브 ollama 문제 시)
**Step**:
```bash
brew services stop ollama
docker start telenews-ollama
docker exec telenews-ollama ollama pull gemma3:1b
# .env 변경: OLLAMA_CHAT_MODEL=gemma3:1b
# 백엔드 재시작
```
**Expected**: Docker CPU 환경으로 복귀 (단건 100~350s, 실용성 낮지만 동작은 함)
- PASS ☐

### Case 8.3: 모든 AI 기능 일시 비활성
**Step**: `.env`에 `OLLAMA_CHAT_ENABLED=false`
**Expected**: 백엔드는 정상 부팅. 모든 AI 호출이 `Ollama chat disabled` 로그 후 즉시 fallback 결과 반환 → 수집/저장 기능은 유지되지만 요약/생성은 fallback 텍스트로 채워짐
- PASS ☐

---

## 9. 종합 회귀 — 30분 무중단 테스트

### Case 9.1: 30분 백엔드 가동 후 상태 점검
**Expected (모두 PASS)**:
- 백엔드 프로세스 살아있음 (`lsof -i:8080`)
- `/actuator/health` 200
- 로그에 `ERROR` 5개 이하 (정상 운영 노이즈 수준)
- 로그에 `OutOfMemoryError`, `StackOverflowError` 없음
- 메모리 점유 (백엔드 + ollama 합산) 5GB 이하
- `articles.status = 'SUMMARIZED'` 신규 건수 ≥ 20건 (RSS 사이클 ×N)
- PASS ☐

---

## 10. 통과 기준 (Acceptance Criteria)

본 변경분(Phase 4.10 + macOS 네이티브 Ollama 채택)이 **운영 적용 가능**으로 판정되려면 아래 모든 조건을 만족해야 한다.

- [ ] 0~3장 케이스 100% PASS
- [ ] 4장 (Fallback) 최소 4.1, 4.5는 PASS (의도적 데몬 다운에서 백엔드가 죽지 않음을 확인)
- [ ] 5.1 (시간당 60건 이상) PASS
- [ ] 6장 회귀 6.1, 6.2, 6.3 PASS
- [ ] 7장 문서 일관성 7.1, 7.2, 7.4, 7.5 PASS
- [ ] 9.1 30분 가동 테스트 PASS

---

## 변경 이력

| 버전 | 날짜 | 내용 |
|------|------|------|
| v1.0.0 | 2026-05-17 | 최초 작성 — Phase 4.10 + ADR-048 회귀 검증 케이스 (총 40개) |
