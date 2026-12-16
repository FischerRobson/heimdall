import { useEffect, useState } from 'react'
import { HeimdallEvent } from '../types/errors'
import { apiUrl } from '../utils/api'

/** The event log (deploys, long GCs, manual changes...), refreshed every 5 s. */
export function useEvents(): HeimdallEvent[] {
  const [events, setEvents] = useState<HeimdallEvent[]>([])

  useEffect(() => {
    let stopped = false
    const load = () => fetch(apiUrl('api/events'))
      .then(res => (res.ok ? res.json() : []))
      .then((data: HeimdallEvent[]) => { if (!stopped && Array.isArray(data)) setEvents(data) })
      .catch(() => {})
    load()
    const interval = setInterval(load, 5000)
    return () => {
      stopped = true
      clearInterval(interval)
    }
  }, [])

  return events
}
