-- V39: 기존 disclosure_details 의 impact_level / impact_direction 백필
-- DisclosureTypeWeights.kt 와 동일한 매핑을 SQL 로 재현 (NULL 인 행에만 적용 — 신규 행은 애플리케이션에서 채움)

UPDATE disclosure_details
SET impact_level = CASE
        WHEN disclosure_type IN ('합병/분할', '공개매수', '최대주주변경', '증자') THEN 'HIGH'
        WHEN disclosure_type IN ('자사주', '실적공시', '주요사항', '전환증권', '배당', '정정공시') THEN 'MEDIUM'
        WHEN disclosure_type IN ('감사보고서', '정기보고서', '기타') THEN 'LOW'
        ELSE NULL
    END
WHERE impact_level IS NULL
  AND disclosure_type IS NOT NULL;

UPDATE disclosure_details
SET impact_direction = CASE
        WHEN disclosure_type IN ('공개매수', '자사주', '배당') THEN 'UP'
        WHEN disclosure_type = '전환증권' THEN 'DOWN'
        WHEN disclosure_type IN ('정기보고서', '감사보고서') THEN 'NEUTRAL'
        ELSE NULL
    END
WHERE impact_direction IS NULL
  AND disclosure_type IS NOT NULL;
