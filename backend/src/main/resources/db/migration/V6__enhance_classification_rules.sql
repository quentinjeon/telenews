-- V6__enhance_classification_rules.sql
-- 분류 규칙 시드 데이터 강화: SOURCE_BASED 규칙 + 추가 KEYWORD 규칙
-- 기존 V5의 12개 기본 KEYWORD 규칙에 18개 추가 → 총 30개 규칙

-- ============================================================
-- 1. SOURCE_BASED 규칙 (3개) — 전문 매체 소스 기반 자동 분류
-- ============================================================

-- 경제 전문 매체 소스 기반 분류 (priority 3, 가장 높은 우선순위)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '경제 전문 매체 소스 분류',
       '경제 전문 매체(한국경제, 매일경제, CNBC 등)에서 수집된 기사를 경제 테마로 자동 분류',
       'SOURCE_BASED', t.id, 3,
       CONCAT('{"sourceIds":[',
              (SELECT GROUP_CONCAT(c.id ORDER BY c.id)
               FROM channels c
               WHERE c.name IN ('연합뉴스 경제', '한국경제', '매일경제', '이데일리', '서울경제',
                                'CNBC', 'BBC Business', 'NYT Business', 'Reuters Business')),
              ']}')
FROM themes t WHERE t.slug = 'economy';

-- IT/기술 전문 매체 소스 기반 분류
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT 'IT/기술 전문 매체 소스 분류',
       'IT/기술 전문 매체(전자신문, TechCrunch, The Verge)에서 수집된 기사를 IT/기술 테마로 자동 분류',
       'SOURCE_BASED', t.id, 3,
       CONCAT('{"sourceIds":[',
              (SELECT GROUP_CONCAT(c.id ORDER BY c.id)
               FROM channels c
               WHERE c.name IN ('전자신문', 'TechCrunch', 'The Verge')),
              ']}')
FROM themes t WHERE t.slug = 'tech';

-- 글로벌 매체 소스 기반 분류
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '글로벌 매체 소스 분류',
       '해외 종합 매체(BBC News, CNN, Reuters 등)에서 수집된 기사를 글로벌 테마로 자동 분류',
       'SOURCE_BASED', t.id, 3,
       CONCAT('{"sourceIds":[',
              (SELECT GROUP_CONCAT(c.id ORDER BY c.id)
               FROM channels c
               WHERE c.name IN ('BBC News', 'CNN', 'NYT Business', 'Reuters Business')),
              ']}')
FROM themes t WHERE t.slug = 'global';

-- ============================================================
-- 2. KEYWORD TITLE_ONLY 규칙 (6개) — 제목 기반 고정밀 분류
-- ============================================================

-- 경제 제목 핵심 키워드 (priority 8)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '경제 제목 핵심 키워드',
       '제목에 핵심 경제 용어가 포함된 기사를 경제 테마로 분류 (높은 정밀도)',
       'KEYWORD', t.id, 8,
       '{"keywords":["GDP","기준금리","물가상승률","경상수지","국채","한은","통화정책","경기침체","디플레이션","스태그플레이션"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'economy';

-- 주식 제목 핵심 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '주식 제목 핵심 키워드',
       '제목에 핵심 증시 용어가 포함된 기사를 주식/증권 테마로 분류',
       'KEYWORD', t.id, 8,
       '{"keywords":["코스피","코스닥","증시","주가","시가총액","상장","KOSPI","KOSDAQ","IPO","공매도","배당"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'stock';

-- 암호화폐 제목 핵심 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '암호화폐 제목 핵심 키워드',
       '제목에 핵심 암호화폐 용어가 포함된 기사를 암호화폐 테마로 분류',
       'KEYWORD', t.id, 8,
       '{"keywords":["비트코인","이더리움","가상자산","코인","암호화폐","블록체인","NFT","토큰"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'crypto';

-- 부동산 제목 핵심 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '부동산 제목 핵심 키워드',
       '제목에 핵심 부동산 용어가 포함된 기사를 부동산 테마로 분류',
       'KEYWORD', t.id, 8,
       '{"keywords":["아파트","분양","전세","부동산","청약","재건축","재개발","매매가","공시가격"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'real-estate';

-- 반도체 제목 핵심 키워드 (priority 4, 전략 산업)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '반도체 제목 핵심 키워드',
       '제목에 핵심 반도체 용어가 포함된 기사를 반도체 테마로 분류',
       'KEYWORD', t.id, 4,
       '{"keywords":["반도체","HBM","DRAM","NAND","파운드리","웨이퍼","EUV","패키징"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'semiconductor';

-- AI 제목 핵심 키워드 (priority 4)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT 'AI 제목 핵심 키워드',
       '제목에 핵심 AI 용어가 포함된 기사를 AI 테마로 분류',
       'KEYWORD', t.id, 4,
       '{"keywords":["AI","인공지능","GPT","LLM","생성형AI","딥러닝","자율주행","로봇"],"matchField":"TITLE_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'ai';

