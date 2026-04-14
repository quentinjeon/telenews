-- V13: 종목 시드 데이터 (한국 15개 + 미국 10개 = 25개)
-- 종목 분석 기능 검증을 위한 기본 종목 데이터

-- ============================================================
-- 한국 주요 종목 (KOSPI 10 + KOSDAQ 5)
-- ============================================================
INSERT IGNORE INTO stocks (code, dart_corp_code, name, market, sector, is_active) VALUES
-- KOSPI 대형주
('005930', '00126380', '삼성전자',       'KOSPI',  '반도체/전자',    TRUE),
('000660', '00164779', 'SK하이닉스',     'KOSPI',  '반도체',         TRUE),
('373220', '01652856', 'LG에너지솔루션', 'KOSPI',  '2차전지',        TRUE),
('207940', '00687013', '삼성바이오로직스','KOSPI',  '바이오',         TRUE),
('005380', '00164742', '현대자동차',     'KOSPI',  '자동차',         TRUE),
('006400', '00164529', '삼성SDI',        'KOSPI',  '2차전지',        TRUE),
('051910', '00356361', 'LG화학',         'KOSPI',  '화학/2차전지',   TRUE),
('035420', '00266961', 'NAVER',          'KOSPI',  'IT/플랫폼',      TRUE),
('000270', '00126186', '기아',           'KOSPI',  '자동차',         TRUE),
('035720', '00301172', '카카오',         'KOSPI',  'IT/플랫폼',      TRUE),

-- KOSDAQ 대형주
('247540', '00912424', '에코프로비엠',   'KOSDAQ', '2차전지 소재',   TRUE),
('086520', '00434456', '에코프로',       'KOSDAQ', '2차전지 소재',   TRUE),
('091990', '00498396', '셀트리온헬스케어','KOSDAQ', '바이오',         TRUE),
('028300', '00161941', 'HLB',            'KOSDAQ', '바이오',         TRUE),
('196170', '00762906', '알테오젠',       'KOSDAQ', '바이오',         TRUE);

-- ============================================================
-- 미국 주요 종목 (NYSE 3 + NASDAQ 7)
-- ============================================================
INSERT IGNORE INTO stocks (code, name, market, sector, is_active) VALUES
-- NASDAQ
('AAPL',  'Apple Inc.',         'NASDAQ', 'Technology',    TRUE),
('MSFT',  'Microsoft Corp.',    'NASDAQ', 'Technology',    TRUE),
('NVDA',  'NVIDIA Corp.',       'NASDAQ', 'Semiconductors',TRUE),
('GOOGL', 'Alphabet Inc.',      'NASDAQ', 'Technology',    TRUE),
('AMZN',  'Amazon.com Inc.',    'NASDAQ', 'E-Commerce',    TRUE),
('META',  'Meta Platforms Inc.','NASDAQ', 'Technology',    TRUE),
('TSLA',  'Tesla Inc.',         'NASDAQ', 'Electric Vehicles', TRUE),

-- NYSE
('JPM',   'JPMorgan Chase',     'NYSE',   'Finance',       TRUE),
('V',     'Visa Inc.',          'NYSE',   'Finance',       TRUE),
('JNJ',   'Johnson & Johnson',  'NYSE',   'Healthcare',    TRUE);
