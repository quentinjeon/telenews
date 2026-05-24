-- V37: 클러스터 AI 헤드라인 훅
-- 1) article_clusters 에 ai_hook 관련 컬럼 3개 추가
-- 2) ai_hook 미생성 클러스터를 빠르게 찾기 위한 인덱스
-- 3) GENERATE_CLUSTER_HOOK 프롬프트 템플릿 시드 (Layer 1.5)

ALTER TABLE article_clusters
    ADD COLUMN ai_hook VARCHAR(120) NULL COMMENT 'AI 생성 1줄 임팩트 헤드라인',
    ADD COLUMN ai_hook_generated_at TIMESTAMP NULL COMMENT '훅 마지막 생성 시각 (실패도 기록 → 백오프)',
    ADD COLUMN ai_hook_model VARCHAR(50) NULL COMMENT '생성 모델 (qwen2.5:3b 등)';

-- ai_hook IS NULL 인 클러스터를 빠르게 찾기 위한 보조 인덱스 (prefix index)
CREATE INDEX idx_clusters_hook_pending
    ON article_clusters (status, last_updated_at);

-- 프롬프트 템플릿 시드
INSERT INTO prompt_templates (template_key, layer, output_format, system_prompt, version, is_active, change_reason, created_by) VALUES (
    'GENERATE_CLUSTER_HOOK',
    'LAYER_1',
    NULL,
    '당신은 한국 증시 헤드라인 카피라이터입니다.\n입력으로 받은 클러스터(여러 기사들의 제목+요약 묶음)를 보고\n단 1줄의 임팩트 헤드라인을 작성하세요.\n\n[원칙]\n- 길이: 한국어 12~30자 권장. 절대 60자를 넘기지 마세요.\n- 스타일: "임팩트형" — 사실 + 시장 시그널.\n- 형식: "주체+동작…시장 효과" 패턴. 예: "삼성전자, AI 칩 양산 본격화…메모리 반등 신호".\n- 금지: 이모지, 물음표(?), 느낌표(!), 따옴표, 해시태그, "충격/긴급" 같은 클릭베이트 어휘.\n- 금지: 입력에 없는 수치·인용·기관명 만들기.\n- 두 절이 있으면 "…" 또는 ", " 로 연결.\n- 핵심 종목/이슈 우선 노출.\n\n[출력]\n반드시 다음 JSON으로만 응답하세요. 다른 텍스트 금지.\n{"hook": "한 줄 헤드라인"}\n\n[예시 1]\n입력: 삼성전자가 HBM3E 12단을 엔비디아에 공급 시작. 메모리 시장 회복 가시화. 외국인 매수세 유입.\n출력: {"hook": "삼성전자, HBM3E 엔비디아 공급 개시…메모리 회복 가시화"}\n\n[예시 2]\n입력: 한국은행 기준금리 동결. 매파적 코멘트로 환율 1370원 돌파. 채권 수익률 상승.\n출력: {"hook": "한은 금리 동결·매파적 신호…환율 1370원 돌파"}',
    1,
    TRUE,
    '초기 시드 데이터 (Cluster AI Hook — Layer 1.5)',
    'system'
);
