import { useCallback, useEffect, useState } from 'react'
import { ThreadDump, ThreadDumpSummary } from '../../types/threads'
import { getJson, postJson } from '../../utils/api'

const HISTORY = 'api/threads/dumps'

function fetchDump(id: string) {
  return getJson<ThreadDump>(`${HISTORY}/${id}`)
}

function fetchHistory() {
  return getJson<ThreadDumpSummary[]>(HISTORY).then(list => (Array.isArray(list) ? list : []))
}

function chronological(a: ThreadDump, b: ThreadDump): [ThreadDump, ThreadDump] {
  return new Date(a.timestamp) <= new Date(b.timestamp) ? [a, b] : [b, a]
}

export function useThreadDumps() {
  const [history, setHistory] = useState<ThreadDumpSummary[]>([])
  const [dump, setDump] = useState<ThreadDump | null>(null)
  const [compareBase, setCompareBase] = useState<ThreadDump | null>(null)
  const [capturing, setCapturing] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let stopped = false
    fetchHistory()
      .then(list => {
        if (stopped) return undefined
        setHistory(list)
        return list.length > 0 ? fetchDump(list[0].id) : undefined
      })
      .then(latest => {
        if (latest && !stopped) setDump(latest)
      })
      .catch(() => undefined)
    return () => {
      stopped = true
    }
  }, [])

  const capture = useCallback(() => {
    setCapturing(true)
    setError(null)
    postJson<ThreadDump>('api/threads/dump')
      .then(captured => {
        setDump(captured)
        return fetchHistory().then(setHistory)
      })
      .catch((err: Error) => setError(`capture failed: ${err.message}`))
      .finally(() => setCapturing(false))
  }, [])

  const open = useCallback((id: string) => {
    setError(null)
    fetchDump(id)
      .then(opened => {
        setDump(opened)
        setCompareBase(base => (base?.id === opened.id ? null : base))
      })
      .catch((err: Error) => setError(`could not load dump: ${err.message}`))
  }, [])

  const toggleCompare = useCallback((id: string) => {
    if (compareBase?.id === id) {
      setCompareBase(null)
      return
    }
    fetchDump(id)
      .then(setCompareBase)
      .catch((err: Error) => setError(`could not load dump: ${err.message}`))
  }, [compareBase])

  const comparison = dump && compareBase && compareBase.id !== dump.id ? chronological(compareBase, dump) : null

  return { history, dump, compareBase, comparison, capturing, error, capture, open, toggleCompare }
}

export type ThreadDumps = ReturnType<typeof useThreadDumps>
