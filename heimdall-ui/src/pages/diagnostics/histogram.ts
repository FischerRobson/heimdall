import { ClassHistogram } from '../../types/diagnostics'

export interface HistogramRow {
  className: string
  module: string | null
  instances: number
  bytes: number
  deltaBytes: number | null
  deltaInstances: number | null
}

export function compareHistograms(current: ClassHistogram, previous: ClassHistogram | null): HistogramRow[] {
  const before = new Map((previous?.top ?? []).map(e => [e.className, e]))
  return current.top.map(e => {
    const old = before.get(e.className)
    return {
      ...e,
      deltaBytes: old ? e.bytes - old.bytes : null,
      deltaInstances: old ? e.instances - old.instances : null,
    }
  })
}

export function growing(rows: HistogramRow[]): HistogramRow[] {
  return rows.filter(r => (r.deltaBytes ?? 0) > 0).sort((a, b) => (b.deltaBytes ?? 0) - (a.deltaBytes ?? 0))
}
