import { useEffect, useRef, useState } from 'react'
import { LogEntry } from '../../types/runtime'
import { wsUrl } from '../../utils/api'
import { mergeEntries } from './logLevels'

const MAX_ENTRIES = 2000
const RECONNECT_MS = 3000

export function useLogStream() {
  const [entries, setEntries] = useState<LogEntry[]>([])
  const [connected, setConnected] = useState(false)
  const [paused, setPaused] = useState(false)
  const [buffered, setBuffered] = useState<LogEntry[]>([])
  const pausedRef = useRef(false)

  useEffect(() => {
    let socket: WebSocket | null = null
    let timer: ReturnType<typeof setTimeout> | undefined
    let stopped = false
    const connect = () => {
      socket = new WebSocket(wsUrl('ws/logs'))
      socket.onopen = () => setConnected(true)
      socket.onmessage = event => {
        const batch: LogEntry[] = JSON.parse(event.data)
        if (pausedRef.current) setBuffered(prev => [...prev, ...batch].slice(-MAX_ENTRIES))
        else setEntries(prev => mergeEntries(prev, batch, MAX_ENTRIES))
      }
      socket.onclose = () => {
        setConnected(false)
        if (!stopped) timer = setTimeout(connect, RECONNECT_MS)
      }
      socket.onerror = () => socket?.close()
    }
    connect()
    return () => {
      stopped = true
      clearTimeout(timer)
      socket?.close()
    }
  }, [])

  const pause = () => {
    pausedRef.current = true
    setPaused(true)
  }

  const resume = () => {
    pausedRef.current = false
    setPaused(false)
    setEntries(prev => [...prev, ...buffered].slice(-MAX_ENTRIES))
    setBuffered([])
  }

  return { entries, connected, paused, bufferedCount: buffered.length, pause, resume }
}
