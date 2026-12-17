import { HeimdallEvent } from '../types/errors'

export interface ChartMarker {
  /** the x value (category) of the point the event falls on */
  x: string
  type: string
  message: string
  timestamp: number
}

export const MARKER_COLORS: Record<string, string> = {
  startup: '#4ade80',
  gc: '#fbbf24',
  error: '#fb7185',
  alert: '#f43f5e',
  'log-level': '#38bdf8',
  scheduler: '#a78bfa',
  cache: '#a78bfa',
  health: '#22d3ee',
}

/**
 * Places each event on the first chart point at or after it. Events before the first
 * point or after the last one (plus one point's width) are off the chart.
 */
export function placeMarkers(points: { time: string, ts: number }[], events: HeimdallEvent[]): ChartMarker[] {
  if (points.length === 0) return []
  const step = points.length > 1 ? points[points.length - 1].ts - points[points.length - 2].ts : 0
  const first = points[0].ts
  const last = points[points.length - 1].ts
  const markers: ChartMarker[] = []
  for (const e of events) {
    // an event inside the first interval still belongs to the chart
    if (e.timestamp < first - step || e.timestamp > last) continue
    const point = points.find(p => p.ts >= e.timestamp) ?? points[points.length - 1]
    markers.push({ x: point.time, type: e.type, message: e.message, timestamp: e.timestamp })
  }
  return markers
}
