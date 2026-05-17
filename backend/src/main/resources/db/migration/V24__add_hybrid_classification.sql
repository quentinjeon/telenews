-- V24: 하이브리드 분류 시스템 (Hybrid Classification)
-- PRD: Docs/prd/20260517-hybrid-classification-prd.md

-- 1. category_anchors — 카테고리별 anchor 텍스트 + 임베딩 + 가중치
CREATE TABLE category_anchors (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    category VARCHAR(30) NOT NULL UNIQUE,
    display_name VARCHAR(50) NOT NULL,
    anchor_text TEXT NOT NULL COMMENT 'bge-m3 임베딩 입력 텍스트',
    anchor_embedding LONGTEXT COMMENT 'JSON array of 1024 floats',
    embedding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/COMPLETED/FAILED',
    embedded_at TIMESTAMP NULL,
    keyword_weight DOUBLE NOT NULL DEFAULT 0.45,
    embedding_weight DOUBLE NOT NULL DEFAULT 0.40,
    source_weight DOUBLE NOT NULL DEFAULT 0.10,
    ai_weight DOUBLE NOT NULL DEFAULT 0.05,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category_anchors_active (is_active, category)
);

-- 2. article_category_scores — 단일 기사의 13개 카테고리 점수 (디버그/저신뢰 추적용)
CREATE TABLE article_category_scores (
    article_id BIGINT NOT NULL,
    category VARCHAR(30) NOT NULL,
    keyword_score DOUBLE NOT NULL DEFAULT 0,
    embedding_score DOUBLE NOT NULL DEFAULT 0,
    source_score DOUBLE NOT NULL DEFAULT 0,
    ai_score DOUBLE NOT NULL DEFAULT 0,
    total_score DOUBLE NOT NULL DEFAULT 0,
    rank_position INT NOT NULL,
    classified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (article_id, category),
    INDEX idx_acs_category_score (category, total_score DESC),
    INDEX idx_acs_rank (article_id, rank_position),
    CONSTRAINT fk_acs_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE
);

-- 3. articles 확장 — 분류 신뢰도/주체 추적
ALTER TABLE articles
    ADD COLUMN category_confidence DOUBLE NOT NULL DEFAULT 0.0 COMMENT '분류 신뢰도 (0.0~1.0)',
    ADD COLUMN classified_by VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT 'RULE/EMBEDDING/HYBRID/AI/ADMIN_MANUAL/NONE',
    ADD COLUMN classified_at TIMESTAMP NULL;

CREATE INDEX idx_articles_classified_confidence
    ON articles (category, category_confidence);

-- 4. 13개 카테고리 anchor 텍스트 시드
INSERT INTO category_anchors (category, display_name, anchor_text) VALUES
    ('ECONOMY', '경제',
     '거시경제 금리 GDP 인플레이션 환율 무역수지 수출입 통화정책 한국은행 기준금리 물가 소비자물가지수 경기침체 경제성장 재정정책 재정수지 국가채무 무역분쟁 관세 IMF 한국경제 경제전망 경기지수 산업생산 무역수지 적자 흑자'),
    ('STOCK', '주식',
     '주식 코스피 코스닥 종목 상승 하락 거래량 시가총액 외국인 매수 매도 공매도 기관투자자 개인투자자 증시 상장 IPO 공모주 분기실적 영업이익 PER PBR 배당 자사주 주가 종가 시초가 거래대금 코넥스'),
    ('TECH', 'IT/기술',
     'IT 인공지능 머신러닝 딥러닝 알고리즘 클라우드 서버 데이터센터 소프트웨어 플랫폼 빅테크 GPT LLM 생성AI ChatGPT 메타버스 가상현실 증강현실 사이버보안 해킹 데이터 API SDK 오픈소스 코딩 개발자 개발사'),
    ('CRYPTO', '암호화폐',
     '비트코인 이더리움 가상자산 암호화폐 블록체인 NFT 디파이 스테이블코인 업비트 빗썸 코인 바이낸스 코인베이스 채굴 마이닝 알트코인 리플 솔라나 에이다 트론 도지코인 시가총액 토큰 스마트컨트랙트'),
    ('REAL_ESTATE', '부동산',
     '부동산 아파트 청약 분양 전세 매매 재건축 재개발 LH 주택공급 임대료 시세 입주 단지 평형 분양가 입주자 모집공고 공시지가 보유세 종부세 양도세 재초환 분상제 임대주택 임대차'),
    ('POLITICS', '정치',
     '정부 국회 대통령 정당 여당 야당 법안 국정감사 선거 공천 정책 행정부 입법 외교 정상회담 청와대 국무총리 장관 국회의원 본회의 상임위원회 표결 의결 발의 통과 부결 거부권 헌법재판소 탄핵'),
    ('GLOBAL', '해외',
     '미국 중국 일본 유럽 트럼프 시진핑 푸틴 우크라이나 이스라엘 중동 G7 G20 무역분쟁 관세 제재 NATO UN WTO 연준 FOMC 파월 ECB 일본은행 위안화 엔화 달러 국제유가 OPEC 지정학 패권'),
    ('STARTUP', '스타트업',
     '스타트업 창업 시리즈A 시리즈B 시리즈C 시드 투자유치 벤처캐피탈 VC 유니콘 IPO 엑시트 인수합병 인큐베이터 액셀러레이터 핀테크 푸드테크 에듀테크 헬스테크 SaaS 플랫폼 그로스 PMF'),
    ('SPORTS', '스포츠',
     '프로야구 KBO LG 두산 한화 삼성라이온즈 SSG 키움 K리그 EPL 분데스리가 라리가 챔피언스리그 손흥민 김민재 이강인 류현진 김광현 골프 PGA LPGA 박세리 박인비 농구 KBL 배구 V리그 올림픽 아시안게임 월드컵 메달 우승 감독 선수 경기 결승'),
    ('ENTERTAINMENT', '연예',
     '연예 아이돌 가수 배우 영화 드라마 음원차트 콘서트 BTS 블랙핑크 뉴진스 K팝 K드라마 OTT 넷플릭스 디즈니플러스 티빙 쿠팡플레이 흥행 박스오피스 시청률 음반 음원 컴백 데뷔 솔로 그룹 멤버 SM JYP YG HYBE'),
    ('SOCIETY', '사회',
     '사회 사건 사고 화재 범죄 경찰 검찰 재판 판결 시민 시위 폭염 한파 태풍 지진 안전 학교 교육 노인 청년 양육 가족 결혼 출산 인구 저출생 고령화 복지 의료 병원 의사 간호사 응급실 보건소'),
    ('FOREX', '외환',
     '외환 달러 원달러 환율 엔화 유로 위안 환율시장 외환보유고 외환위기 외평채 외환당국 통화스왑 환변동 환차익 환차손 외환거래 외환규제 외환수급 원화강세 원화약세 환율방어 외환시장개입');

-- 5. 기존 article_themes 가 있는 기사의 category_confidence 백필
-- (분류된 기사는 0.5 초기값, 미분류는 0.0)
UPDATE articles SET category_confidence = 0.5, classified_by = 'RULE'
WHERE category <> 'OTHERS' AND id IN (SELECT DISTINCT article_id FROM article_themes);

UPDATE articles SET category_confidence = 0.0, classified_by = 'NONE'
WHERE category = 'OTHERS';
