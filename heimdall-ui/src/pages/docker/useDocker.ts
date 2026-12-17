import { useEffect, useState } from 'react'
import { DockerContainer, DockerHost } from '../../types/docker'
import { HttpError, getJson } from '../../utils/api'

const REFRESH_MS = 5000

export type Unavailable = 'module' | 'daemon' | null

interface DockerState {
  containers: DockerContainer[]
  hostMemory: number | null
  unavailable: Unavailable
  loading: boolean
}

function readHost(): Promise<{ unavailable: Unavailable, memory: number | null }> {
  return getJson<DockerHost>('api/docker/host').then(
    host => ({ unavailable: null, memory: host.totalMemory || null }),
    (err: unknown) => ({ unavailable: err instanceof HttpError && err.status === 404 ? 'module' : 'daemon', memory: null }),
  )
}

function readContainers(): Promise<DockerContainer[]> {
  return getJson<DockerContainer[]>('api/docker/containers').then(data => (Array.isArray(data) ? data : []), () => [])
}

export function useDocker(): DockerState {
  const [state, setState] = useState<DockerState>({ containers: [], hostMemory: null, unavailable: null, loading: true })

  useEffect(() => {
    let inFlight = false
    let stopped = false
    const refresh = () => {
      if (inFlight || stopped) return
      inFlight = true
      Promise.all([readHost(), readContainers()])
        .then(([host, containers]) => {
          if (stopped) return
          setState(prev => ({ containers, hostMemory: host.memory ?? prev.hostMemory, unavailable: host.unavailable, loading: false }))
          if (host.unavailable === 'module') stopped = true
        })
        .finally(() => {
          inFlight = false
        })
    }

    refresh()
    const interval = setInterval(refresh, REFRESH_MS)
    return () => {
      stopped = true
      clearInterval(interval)
    }
  }, [])

  return state
}
