import client from './client'
import type {
  MonthlyBucket,
  Period,
  RentalsStatus,
  StatsSummary,
  TopAuthor,
  TopBook,
  TopReader,
} from '@/types'

interface CallOpts {
  today?: string
  signal?: AbortSignal
}

function buildParams(extra: Record<string, unknown>, today?: string) {
  return today !== undefined ? { ...extra, today } : extra
}

export function getSummary(period: Period = 'TOTAL', opts: CallOpts = {}) {
  return client.get<StatsSummary>('/stats/summary', {
    params: buildParams({ period }, opts.today),
    signal: opts.signal,
  })
}

export function getTopBooks(limit = 10, period: Period = 'TOTAL', opts: CallOpts = {}) {
  return client.get<TopBook[]>('/stats/top-books', {
    params: buildParams({ limit, period }, opts.today),
    signal: opts.signal,
  })
}

export function getTopAuthors(limit = 10, period: Period = 'TOTAL', opts: CallOpts = {}) {
  return client.get<TopAuthor[]>('/stats/top-authors', {
    params: buildParams({ limit, period }, opts.today),
    signal: opts.signal,
  })
}

export function getTopReaders(limit = 10, period: Period = 'TOTAL', opts: CallOpts = {}) {
  return client.get<TopReader[]>('/stats/top-readers', {
    params: buildParams({ limit, period }, opts.today),
    signal: opts.signal,
  })
}

export function getRentalsByMonth(opts: CallOpts = {}) {
  return client.get<MonthlyBucket[]>('/stats/rentals-by-month', {
    params: buildParams({}, opts.today),
    signal: opts.signal,
  })
}

export function getRentalsStatus(period: Period = 'TOTAL', opts: CallOpts = {}) {
  return client.get<RentalsStatus>('/stats/rentals-status', {
    params: buildParams({ period }, opts.today),
    signal: opts.signal,
  })
}
