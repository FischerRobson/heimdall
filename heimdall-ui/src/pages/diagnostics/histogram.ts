import { ClassHistogram } from '../../types/diagnostics'

export interface HistogramRow {
  className: string
  module: string | null
  instances: number
  bytes: number
  /** change since the previous capture; null when there is none or the class wasn't in it */
  deltaBytes: number | null
  deltaInstances: number | null
}

/**
 * Rows of {@code current}, with the change since {@code previous}. A class missing from
 * the previous top list gets no delta (it may have been just below the cut).
 */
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

/** Biggest growth first — where a leak shows up after two captures. */
export function growing(rows: HistogramRow[]): HistogramRow[] {
  return rows.filter(r => (r.deltaBytes ?? 0) > 0).sort((a, b) => (b.deltaBytes ?? 0) - (a.deltaBytes ?? 0))
}
