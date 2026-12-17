import { MinuteEntry, SnapshotEntry } from '../../types/metrics'
import { MetricKey, METRIC_TABS } from './metricTabs'

export type Range = '3m' | '1h'

export interface ChartPoint {
  time: string
  ts: number
  value: number | null
  max?: number
}

function minuteLabel(timestamp: string) {
  return new Date(timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
}

function secondLabel(timestamp: string) {
  return new Date(timestamp).toLocaleTimeString()
}

export function chartPoints(range: Range, key: MetricKey, history: SnapshotEntry[], minutes: MinuteEntry[]): ChartPoint[] {
  if (range === '3m') {
    return history.map(snapshot => ({
      time: secondLabel(snapshot.timestamp),
      ts: Date.parse(snapshot.timestamp),
      value: METRIC_TABS[key].value(snapshot.metrics),
    }))
  }
  return minutes.map(minute => ({
    time: minuteLabel(minute.timestamp),
    ts: Date.parse(minute.timestamp),
    value: minute.series[key]?.avg ?? null,
    max: minute.series[key]?.max,
  }))
}

export function firstLabel(range: Range, history: SnapshotEntry[], minutes: MinuteEntry[]): string {
  if (range === '3m') return history.length > 0 ? secondLabel(history[0].timestamp) : ''
  return minutes.length > 0 ? minuteLabel(minutes[0].timestamp) : ''
}
