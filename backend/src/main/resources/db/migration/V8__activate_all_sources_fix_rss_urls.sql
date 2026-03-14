-- ============================================================
-- V8: 비활성 소스 활성화 + RSS URL 수정 + 소스 교체
-- ============================================================
-- 문제: 5개 뉴스 소스가 INACTIVE 상태, 일부 RSS URL 무효
-- 해결:
--   - 서울경제: RSS URL 수정
--   - SBS 뉴스 → 머니투데이로 교체 (SBS RSS 서비스 중단)
--   - Reuters → Bloomberg Markets로 교체
--   - 중앙일보: RSS 서비스 중단 → INACTIVE 유지
--   - 이데일리: 활성화 (XML sanitize로 파싱 문제 해결)
--   - CNBC → MarketWatch로 교체 (CNBC 접근 차단)
-- ============================================================

-- 1. 서울경제: RSS URL 수정 (서울경제 전체뉴스 RSS)
UPDATE channels
SET rss_url = 'https://www.sedaily.com/rss/newsall',
    status = 'ACTIVE',
    updated_at = NOW()
WHERE name = '서울경제' AND source_type = 'NEWS_OUTLET';

-- 2. SBS 뉴스 → 머니투데이로 교체 (SBS RSS 서비스 중단)
UPDATE channels
SET name = 'MoneyToday',
    rss_url = 'https://rss.mt.co.kr/mt_news.xml',
    website_url = 'https://www.mt.co.kr',
    description = 'Economy/Finance Media',
    status = 'ACTIVE',
    updated_at = NOW()
WHERE id = 12;

-- 3. Reuters Business → Bloomberg Markets로 교체
UPDATE channels
SET name = 'Bloomberg Markets',
    rss_url = 'https://feeds.bloomberg.com/markets/news.rss',
    website_url = 'https://www.bloomberg.com/markets',
    description = 'Global Financial Market News (Bloomberg)',
    status = 'ACTIVE',
    updated_at = NOW()
WHERE id = 20;

-- 4. 중앙일보: RSS 서비스 중단 → INACTIVE 유지
UPDATE channels
SET status = 'INACTIVE',
    updated_at = NOW()
WHERE id = 6;

-- 5. 이데일리: 활성화 (RSS URL은 정상, XML sanitizer로 파싱 문제 해결)
UPDATE channels
SET status = 'ACTIVE',
    updated_at = NOW()
WHERE id = 10 AND status = 'INACTIVE';

-- 6. CNBC → MarketWatch로 교체 (CNBC 접근 차단)
UPDATE channels
SET name = 'MarketWatch',
    rss_url = 'https://feeds.content.dowjones.io/public/rss/mw_topstories',
    website_url = 'https://www.marketwatch.com',
    description = 'MarketWatch Top Stories',
    status = 'ACTIVE',
    updated_at = NOW()
WHERE id = 13;
