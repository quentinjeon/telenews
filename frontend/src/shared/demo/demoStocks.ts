import type {
  ChartPeriod,
  DailySummaryDto,
  NewsDensityResponse,
  StockPriceDto,
  StockPriceResponse,
  StockSummary,
} from '@/entities/stock';

interface StockSeed {
  code: string;
  name: string;
  market: 'KOSPI' | 'KOSDAQ';
  marketDisplayName: string;
  basePrice: number;
  baseVolume: number;
}

const SEEDS: StockSeed[] = [
  { code: '005930', name: '삼성전자', market: 'KOSPI', marketDisplayName: '코스피', basePrice: 88_000, baseVolume: 14_000_000 },
  { code: '000660', name: 'SK하이닉스', market: 'KOSPI', marketDisplayName: '코스피', basePrice: 218_000, baseVolume: 3_800_000 },
];

const SEED_BY_CODE = new Map(SEEDS.map((s) => [s.code, s]));

export const DEMO_STOCK_CODES = SEEDS.map((s) => s.code);

const END_DATE = new Date('2026-05-23');

function businessDaysBack(from: Date, count: number): Date[] {
  const dates: Date[] = [];
  const cursor = new Date(from);
  while (dates.length < count) {
    const day = cursor.getDay();
    if (day !== 0 && day !== 6) {
      dates.push(new Date(cursor));
    }
    cursor.setDate(cursor.getDate() - 1);
  }
  return dates.reverse();
}

function periodDays(period: ChartPeriod): number {
  switch (period) {
    case '1D': return 1;
    case '5D': return 5;
    case '1M': return 22;
    case '6M': return 130;
    case 'YTD': return 100;
    case '1Y': return 250;
    default: return 22;
  }
}

function buildPrices(seed: StockSeed, days: number): StockPriceDto[] {
  const dates = businessDaysBack(END_DATE, days);
  let price = seed.basePrice * 0.92;
  const prices: StockPriceDto[] = [];
  for (let i = 0; i < dates.length; i += 1) {
    const drift = (i / dates.length) * 0.08;
    const noise = Math.sin(i * 0.7) * 0.015 + Math.sin(i * 0.31) * 0.008;
    const target = seed.basePrice * (0.92 + drift + noise);
    const open = Math.round(price);
    const close = Math.round(target);
    const high = Math.round(Math.max(open, close) * (1 + Math.abs(Math.sin(i * 1.3)) * 0.012));
    const low = Math.round(Math.min(open, close) * (1 - Math.abs(Math.cos(i * 1.1)) * 0.012));
    const volume = Math.round(seed.baseVolume * (0.7 + Math.abs(Math.sin(i * 0.5)) * 0.9));
    const prev = prices[prices.length - 1]?.close ?? open;
    const changePct = +(((close - prev) / prev) * 100).toFixed(2);
    prices.push({
      date: dates[i].toISOString().slice(0, 10),
      open,
      high,
      low,
      close,
      volume,
      changePct,
    });
    price = close;
  }
  return prices;
}

function summary(seed: StockSeed, prices: StockPriceDto[]): StockSummary {
  const latest = prices[prices.length - 1] ?? null;
  return {
    code: seed.code,
    name: seed.name,
    market: seed.market,
    marketDisplayName: seed.marketDisplayName,
    latestPrice: latest?.close ?? null,
    changePct: latest?.changePct ?? null,
  };
}

export function getDemoStockPrices(
  stockCode: string,
  period: ChartPeriod = '1M',
): { success: true; data: StockPriceResponse; error: null; timestamp: string } {
  const seed = SEED_BY_CODE.get(stockCode) ?? SEEDS[0];
  const prices = buildPrices(seed, periodDays(period));
  const latestPrice = prices[prices.length - 1] ?? null;
  return {
    success: true,
    data: {
      stock: summary(seed, prices),
      prices,
      latestPrice,
      periodLabel: period,
    },
    error: null,
    timestamp: new Date().toISOString(),
  };
}

function buildDailySummaries(prices: StockPriceDto[]): DailySummaryDto[] {
  return prices.map((p, i) => {
    const total = Math.max(0, Math.round(6 + Math.sin(i * 0.4) * 4 + Math.cos(i * 0.27) * 3));
    const disclosureCount = i % 7 === 0 ? 2 : 0;
    const researchCount = i % 5 === 0 ? 1 : 0;
    const newsCount = Math.max(0, total - disclosureCount - researchCount);
    const hasHighDisclosure = disclosureCount > 0 && i % 14 === 0;
    const dominant = p.changePct != null && p.changePct > 0.5
      ? 'POSITIVE'
      : p.changePct != null && p.changePct < -0.5
        ? 'NEGATIVE'
        : 'NEUTRAL';
    const dominantLabel = dominant === 'POSITIVE' ? '긍정' : dominant === 'NEGATIVE' ? '부정' : '중립';
    return {
      date: p.date,
      totalCount: total,
      newsCount,
      disclosureCount,
      researchCount,
      hasHighDisclosure,
      maxImportance: 50 + Math.round(Math.abs(Math.sin(i * 0.9)) * 45),
      dominantSentiment: dominant,
      dominantSentimentDisplayName: dominantLabel,
    };
  });
}

export function getDemoNewsDensity(
  stockCode: string,
  period: ChartPeriod = '1M',
): { success: true; data: NewsDensityResponse; error: null; timestamp: string } {
  const seed = SEED_BY_CODE.get(stockCode) ?? SEEDS[0];
  const prices = buildPrices(seed, periodDays(period));
  return {
    success: true,
    data: {
      stock: summary(seed, prices),
      dailySummaries: buildDailySummaries(prices),
    },
    error: null,
    timestamp: new Date().toISOString(),
  };
}
