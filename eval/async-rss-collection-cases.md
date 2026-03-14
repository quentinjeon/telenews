# 비동기 RSS 수집 — Eval Cases

**작성일**: 2026-03-14  
**관련 PRD**: [async-rss-collection.md](../Docs/prd/async-rss-collection.md)

---

## Case 1: 정상 수집 요청

**Input**: 관리자가 로그인 후 수집하기 버튼 클릭  
**Expected Output**:
- HTTP 202 응답 (1초 이내)
- 응답에 jobId, status: "RUNNING" 포함
- 프론트엔드에 "수집 작업이 시작되었습니다" 토스트 표시

---

## Case 2: 수집 진행 상태 폴링

**Input**: 수집 시작 후 GET /status 반복 호출  
**Expected Output**:
- status: "RUNNING"
- progress.processedSources 값이 점진적으로 증가
- progress.currentSource에 현재 처리 중인 소스명 표시
- 프론트엔드에 진행률 표시

---

## Case 3: 수집 완료 확인

**Input**: 수집 완료 후 GET /status 호출  
**Expected Output**:
- status: "COMPLETED"
- result.totalCollected ≥ 0
- result.totalSkipped ≥ 0
- completedAt 값 존재
- 프론트엔드에 "N건 수집, M건 중복 스킵" 토스트 표시
- 큐레이션 목록 자동 새로고침

---

## Case 4: 중복 수집 요청 차단

**Input**: 수집 진행 중(RUNNING)에 다시 수집하기 버튼 클릭  
**Expected Output**:
- HTTP 409 응답
- 에러 메시지: "이미 RSS 수집이 진행 중입니다"
- 프론트엔드에 경고 토스트 표시

---

## Case 5: 부분 실패 (일부 소스 오류)

**Input**: 20개 소스 중 2개 소스가 HTTP 503 반환  
**Expected Output**:
- status: "COMPLETED" (전체는 성공)
- result.errors 배열에 실패한 소스 정보 2건 포함
- 나머지 18개 소스의 기사는 정상 수집
- 프론트엔드에 "N건 수집, 2건 오류" 토스트 표시

---

## Case 6: 전체 실패 (DB 연결 끊김 등)

**Input**: 수집 도중 DB 연결 오류 발생  
**Expected Output**:
- status: "FAILED"
- 에러 메시지에 실패 원인 포함
- 프론트엔드에 에러 토스트 표시
- 재시도 가능 (수집하기 버튼 다시 클릭 가능)

---

## Case 7: 미인증 사용자 요청

**Input**: 로그인하지 않은 사용자가 수집 API 호출  
**Expected Output**:
- HTTP 401 또는 403 응답
- 로그인 페이지로 리다이렉트

---

## Case 8: 수집 대상 없음

**Input**: 모든 소스의 needsScraping()이 false (최근 수집 완료)  
**Expected Output**:
- 정상 완료 (COMPLETED)
- result.totalCollected = 0
- result.totalSkipped = 0
- 프론트엔드에 "0건 수집, 0건 중복 스킵" 표시

---

## Edge Cases

| 상황 | 예상 동작 |
|------|----------|
| 서버 재시작 후 상태 조회 | IDLE 반환, lastResult = null |
| 수집 완료 후 5분 경과 | IDLE로 자동 전환 |
| 스케줄러 수집과 수동 수집 동시 | 먼저 시작된 쪽이 진행, 후발 요청은 차단 |
| 매우 많은 기사 (1000건+) | 타임아웃 없이 완료, 진행률 표시 |