-- ============================================================
-- 3. KEYWORD 영문 전용 규칙 (3개) — 해외 기사 분류 강화
-- ============================================================

-- 글로벌 영문 핵심 키워드 (priority 12)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '글로벌 영문 핵심 키워드',
       '영문 핵심 키워드로 해외 경제/국제 뉴스를 글로벌 테마로 분류',
       'KEYWORD', t.id, 12,
       '{"keywords":["Fed","FOMC","Wall Street","Treasury","tariff","trade war","G7","G20","IMF","World Bank","sanctions","geopolitics"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":true}'
FROM themes t WHERE t.slug = 'global';

-- 암호화폐 영문 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '암호화폐 영문 키워드',
       '영문 암호화폐 키워드로 해외 크립토 뉴스를 암호화폐 테마로 분류',
       'KEYWORD', t.id, 12,
       '{"keywords":["Bitcoin","Ethereum","Crypto","DeFi","Stablecoin","Web3","Blockchain","Solana","Binance","Coinbase"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":true}'
FROM themes t WHERE t.slug = 'crypto';

-- AI 영문 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT 'AI 영문 키워드',
       '영문 AI 키워드로 해외 AI 뉴스를 AI 테마로 분류',
       'KEYWORD', t.id, 12,
       '{"keywords":["ChatGPT","OpenAI","LLM","Anthropic","DeepMind","Gemini","Claude","neural network","deep learning","machine learning","AGI"],"matchField":"TITLE_AND_CONTENT","matchMode":"OR","caseSensitive":true}'
FROM themes t WHERE t.slug = 'ai';

-- ============================================================
-- 4. KEYWORD AND 모드 규칙 (3개) — 복합 조건 정밀 분류
-- ============================================================

-- 반도체 투자 복합 분류 (AND: "반도체" + "투자" 둘 다 포함)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '반도체 투자 복합 분류',
       '반도체와 투자가 모두 언급된 기사를 반도체 테마로 정밀 분류',
       'KEYWORD', t.id, 7,
       '{"keywords":["반도체","투자"],"matchField":"TITLE_AND_CONTENT","matchMode":"AND","caseSensitive":false}'
FROM themes t WHERE t.slug = 'semiconductor';

-- 에너지 전환 복합 분류 (AND: "에너지" + "전환" 둘 다 포함)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '에너지 전환 복합 분류',
       '에너지와 전환이 모두 언급된 기사를 에너지 테마로 정밀 분류',
       'KEYWORD', t.id, 12,
       '{"keywords":["에너지","전환"],"matchField":"TITLE_AND_CONTENT","matchMode":"AND","caseSensitive":false}'
FROM themes t WHERE t.slug = 'energy';

-- 바이오 임상 복합 분류 (AND: "바이오" + "임상" 둘 다 포함)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '바이오 임상 복합 분류',
       '바이오와 임상이 모두 언급된 기사를 바이오/헬스 테마로 정밀 분류',
       'KEYWORD', t.id, 12,
       '{"keywords":["바이오","임상"],"matchField":"TITLE_AND_CONTENT","matchMode":"AND","caseSensitive":false}'
FROM themes t WHERE t.slug = 'bio-health';

-- ============================================================
-- 5. KEYWORD CONTENT_ONLY 규칙 (3개) — 본문 기반 보조 분류
-- ============================================================

-- 경제 본문 확장 키워드 (priority 30, 낮은 우선순위)
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '경제 본문 확장 키워드',
       '본문에 전문 경제 지표/용어가 포함된 기사를 경제 테마로 보조 분류',
       'KEYWORD', t.id, 30,
       '{"keywords":["경기동행지수","소비자물가지수","생산자물가지수","고용률","실업률","무역수지","경제성장률","국내총생산","재정적자","가계부채","기업실적"],"matchField":"CONTENT_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'economy';

-- 주식 본문 확장 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '주식 본문 확장 키워드',
       '본문에 전문 증시 용어가 포함된 기사를 주식/증권 테마로 보조 분류',
       'KEYWORD', t.id, 30,
       '{"keywords":["PER","PBR","EPS","ROE","공시","배당수익률","신용잔고","프로그램매매","외국인순매수","기관투자자","액면분할"],"matchField":"CONTENT_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'stock';

-- 정치 본문 확장 키워드
INSERT INTO category_rules (name, description, rule_type, theme_id, priority, config)
SELECT '정치 본문 확장 키워드',
       '본문에 전문 정치/정책 용어가 포함된 기사를 정치 테마로 보조 분류',
       'KEYWORD', t.id, 30,
       '{"keywords":["국정감사","예산안","시행령","본회의","상임위","인사청문회","탄핵","헌법재판소","행정명령","대통령령"],"matchField":"CONTENT_ONLY","matchMode":"OR","caseSensitive":false}'
FROM themes t WHERE t.slug = 'politics';
