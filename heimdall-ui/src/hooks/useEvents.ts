import { useState } from 'react'
import { HeimdallEvent } from '../types/errors'
import { useLiveChannel } from './useLive'

const KEEP = 500

export function useEvents(): HeimdallEvent[] {
  const [events, setEvents] = useState<HeimdallEvent[]>([])

  useLiveChannel<HeimdallEvent[]>('events', ({ initial, data }) => {
    if (!Array.isArray(data)) return
    setEvents(prev => (initial ? data : [...prev, ...data].slice(-KEEP)))
  })

  return events
}
