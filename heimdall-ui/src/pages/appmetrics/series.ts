import { MeterInfo, MeterType } from '../../types/appmetrics'

/** What to plot of a meter: its value, or something derived from two reads in a row. */
export type Mode = 'value' | 'rate' | 'mean' | 'max' | 'active' | 'duration'

export interface Reading {
  /** epoch ms */
  t: number
  values: Record<string, number | null>
}

export function modesFor(type: MeterType): Mode[] {
  switch (type) {
    case 'gauge': return ['value']
    case 'counter': return ['rate']
    case 'timer':
    case 'summary': return ['mean', 'rate', 'max']
    case 'long-task-timer': return ['active', 'duration', 'max']
    default: return ['value']
  }
}

export function modeLabel(mode: Mode, meter: Pick<MeterInfo, 'type' | 'unit'>): string {
  const unit = meter.type === 'timer' ? 'ms' : (meter.unit ?? '')
  switch (mode) {
    case 'rate': return 'per second'
    case 'mean': return `mean${unit ? ` (${unit})` : ''} per interval`
    case 'max': return `max${unit ? ` (${unit})` : ''}`
    case 'active': return 'active tasks'
    case 'duration': return 'running for (ms)'
    default: return unit || 'value'
  }
}

/**
 * The point to plot for {@code curr}. Counts and totals are cumulative, so rate and
 * mean come from the difference with {@code prev}; they are null for the first read
 * and when the meter was reset (count went down).
 */
export function derive(type: MeterType, mode: Mode, curr: Reading, prev?: Reading): number | null {
  const v = curr.values
  switch (mode) {
    case 'value': return v.value ?? firstValue(v)
    case 'active': return v.active ?? null
    case 'duration': return v.durationMs ?? null
    case 'max': return v.maxMs ?? v.max ?? null
    case 'rate': {
      if (!prev) return null
      const seconds = (curr.t - prev.t) / 1000
      const delta = diff(v.count, prev.values.count)
      return seconds > 0 && delta !== null ? delta / seconds : null
    }
    case 'mean': {
      if (!prev) return null
      const count = diff(v.count, prev.values.count)
      const total = type === 'timer' ? diff(v.totalMs, prev.values.totalMs) : diff(v.total, prev.values.total)
      if (count === null || total === null) return null
      return count > 0 ? total / count : 0
    }
  }
}

function diff(curr: number | null | undefined, prev: number | null | undefined): number | null {
  if (curr == null || prev == null || curr < prev) return null
  return curr - prev
}

function firstValue(values: Record<string, number | null>): number | null {
  const first = Object.values(values).find(x => x != null)
  return first ?? null
}

/** A stable key for a meter: name plus its tags. */
export function meterKey(meter: Pick<MeterInfo, 'name' | 'tags'>): string {
  const tags = Object.entries(meter.tags).sort(([a], [b]) => a.localeCompare(b)).map(([k, v]) => `${k}=${v}`)
  return tags.length ? `${meter.name}{${tags.join(',')}}` : meter.name
}

export function formatNumber(value: number): string {
  const abs = Math.abs(value)
  if (abs >= 1e9) return `${(value / 1e9).toFixed(2)}G`
  if (abs >= 1e6) return `${(value / 1e6).toFixed(2)}M`
  if (abs >= 1e4) return `${(value / 1e3).toFixed(1)}k`
  if (abs >= 100) return value.toFixed(0)
  if (abs >= 1) return value.toFixed(2)
  return value === 0 ? '0' : value.toPrecision(2)
}
