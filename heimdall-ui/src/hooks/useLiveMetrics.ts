import { useState } from 'react'
import { Metrics, SnapshotEntry } from '../types/metrics'
import { useLiveChannel, useLiveStatus } from './useLive'

const HISTORY_LIMIT = 60

export interface LiveMetrics {
  metrics: Metrics | null
  history: SnapshotEntry[]
  connected: boolean
  settled: boolean
}

export function useLiveMetrics(): LiveMetrics {
  const [metrics, setMetrics] = useState<Metrics | null>(null)
  const [history, setHistory] = useState<SnapshotEntry[]>([])
  const { connected, settled } = useLiveStatus()

  useLiveChannel<SnapshotEntry[] | SnapshotEntry>('metrics', ({ initial, data }) => {
    if (initial && Array.isArray(data)) {
      setHistory(data)
      if (data.length > 0) setMetrics(data[data.length - 1].metrics)
    } else if (!Array.isArray(data)) {
      setHistory(prev => [...prev.slice(-(HISTORY_LIMIT - 1)), data])
      setMetrics(data.metrics)
    }
  })

  return { metrics, history, connected, settled }
}
