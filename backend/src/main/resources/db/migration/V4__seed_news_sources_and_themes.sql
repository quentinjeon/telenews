-- V4__seed_news_sources_and_themes.sql
-- 한국/미국 언론사 RSS 소스 시드 데이터 (테이블명은 channels)
-- V3에서 이미 테마가 생성되었으므로 소스만 추가

-- ============================================================
-- 1. 한국 언론사 RSS 소스 시드 데이터
-- ============================================================
INSERT INTO channels (name, status, source_type, rss_url, website_url, description, scrape_interval_seconds) VALUES
    ('연합뉴스', 'ACTIVE', 'NEWS_OUTLET', 'https://www.yna.co.kr/rss/news.xml', 'https://www.yna.co.kr', '국내 최대 통신사 종합 피드', 600),
    ('연합뉴스 경제', 'ACTIVE', 'NEWS_OUTLET', 'https://www.yna.co.kr/rss/economy.xml', 'https://www.yna.co.kr', '연합뉴스 경제 전문 피드', 600),
    ('한국경제', 'ACTIVE', 'NEWS_OUTLET', 'https://www.hankyung.com/feed/all-news', 'https://www.hankyung.com', '경제 전문지', 600),
    ('매일경제', 'ACTIVE', 'NEWS_OUTLET', 'https://www.mk.co.kr/rss/30000001/', 'https://www.mk.co.kr', '경제 전문지', 600),
    ('조선일보', 'ACTIVE', 'NEWS_OUTLET', 'https://www.chosun.com/arc/outboundfeeds/rss/?outputType=xml', 'https://www.chosun.com', '종합 일간지', 900),
    ('중앙일보', 'ACTIVE', 'NEWS_OUTLET', 'https://rss.joins.com/joins_news_list.xml', 'https://www.joongang.co.kr', '종합 일간지', 900),
    ('동아일보', 'ACTIVE', 'NEWS_OUTLET', 'https://rss.donga.com/total.xml', 'https://www.donga.com', '종합 일간지', 900),
    ('경향신문', 'ACTIVE', 'NEWS_OUTLET', 'https://www.khan.co.kr/rss/rssdata/total_news.xml', 'https://www.khan.co.kr', '종합 일간지', 900),
    ('전자신문', 'ACTIVE', 'NEWS_OUTLET', 'https://rss.etnews.com/Section901.xml', 'https://www.etnews.com', 'IT/기술 전문지', 600),
    ('이데일리', 'ACTIVE', 'NEWS_OUTLET', 'https://www.edaily.co.kr/rss/all.xml', 'https://www.edaily.co.kr', '경제 전문 매체', 600),
    ('서울경제', 'ACTIVE', 'NEWS_OUTLET', 'https://www.sedaily.com/RSS/CM.xml', 'https://www.sedaily.com', '경제 전문지', 600),
    ('SBS 뉴스', 'ACTIVE', 'NEWS_OUTLET', 'https://news.sbs.co.kr/news/SSection.do?plink=RSSREADER', 'https://news.sbs.co.kr', '방송사 뉴스', 900);

-- ============================================================
-- 2. 미국/해외 언론사 RSS 소스 시드 데이터
-- ============================================================
INSERT INTO channels (name, status, source_type, rss_url, website_url, description, scrape_interval_seconds) VALUES
    ('CNBC', 'ACTIVE', 'NEWS_OUTLET', 'https://www.cnbc.com/id/100003114/device/rss/rss.html', 'https://www.cnbc.com', '미국 금융 전문 미디어', 600),
    ('BBC News', 'ACTIVE', 'NEWS_OUTLET', 'http://feeds.bbci.co.uk/news/rss.xml', 'https://www.bbc.com/news', '영국 공영방송 종합 뉴스', 900),
    ('BBC Business', 'ACTIVE', 'NEWS_OUTLET', 'http://feeds.bbci.co.uk/news/business/rss.xml', 'https://www.bbc.com/news/business', 'BBC 비즈니스 뉴스', 600),
    ('CNN', 'ACTIVE', 'NEWS_OUTLET', 'http://rss.cnn.com/rss/edition.rss', 'https://www.cnn.com', '미국 CNN 종합 뉴스', 900),
    ('NYT Business', 'ACTIVE', 'NEWS_OUTLET', 'https://rss.nytimes.com/services/xml/rss/nyt/Business.xml', 'https://www.nytimes.com', '뉴욕타임스 비즈니스', 900),
    ('TechCrunch', 'ACTIVE', 'NEWS_OUTLET', 'https://techcrunch.com/feed/', 'https://techcrunch.com', 'IT/스타트업 전문 미디어', 600),
    ('The Verge', 'ACTIVE', 'NEWS_OUTLET', 'https://www.theverge.com/rss/index.xml', 'https://www.theverge.com', '기술 전문 미디어', 600),
    ('Reuters Business', 'ACTIVE', 'NEWS_OUTLET', 'https://www.reutersagency.com/feed/?best-topics=business-finance', 'https://www.reuters.com', '글로벌 통신사 비즈니스', 600);

-- ============================================================
-- 3. 소스-테마 매핑 시드 데이터
-- ============================================================

-- 한국 경제 언론사 → 경제 테마
INSERT INTO source_themes (source_id, theme_id)
SELECT c.id, t.id FROM channels c, themes t
WHERE c.name IN ('연합뉴스 경제', '한국경제', '매일경제', '이데일리', '서울경제')
AND t.name = '경제';

-- IT 전문지 → IT/기술 테마
INSERT INTO source_themes (source_id, theme_id)
SELECT c.id, t.id FROM channels c, themes t
WHERE c.name IN ('전자신문')
AND t.name = 'IT/기술';

-- 한국 종합 일간지 → 경제 테마 (경제 뉴스도 포함)
INSERT INTO source_themes (source_id, theme_id)
SELECT c.id, t.id FROM channels c, themes t
WHERE c.name IN ('연합뉴스', '조선일보', '중앙일보', '동아일보', '경향신문', 'SBS 뉴스')
AND t.name = '경제';

-- 해외 경제 언론사 → 경제 테마
INSERT INTO source_themes (source_id, theme_id)
SELECT c.id, t.id FROM channels c, themes t
WHERE c.name IN ('CNBC', 'BBC Business', 'NYT Business', 'Reuters Business')
AND t.name = '경제';

-- 해외 IT 전문 → IT/기술 테마
INSERT INTO source_themes (source_id, theme_id)
SELECT c.id, t.id FROM channels c, themes t
WHERE c.name IN ('TechCrunch', 'The Verge')
AND t.name = 'IT/기술';

-- 해외 종합 언론 → 글로벌 테마
INSERT INTO source_themes (source_id, theme_id)
SELECT c.id, t.id FROM channels c, themes t
WHERE c.name IN ('BBC News', 'CNN', 'NYT Business', 'Reuters Business')
AND t.name = '글로벌';
