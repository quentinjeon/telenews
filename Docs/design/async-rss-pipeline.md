# 비동기 RSS 수집 파이프라인 — Design

**버전**: v1.0.0  
**작성일**: 2026-03-14  
**관련 PRD**: [async-rss-collection.md](../prd/async-rss-collection.md)

---

## Data Flow

```
[관리자]
   │
   ├── POST /api/v1/admin/rss/collect
   │         │
   │         ▼
   │   ┌─────────────────────────────┐
   │   │ AdminRssController          │
   │   │ - 이미 수집 중이면 409 응답  │
   │   │ - 새 Job 생성 → jobId 즉시  │
   │   │   반환 (202 Accepted)       │
   │   └────────────┬────────────────┘
   │                │ @Async
   │                ▼
   │   ┌─────────────────────────────┐
   │   │ RssCollectionJobService     │
   │   │ - Job 상태: RUNNING         │
   │   │ - 각 소스별 RSS fetch       │
   │   │ - 기사 본문 스크래핑         │
   │   │ - 결과 집계                  │
   │   │ - Job 상태: COMPLETED/FAILED│
   │   └─────────────────────────────┘
   │
   ├── GET /api/v1/admin/rss/collect/status
   │         │
   │         ▼
   │   ┌─────────────────────────────┐
   │   │ 현재 Job 상태 조회           │
   │   │ - status (IDLE/RUNNING/     │
   │   │   COMPLETED/FAILED)         │
   │   │ - progress (처리 소스 수)    │
   │   │ - result (수집/중복/오류)    │
   │   └─────────────────────────────┘
   │
   ▼
[프론트엔드]
   - 수집 요청 → 즉시 "수집 시작됨" 토스트
   - 3초 간격 폴링으로 상태 확인
   - RUNNING → 프로그레스 표시
   - COMPLETED → 결과 토스트 + 목록 새로고침
   - FAILED → 에러 토스트 + 재시도 가능
```

---

## API

### POST /api/v1/admin/rss/collect

**역할**: 비동기 RSS 수집 작업 트리거

**요청**: 없음 (body 없음)

**응답** (202 Accepted):
```json
{
  "success": true,
  "data": {
    "jobId": "rss-collect-1710000000",
    "status": "RUNNING",
    "message": "RSS 수집 작업이 시작되었습니다."
  }
}
```

**에러 응답** (409 Conflict):
```json
{
  "success": false,
  "error": {
    "code": "COLLECTION_ALREADY_RUNNING",
    "message": "이미 RSS 수집이 진행 중입니다."
  }
}
```

### GET /api/v1/admin/rss/collect/status

**역할**: 현재 수집 작업 상태 조회

**응답** (200 OK):
```json
{
  "success": true,
  "data": {
    "jobId": "rss-collect-1710000000",
    "status": "RUNNING",
    "startedAt": "2026-03-14T10:00:00Z",
    "completedAt": null,
    "progress": {
      "totalSources": 20,
      "processedSources": 12,
      "currentSource": "TechCrunch"
    },
    "result": null
  }
}
```

**완료 시 응답**:
```json
{
  "success": true,
  "data": {
    "jobId": "rss-collect-1710000000",
    "status": "COMPLETED",
    "startedAt": "2026-03-14T10:00:00Z",
    "completedAt": "2026-03-14T10:02:30Z",
    "progress": {
      "totalSources": 20,
      "processedSources": 20,
      "currentSource": null
    },
    "result": {
      "totalCollected": 150,
      "totalSkipped": 300,
      "errors": ["[SBS 뉴스] HTTP 503 응답"]
    }
  }
}
```

**수집 중이 아닐 때 응답**:
```json
{
  "success": true,
  "data": {
    "status": "IDLE",
    "lastResult": { ... }
  }
}
```

---

## DB

**DB 변경 없음.**

이 기능은 인메모리 상태 관리로 구현한다.

- `RssCollectionJobService`가 `AtomicReference<RssCollectionJob>`으로 현재 작업 상태를 관리
- 서버 재시작 시 상태 초기화 (IDLE)
- 작업 이력 영구 저장이 필요해지면 별도 테이블 추가 검토

---

## Workflow

### 상태 전이

```
IDLE ──(수집 요청)──→ RUNNING ──(성공)──→ COMPLETED ──(5분 후)──→ IDLE
                        │
                        └──(실패)──→ FAILED ──(재시도 or 5분 후)──→ IDLE/RUNNING
```

### 상태 정의

| 상태 | 설명 |
|------|------|
| `IDLE` | 수집 중이 아님. 새 수집 요청 가능 |
| `RUNNING` | 수집 진행 중. 새 수집 요청 차단 (409) |
| `COMPLETED` | 수집 완료. 결과 조회 가능. 5분 후 IDLE로 자동 전환 |
| `FAILED` | 수집 실패. 에러 정보 조회 가능. 재시도 가능 |

### 스케줄러와의 관계

- 기존 `ScrapingScheduler.scheduleRssCollection()`도 이 Job 서비스를 통해 수집
- 수동 수집과 스케줄러 수집이 충돌하지 않도록 동일한 잠금(lock) 사용

---

## Failure Handling

| 실패 유형 | 처리 방식 |
|-----------|----------|
| 개별 소스 RSS fetch 실패 | 해당 소스만 건너뛰고 다음 소스 계속 처리. errors 배열에 기록 |
| 개별 기사 본문 스크래핑 실패 | RSS 요약만 사용. 로그 기록 |
| 전체 수집 예외 (예: DB 연결 끊김) | Job 상태를 FAILED로 전환. 에러 메시지 기록. 재시도 가능 |
| 동시 수집 요청 | 409 응답으로 차단 |
| 서버 재시작 중 수집 진행 중이었을 경우 | 상태 자동 초기화 (IDLE). 데이터 유실 없음 (이미 저장된 기사는 DB에 있음) |

### 재시도 정책

- 수동 재시도: 사용자가 다시 "수집하기" 버튼 클릭
- 자동 재시도: 없음 (스케줄러가 주기적으로 수집하므로 자연스럽게 재시도됨)
