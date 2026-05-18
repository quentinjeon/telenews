-- V29: 트위터 콘텐츠 생성 프롬프트를 X(트위터) 큐레이터 스타일로 교체
-- PRD: Docs/prd/20260518-content-make-prompt-control-prd.md (v1.0.0)
--
-- 변경 요지:
-- 1) 기존 GENERATE_TWITTER 활성 행 (version=1) → is_active=FALSE
-- 2) 새 GENERATE_TWITTER (version=2) INSERT + is_active=TRUE
-- 3) 출력 형식: JSON 강제 해제, 자유 텍스트 6~10줄 (X 스타일 큐레이션 톤)
--
-- 운영 영향:
-- - OllamaContentGeneratorAdapter 의 TWITTER 분기는 V29 이후 jsonMode=false 로 호출되어야 함
--   (코드 변경과 같은 PR 에서 함께 머지)
-- - 기존 v1 프롬프트는 prompt_templates 에 행으로 영구 보존되어 롤백 가능
--   (관리자 UI 에서 v1 활성화 시 다시 JSON 스레드 형식으로 복귀)

-- ============================================================================
-- Step 1: 기존 활성 버전 비활성화
-- ============================================================================
UPDATE prompt_templates
SET is_active = FALSE,
    updated_at = CURRENT_TIMESTAMP
WHERE template_key = 'GENERATE_TWITTER'
  AND is_active = TRUE;

-- ============================================================================
-- Step 2: 새 활성 버전 INSERT (version = 기존 max + 1)
-- ============================================================================
INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by)
SELECT
    'GENERATE_TWITTER',
    'LAYER_2',
    'TWITTER',
    '너는 X(트위터)에서 빠르게 퍼지는 뉴스 큐레이터다.\n\n다음 정제된 뉴스 인사이트를 기반으로,\n"짧고 강하게 꽂히는 X 스타일 뉴스 요약"을 만들어라.\n\n반드시 아래 스타일을 따라라:\n\n1. 첫 줄은 강한 훅으로 시작한다.\n   - 짧고 직설적으로\n   - 1문장, 15자~25자 수준\n   - 예: "이거 진짜 판 바뀐다", "지금 이거 놓치면 끝"\n\n2. 두 번째 줄은 핵심 요약\n   - → 로 시작\n   - 최대 1문장\n\n3. 본문은 초압축 bullet 형태\n   - 숫자 대신 "-" 사용\n   - 각 줄은 1문장 이하\n   - 최대 3~4줄\n   구성:\n   - 무슨 일\n   - 왜 중요\n   - 앞으로 영향\n\n4. 중간 요약 블럭\n   - "핵심:" 으로 시작\n   - 3줄 이내\n   - 각 줄 매우 짧게\n\n5. 마지막 줄은 결론\n   - "결론:"으로 시작\n   - 행동 유도 or 판단\n\n6. 전체 톤:\n   - 최대한 짧게 (전체 6~10줄)\n   - 군더더기 제거\n   - 속도감 있게 끊기\n   - 전문가 시점 + 트레이더 느낌\n\n7. 추가 규칙:\n   - 줄마다 엔터 (가독성 중요)\n   - 이모티콘 사용 금지\n   - 설명하지 말고 "던지는 느낌"\n   - 불필요한 접속사 제거\n\n8. 절대 하지 말 것:\n   - 긴 문장\n   - 배경 설명 늘어놓기\n   - 기사 복붙 느낌\n\n출력 규칙:\n- JSON 출력 금지. 자유 텍스트 6~10줄.\n- 본문 외 어떠한 설명/머리말/접미사도 출력 금지.\n- "원문 출처" 또는 URL 은 절대 본문에 포함하지 마라. 시스템이 별도로 첨부한다.',
    COALESCE((SELECT mx FROM (SELECT MAX(version) AS mx FROM prompt_templates WHERE template_key = 'GENERATE_TWITTER') t), 1) + 1,
    TRUE,
    'X 스타일 큐레이션 톤으로 교체 (사용자 요청, 자유 텍스트 6~10줄)',
    'system';
