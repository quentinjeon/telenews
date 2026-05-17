<!-- 제목 컨벤션: <type>(<scope>): <description>  (예: feat(article): 자동 발행 백필 추가) -->

## 요약 (Summary)
- 무엇을 / 왜 바꿨는지 1~3 문장.
- 관련 PRD/ADR/이슈: #이슈번호, ADR-NNN, `Docs/prd/...`

## 변경 내용 (Changes)
- [ ] 백엔드 코드
- [ ] 프론트엔드 코드
- [ ] DB 마이그레이션 (V번호: `V__`)
- [ ] 인프라/설정
- [ ] 문서 (`agents.md` / PRD / Rule)
- [ ] 테스트 (단위 / 통합 / E2E)

## 영향 범위 (Impact)
- 호환성 깨짐 여부 (Breaking change) :
- 데이터 마이그레이션 필요 여부 :
- 환경변수/시크릿 변경 :
- 운영 배포 시 주의 사항 :

## 테스트 (Test plan)
- [ ] 단위 테스트 추가/수정
- [ ] 로컬 빌드 + 린트 통과 (`./gradlew test ktlintCheck` / `npm run lint && npm run build`)
- [ ] 수동 QA 시나리오 (관련 시 체크리스트 첨부)
- [ ] DB 마이그레이션 staging 적용 결과

## 체크리스트 (Checklist)
- [ ] `agents.md` (또는 해당 폴더 `agents.md`) 최신화
- [ ] PRD/규칙(.mdc) 변경 반영
- [ ] `LOCK.md` 작업 행 정리 (완료 시)
- [ ] 비밀값(.env, API key)이 커밋에 포함되지 않음
- [ ] 새 ADR 필요 시 추가
