import type {
  Article,
  ArticleCategory,
  ArticleListResponse,
  ArticleSortOption,
  ContentType,
  Sentiment,
} from '@/entities/article';

const BASE_DATE = new Date('2026-05-23T09:00:00+09:00').getTime();

type Seed = {
  title: string;
  summary: string;
  category: ArticleCategory;
  contentType: ContentType;
  sentiment: Sentiment;
  importance: number;
  source: string;
};

const SEEDS: Seed[] = [
  { title: '삼성전자, HBM4 양산 본격화…엔비디아 공급 확정', summary: 'HBM4 양산 라인이 평택 P3 라인에서 본격 가동되며, 엔비디아 차세대 GPU 공급이 확정됐다.', category: 'STOCK', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 92, source: '한국경제' },
  { title: 'SK하이닉스, 1분기 영업이익 7.4조원…시장 컨센서스 상회', summary: 'HBM 매출 비중 확대로 메모리 평균 판가가 27% 상승했다. 영업이익률은 38%를 기록했다.', category: 'STOCK', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 88, source: '매일경제' },
  { title: '코스피, 3,200선 안착…외국인 11일 연속 순매수', summary: '외국인이 반도체·이차전지 중심으로 매수세를 이어가며 코스피가 사상 최고치 경신을 시도하고 있다.', category: 'ECONOMY', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 78, source: '연합뉴스' },
  { title: '비트코인 11만 달러 돌파…ETF 유입 한 주 22억 달러', summary: '현물 ETF로의 자금 유입이 4주 연속 플러스를 유지하면서 비트코인이 신고가를 기록했다.', category: 'CRYPTO', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 85, source: 'Bloomberg' },
  { title: '미 연준, 6월 FOMC에서 25bp 인하 가능성 76%로 상승', summary: 'CME FedWatch 기준 6월 금리 인하 확률이 한 주 전 58%에서 76%로 급등했다.', category: 'GLOBAL', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 81, source: 'Reuters' },
  { title: '원/달러 환율 1,310원대 진입…수출주 부담 완화', summary: '달러 약세 흐름과 외국인 자금 유입이 겹치며 환율이 한 달 만에 1,310원대로 내려왔다.', category: 'FOREX', contentType: 'NEWS', sentiment: 'NEUTRAL', importance: 64, source: '서울경제' },
  { title: '서울 아파트 거래량 2만 건 회복…강남 3구 신고가 속출', summary: '4월 서울 아파트 매매거래가 2.1만 건을 기록하며 13개월 만에 2만 건대로 복귀했다.', category: 'REAL_ESTATE', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 72, source: '한겨레' },
  { title: '네이버, AI 검색 광고 매출 본격 반영…전년比 38% 성장', summary: '큐:(Cue:) 기반 AI 검색 광고가 1분기에 처음 매출로 잡히면서 검색 부문 성장률을 끌어올렸다.', category: 'TECH', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 76, source: '디지털타임스' },
  { title: '카카오, 신규 CEO 체제 첫 분기 흑자전환', summary: '구조조정 비용 일단락과 광고 매출 회복으로 1분기 영업이익 1,420억원을 기록했다.', category: 'TECH', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 70, source: '전자신문' },
  { title: '에코프로비엠, 2분기 수주 잔고 27조원…사상 최대', summary: 'GM·포드향 신규 계약 체결로 2025년 양산 가시성이 한층 높아졌다.', category: 'STOCK', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 74, source: '머니투데이' },
  { title: 'LG에너지솔루션, ESS 수주 8.7GWh 신규 확보', summary: '북미 데이터센터향 ESS 프로젝트 수주가 1분기 실적에 본격 반영될 전망이다.', category: 'STOCK', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 71, source: '머니투데이' },
  { title: '테슬라, 로보택시 6월 오스틴 첫 공개…자율주행 베타 v13', summary: '머스크 CEO가 X 발언에서 6월 22일 로보택시 첫 공개를 확인했다.', category: 'GLOBAL', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 79, source: 'CNBC' },
  { title: '엔비디아 GTC 2026: B200 후속 라인업 R200 공개', summary: '추론 성능 2.7배, 메모리 대역폭 8TB/s 의 차세대 R200 아키텍처가 공개됐다.', category: 'TECH', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 87, source: 'TechCrunch' },
  { title: '국내 OTT 시장 성장률 18%…티빙·웨이브 합병 1주년', summary: '합병 효과로 콘텐츠 투자 효율이 개선되며 양사 합산 가입자 1,400만을 돌파했다.', category: 'ENTERTAINMENT', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 58, source: '한국일보' },
  { title: '이더리움 ETF 출시 후 첫 순유입 30억 달러 돌파', summary: 'BlackRock·Fidelity ETF 가 출시 한 달 만에 누적 유입 30억 달러를 넘어섰다.', category: 'CRYPTO', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 75, source: 'CoinDesk' },
  { title: '쿠팡, 1분기 거래액 16조원…해외 진출 본격화', summary: '대만 사업이 흑자 전환에 근접하면서 ROIC 개선 신호가 나타나고 있다.', category: 'STARTUP', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 69, source: '한국경제' },
  { title: '한미약품, 비만 치료제 글로벌 3상 환자 모집 완료', summary: 'GLP-1/GIP 이중작용제 임상 3상 환자 1,840명 모집을 완료했다.', category: 'STOCK', contentType: 'NEWS', sentiment: 'POSITIVE', importance: 73, source: '바이오스펙테이터' },

  { title: '삼성전자 (005930) — HBM4 양산 관련 주요사항보고서', summary: 'HBM4 양산 시설 투자 1.4조원 결의 공시. 평택 P3 라인 증설 포함.', category: 'DISCLOSURE', contentType: 'DISCLOSURE', sentiment: 'POSITIVE', importance: 90, source: 'DART' },
  { title: 'SK하이닉스 (000660) — 단일판매·공급계약 체결', summary: '엔비디아향 HBM3E 12-Hi 공급계약 4.2조원 (자기자본 대비 8.7%) 체결.', category: 'DISCLOSURE', contentType: 'DISCLOSURE', sentiment: 'POSITIVE', importance: 86, source: 'DART' },
  { title: '에코프로비엠 (247540) — 단일판매·공급계약 체결', summary: 'GM 향 양극재 27조원 장기 공급계약 (2026~2032) 체결.', category: 'DISCLOSURE', contentType: 'DISCLOSURE', sentiment: 'POSITIVE', importance: 84, source: 'DART' },
  { title: '카카오 (035720) — 자기주식 취득 결정', summary: '주주환원 차원에서 자기주식 3,000억원 (발행주식 1.2%) 취득 결정.', category: 'DISCLOSURE', contentType: 'DISCLOSURE', sentiment: 'POSITIVE', importance: 65, source: 'DART' },
  { title: '한미약품 (128940) — 임상시험계획 변경승인', summary: 'GLP-1/GIP 이중작용제 3상 임상 대상자 확대 (1,200 → 1,840명) 변경승인.', category: 'DISCLOSURE', contentType: 'DISCLOSURE', sentiment: 'POSITIVE', importance: 72, source: 'DART' },

  { title: '[NH투자증권] 삼성전자 — 목표가 110,000원 상향 (Buy)', summary: 'HBM4 양산 본격화로 2026년 영업이익 추정치를 12% 상향한다.', category: 'STOCK', contentType: 'RESEARCH', sentiment: 'POSITIVE', importance: 80, source: 'NH투자증권' },
  { title: '[미래에셋증권] SK하이닉스 — 목표가 240,000원 (Buy)', summary: 'HBM 마진 41% 가정으로 EPS 컨센서스 18% 상회 가능.', category: 'STOCK', contentType: 'RESEARCH', sentiment: 'POSITIVE', importance: 77, source: '미래에셋증권' },
  { title: '[한국투자증권] 코스피 전략 — 2026년 3,400 도달 가능', summary: '연준 인하 + 외국인 수급 + 반도체 사이클 3박자.', category: 'ECONOMY', contentType: 'RESEARCH', sentiment: 'POSITIVE', importance: 66, source: '한국투자증권' },
];

