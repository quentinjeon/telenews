-- V34__backfill_disclosure_category.sql
-- 공시(DISCLOSURE) 기사들을 "공시" 카테고리로 일괄 전환.
--
-- 배경: 그 동안 공시는 명시적 category 할당 없이 default(OTHERS) 또는 우연한 분류규칙 매칭으로
--        경제/주식 등 일반 카테고리에 섞여 있었음. 신규 ArticleCategory.DISCLOSURE 항목 도입에
--        맞춰 기존 공시를 일괄 재매핑.
--
-- 영향 범위: content_type='DISCLOSURE' 인 모든 articles 행 (수천 건 예상)
-- 멱등성: 반복 실행해도 결과 동일 (이미 DISCLOSURE 인 행은 NO-OP)

UPDATE articles
SET category = 'DISCLOSURE',
    updated_at = CURRENT_TIMESTAMP
WHERE content_type = 'DISCLOSURE'
  AND category <> 'DISCLOSURE';
