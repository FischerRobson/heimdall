import { useCallback, useEffect, useState } from 'react'
import { FlameNode, PinnedEvent, ProfilingStatus } from '../../types/profiling'
import { deleteJson, getJson, postJson } from '../../utils/api'

const REFRESH_MS = 3000

interface Snapshot {
  status: ProfilingStatus
  tree: FlameNode
  pinned: PinnedEvent[]
}

export function useProfiling() {
  const [snapshot, setSnapshot] = useState<Snapshot | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    Promise.all([
      getJson<ProfilingStatus>('api/profiling/status'),
      getJson<FlameNode>('api/profiling/flamegraph'),
      getJson<PinnedEvent[]>('api/profiling/pinned'),
    ])
      .then(([status, tree, pinned]) => {
        setSnapshot({ status, tree, pinned })
        setError(null)
      })
      .catch((err: Error) => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  const run = useCallback((request: Promise<unknown>) => {
    request.then(load).catch((err: Error) => setError(err.message))
  }, [load])

  const post = useCallback((path: string) => run(postJson(path)), [run])
  const remove = useCallback((path: string) => run(deleteJson(path)), [run])

  return { ...snapshot, error, load, post, remove }
}
