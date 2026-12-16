import { useEffect, useState } from 'react'
import { Metrics } from '../types/metrics'
import { SnapshotEntry } from '../components/MetricsChart'

const HISTORY_LIMIT = 60
const RECONNECT_DELAY_MS = 2000

export interface LiveMetrics {
  metrics: Metrics | null
  history: SnapshotEntry[]
  // the socket is open and receiving
  connected: boolean
  // data arrived, or the connection failed — no reason to keep showing the loader
  settled: boolean
}

/**
 * Single source of live metrics for the whole UI: the backend pushes a snapshot over
 * the WebSocket on every collection (and the stored history on connect), so nothing
 * needs to poll /metrics. Reconnects on its own when the backend goes away.
 */
export function useLiveMetrics(): LiveMetrics {
  const [metrics, setMetrics] = useState<Metrics | null>(null)
  const [history, setHistory] = useState<SnapshotEntry[]>([])
  const [connected, setConnected] = useState(false)
  const [settled, setSettled] = useState(false)

  useEffect(() => {
    let socket: WebSocket | null = null
    let reconnectTimer: ReturnType<typeof setTimeout> | null = null
    let stopped = false

    const connect = () => {
      const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
      socket = new WebSocket(`${protocol}://${window.location.host}/heimdall/ws/metrics`)

      socket.onopen = () => setConnected(true)

      socket.onmessage = (event) => {
        const data = JSON.parse(event.data)
        setSettled(true)

        if (Array.isArray(data)) {
          setHistory(data)
          if (data.length > 0) setMetrics(data[data.length - 1].metrics)
        } else {
          setHistory(prev => [...prev.slice(-(HISTORY_LIMIT - 1)), data])
          setMetrics(data.metrics)
        }
      }

      socket.onclose = () => {
        if (stopped) return
        setConnected(false)
        setSettled(true)
        reconnectTimer = setTimeout(connect, RECONNECT_DELAY_MS)
      }

      socket.onerror = () => socket?.close()
    }

    connect()

    return () => {
      stopped = true
      if (reconnectTimer) clearTimeout(reconnectTimer)
      socket?.close()
    }
  }, [])

  return { metrics, history, connected, settled }
}