function makeArticle(seed: Seed, index: number): Article {
  const publishedAt = new Date(BASE_DATE - index * 35 * 60 * 1000).toISOString();
  const sentimentLabel: Record<Sentiment, string> = {
    POSITIVE: '긍정',
    NEGATIVE: '부정',
    NEUTRAL: '중립',
  };
  const contentTypeLabel: Record<ContentType, string> = {
    NEWS: '뉴스',
    DISCLOSURE: '공시',
    RESEARCH: '리서치',
  };
  const categoryLabel: Record<string, string> = {
    ECONOMY: '경제', STOCK: '주식', CRYPTO: '암호화폐', FOREX: '외환',
    REAL_ESTATE: '부동산', TECH: 'IT/기술', STARTUP: '스타트업', POLITICS: '정치',
    GLOBAL: '해외', SPORTS: '스포츠', ENTERTAINMENT: '연예', SOCIETY: '사회',
    DISCLOSURE: '공시', OTHERS: '기타',
  };
  const sourceTypeMap: Record<string, Article['sourceType']> = {
    DART: 'DART',
  };
  const sourceType = sourceTypeMap[seed.source] ?? (seed.contentType === 'RESEARCH' ? 'SECURITIES' : 'NEWS_OUTLET');

  return {
    id: 900_000 + index,
    title: seed.title,
    summary: seed.summary,
    originalContent: seed.summary,
    originalUrl: null,
    author: seed.source,
    thumbnailUrl: null,
    keywords: [],
    category: seed.category,
    categoryDisplayName: categoryLabel[seed.category] ?? '기타',
    contentType: seed.contentType,
    contentTypeDisplayName: contentTypeLabel[seed.contentType],
    importanceScore: seed.importance,
    sentiment: seed.sentiment,
    sentimentDisplayName: sentimentLabel[seed.sentiment],
    sourceType,
    status: 'PUBLISHED',
    channelId: 1,
    publishedAt,
    createdAt: publishedAt,
    viewCount: 100 + index * 17,
    publishedBy: 'AUTO',
    feedScore: seed.importance / 100,
  };
}

