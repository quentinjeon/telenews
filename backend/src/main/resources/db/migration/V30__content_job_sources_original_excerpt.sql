-- V30: 콘텐츠 생성 소스 스냅샷에 원문 발췌 컬럼 추가
-- 기사 선택 시 articles.originalContent(fullContent 우선) 를 발췌해 Layer 1/2 입력을 증강한다.

ALTER TABLE content_job_sources
    ADD COLUMN article_original_excerpt TEXT NULL
        COMMENT '선택 당시 원문 발췌 (fullContent/rssDescription → originalContent 기반)' AFTER article_summary;
