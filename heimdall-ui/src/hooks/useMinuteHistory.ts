import { useEffect, useState } from 'react'
import { MinuteEntry } from '../types/metrics'
import { getJson } from '../utils/api'

const REFRESH_MS = 15_000

export function useMinuteHistory(enabled: boolean): MinuteEntry[] | null {
  const [minutes, setMinutes] = useState<MinuteEntry[] | null>(null)

  useEffect(() => {
    if (!enabled) return
    const controller = new AbortController()
    const load = () => getJson<MinuteEntry[]>('api/metrics/history?range=1h', controller.signal)
      .then(setMinutes)
      .catch(() => {
        if (!controller.signal.aborted) setMinutes(prev => prev ?? [])
      })
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => {
      controller.abort()
      clearInterval(interval)
    }
  }, [enabled])

  return minutes
}