export const DEMO_ARTICLES: Article[] = SEEDS.map(makeArticle);

export function getDemoArticleList(
  page: number,
  size: number,
  category?: string,
  contentType?: ContentType,
  sort: ArticleSortOption = 'latest',
): { success: true; data: ArticleListResponse; error: null; timestamp: string } {
  let filtered = DEMO_ARTICLES.slice();
  if (category) filtered = filtered.filter((a) => a.category === category);
  if (contentType) filtered = filtered.filter((a) => a.contentType === contentType);

  const sorters: Record<ArticleSortOption, (a: Article, b: Article) => number> = {
    latest: (a, b) => (b.publishedAt ?? '').localeCompare(a.publishedAt ?? ''),
    ranked: (a, b) => b.feedScore - a.feedScore,
    popular: (a, b) => b.viewCount - a.viewCount,
    important: (a, b) => b.importanceScore - a.importanceScore,
  };
  filtered.sort(sorters[sort]);

  const start = page * size;
  const sliced = filtered.slice(start, start + size);
  const totalElements = filtered.length;
  const totalPages = Math.max(1, Math.ceil(totalElements / size));

  return {
    success: true,
    data: {
      articles: sliced,
      totalElements,
      totalPages,
      currentPage: page,
      size,
    },
    error: null,
    timestamp: new Date().toISOString(),
  };
}
