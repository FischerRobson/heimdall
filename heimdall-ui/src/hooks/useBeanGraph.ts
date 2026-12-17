import { useEffect, useState } from 'react'
import { BeanGraphData } from '../types/beans'
import { getJson } from '../utils/api'

const RETRY_MS = 5000

export interface BeanGraph {
  graph: BeanGraphData | null
  failed: boolean
}

export function useBeanGraph(): BeanGraph {
  const [graph, setGraph] = useState<BeanGraphData | null>(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    if (graph) return
    const controller = new AbortController()
    const load = () => getJson<BeanGraphData>('api/beans/graph', controller.signal)
      .then(data => {
        setGraph(data)
        setFailed(false)
      })
      .catch(() => {
        if (!controller.signal.aborted) setFailed(true)
      })
    load()
    const interval = setInterval(load, RETRY_MS)
    return () => {
      controller.abort()
      clearInterval(interval)
    }
  }, [graph])

  return { graph, failed }
}
