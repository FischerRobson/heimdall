import { LogEntry } from '../../types/runtime'

export const LOG_LEVELS = ['ERROR', 'WARN', 'INFO', 'DEBUG', 'TRACE'] as const

export type LogLevel = typeof LOG_LEVELS[number]

export const LEVEL_COLORS: Record<LogLevel, string> = {
  ERROR: 'text-rose-400',
  WARN: 'text-amber-400',
  INFO: 'text-sky-400',
  DEBUG: 'text-gray-400',
  TRACE: 'text-gray-600',
}

export function normalizeLevel(level: string): LogLevel {
  const upper = level.toUpperCase()
  if (upper === 'FATAL' || upper === 'ERROR' || upper === 'SEVERE') return 'ERROR'
  if (upper.startsWith('WARN')) return 'WARN'
  if (upper === 'DEBUG' || upper === 'FINE' || upper === 'CONFIG') return 'DEBUG'
  if (upper === 'TRACE' || upper === 'FINER' || upper === 'FINEST') return 'TRACE'
  return 'INFO'
}

export function mergeEntries(previous: LogEntry[], batch: LogEntry[], limit: number): LogEntry[] {
  const replay = previous.length > 0 && batch.length > 0 && batch[0].seq <= previous[previous.length - 1].seq
  return (replay ? batch : [...previous, ...batch]).slice(-limit)
}
