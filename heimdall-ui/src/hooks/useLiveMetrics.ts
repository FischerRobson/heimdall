import { useState } from 'react'
import { Metrics } from '../types/metrics'
import { SnapshotEntry } from '../components/MetricsChart'
import { useLiveChannel, useLiveStatus } from './useLive'

const HISTORY_LIMIT = 60

export interface LiveMetrics {
  metrics: Metrics | null
  history: SnapshotEntry[]
  // the socket is open and receiving
  connected: boolean
  // data arrived, or the connection failed — no reason to keep showing the loader
  settled: boolean
}

/**
 * Live metrics for the whole UI, from the live socket's metrics channel: the stored
 * history when subscribing, then a snapshot on every collection.
 */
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
