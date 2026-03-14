-- V9: 이데일리 → 뉴시스 경제로 대체
-- 이데일리 RSS URL(edaily.co.kr/rss/all.xml)이 302 리다이렉트로 HTML 반환하여 작동 불가
-- 뉴시스(Newsis) 경제 RSS로 대체

UPDATE channels
SET name = '뉴시스 경제',
    rss_url = 'https://www.newsis.com/RSS/economy.xml',
    website_url = 'https://www.newsis.com',
    description = '뉴시스 경제 뉴스 RSS 피드 (이데일리 대체)',
    status = 'ACTIVE',
    updated_at = NOW()
WHERE id = 10;
