import { useCallback, useEffect, useState } from 'react'
import { PodsInfo } from '../../types/hub'
import { apiUrl } from '../../utils/api'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 10000

function resources(values: Record<string, string>) {
  const entries = Object.entries(values)
  return entries.length === 0 ? '–' : entries.map(([k, v]) => `${k} ${v}`).join(' · ')
}

/** The pods heimdall-kubernetes watches: limits, restarts and why, probes, events. */
export function KubernetesPage() {
  const [info, setInfo] = useState<PodsInfo | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/kubernetes/pods'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: PodsInfo) => {
        setInfo(data)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  if (error && !info) return <div className="p-6"><ErrorState text="could not load the pods" detail={error} onRetry={load} /></div>
  if (!info) return <div className="p-6"><LoadingState /></div>
  if (!info.available) return <div className="p-6"><ErrorState text="Kubernetes can't be reached" detail={info.error} onRetry={load} /></div>

  const pods = info.pods ?? []
  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-4">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Kubernetes</h2>
        <span className="font-mono text-xs text-gray-500">namespace {info.namespace}{info.selector ? ` · ${info.selector}` : ' · this pod'}</span>
      </div>
      {pods.length === 0 && <EmptyState text="no pods" hint="set heimdall.kubernetes.selector to watch more than this application's own pod" />}
      <div className="grid gap-4">
        {pods.map(pod => (
          <div key={pod.name} className={`bg-gray-900 border rounded-lg p-4 ${pod.restarts > 0 ? 'border-amber-900' : 'border-gray-800'}`}>
            <div className="flex items-center gap-3 mb-2 flex-wrap">
              <span className="font-mono text-sm text-gray-200">{pod.name}</span>
              {pod.self && <span className="font-mono text-xs text-sky-300">this pod</span>}
              <span className={`font-mono text-xs ${pod.phase === 'Running' ? 'text-green-400' : 'text-amber-400'}`}>{pod.phase}</span>
              <span className="font-mono text-xs text-gray-500">node {pod.node ?? '–'} · {pod.podIp ?? 'no ip'}</span>
              <span className={`ml-auto font-mono text-xs ${pod.restarts > 0 ? 'text-amber-400' : 'text-gray-500'}`}>{pod.restarts} restarts</span>
            </div>
            {pod.containers.map(c => (
              <div key={c.name} className="font-mono text-xs border-t border-gray-800 pt-2 mt-2 grid gap-1">
                <div>
                  <span className="text-gray-300">{c.name}</span> <span className="text-gray-600">{c.image}</span>
                  <span className={`ml-2 ${c.ready ? 'text-green-400' : 'text-amber-400'}`}>{c.ready ? 'ready' : 'not ready'}</span>
                  <span className="ml-2 text-gray-500">{c.state}</span>
                </div>
                {c.lastTermination && <div className="text-rose-300">last ended: {c.lastTermination}</div>}
                <div className="text-gray-500">requests {resources(c.requests)} · limits {resources(c.limits)}</div>
                {Object.entries(c.probes).map(([kind, how]) => <div key={kind} className="text-gray-500">{kind}: {how}</div>)}
              </div>
            ))}
            {pod.events.length > 0 && (
              <div className="border-t border-gray-800 pt-2 mt-2 grid gap-0.5">
                {pod.events.map((e, i) => (
                  <div key={i} className="font-mono text-xs">
                    <span className={e.type === 'Warning' ? 'text-amber-400' : 'text-gray-500'}>{e.reason}</span>
                    <span className="text-gray-400"> {e.message}</span>
                    {e.count && e.count > 1 && <span className="text-gray-600"> ×{e.count}</span>}
                    {e.lastSeen && <span className="text-gray-600"> · {e.lastSeen}</span>}
                  </div>
                ))}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}
