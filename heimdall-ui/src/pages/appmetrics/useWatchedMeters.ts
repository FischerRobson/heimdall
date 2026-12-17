import { usePersistentState } from '../../hooks/usePersistentState'
import { MeterInfo } from '../../types/appmetrics'
import { Mode, meterKey, modesFor } from './series'

export const MAX_WATCHED = 8

export interface Watched {
  meter: MeterInfo
  mode: Mode
}

export function useWatchedMeters() {
  const [stored, setWatched] = usePersistentState<Watched[]>('heimdall.appMetrics.watched', [])
  const watched = stored.slice(0, MAX_WATCHED)
  const keys = new Set(watched.map(entry => meterKey(entry.meter)))

  const toggle = (meter: MeterInfo) => {
    const key = meterKey(meter)
    setWatched(prev => {
      if (prev.some(entry => meterKey(entry.meter) === key)) return prev.filter(entry => meterKey(entry.meter) !== key)
      return prev.length >= MAX_WATCHED ? prev : [...prev, { meter, mode: modesFor(meter.type)[0] }]
    })
  }

  const setMode = (key: string, mode: Mode) =>
    setWatched(prev => prev.map(entry => (meterKey(entry.meter) === key ? { ...entry, mode } : entry)))

  return {
    watched,
    isWatched: (meter: MeterInfo) => keys.has(meterKey(meter)),
    full: watched.length >= MAX_WATCHED,
    toggle,
    setMode,
  }
}
