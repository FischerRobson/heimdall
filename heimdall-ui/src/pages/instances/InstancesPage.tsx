import { useCallback, useEffect, useState } from 'react'
import { HubInfo, InstanceSummary, dashboardUrl, worstIndex } from '../../types/hub'
import { apiUrl } from '../../utils/api'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 5000

type Column = { label: string, title: string, value: (i: InstanceSummary) => number | null, format: (v: number) => string }

const COLUMNS: Column[] = [
  { label: 'heap', title: 'heap used, % of max', value: i => i.heapPct, format: v => `${v}%` },
  { label: 'cpu', title: 'process CPU', value: i => i.cpuPct, format: v => `${v}%` },
  { label: 'req/s', title: 'requests per second, last minute', value: i => i.requestsPerSecond, format: v => String(v) },
  { label: 'worst p95', title: "the slowest endpoint's p95", value: i => i.worstP95Ms, format: v => `${v} ms` },
  { label: '5xx', title: '5xx share of the last minute', value: i => i.errorRatePct, format: v => `${v}%` },
  { label: 'alerts', title: 'alerts firing', value: i => i.firingAlerts, format: v => String(v) },
]

/** The hub: every instance side by side (heimdall.hub.instances, or heimdall-kubernetes). */
export function InstancesPage() {
  const [hub, setHub] = useState<HubInfo | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/hub'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: HubInfo) => {
        setHub(data)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  if (error && !hub) return <div className="p-6"><ErrorState text="could not load the instances" detail={error} onRetry={load} /></div>
  if (!hub) return <div className="p-6"><LoadingState /></div>
  if (hub.instances.length === 0) {
    return <div className="p-6"><EmptyState text="no instances" hint="list them in heimdall.hub.instances, or discover them with heimdall-kubernetes" /></div>
  }

  const worst = COLUMNS.map(c => worstIndex(hub.instances.map(c.value)))

  return (
    <div className="p-6 max-w-full overflow-x-auto">
      <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-4">Instances</h2>
      <table className="w-full font-mono text-xs">
        <thead>
          <tr className="text-gray-600 text-left">
            <th className="font-normal py-1 pr-3">instance</th>
            <th className="font-normal py-1 pr-3">status</th>
            {COLUMNS.map(c => <th key={c.label} className="font-normal py-1 pr-3 text-right" title={c.title}>{c.label}</th>)}
            <th className="font-normal py-1 pr-3">slowest endpoint</th>
            <th className="font-normal py-1 pr-3">uptime</th>
            <th className="font-normal py-1">version</th>
          </tr>
        </thead>
        <tbody>
          {hub.instances.map((instance, row) => (
            <tr key={instance.name} className="border-t border-gray-800/70 align-top">
              <td className="py-1.5 pr-3">
                <a href={dashboardUrl(instance)} target="_blank" rel="noopener noreferrer" className="text-sky-300 hover:underline">{instance.name}</a>
                <div className="text-gray-600" style={{ fontSize: '10px' }}>
                  {instance.source}{Object.entries(instance.labels).map(([k, v]) => ` · ${k} ${v}`).join('')}
                </div>
              </td>
              <td className="py-1.5 pr-3">
                <span className={instance.status === 'up' ? 'text-green-400' : instance.status === 'unauthorized' ? 'text-amber-400' : 'text-red-400'} title={instance.error ?? undefined}>
                  {instance.status}
                </span>
              </td>
              {COLUMNS.map((c, col) => {
                const v = c.value(instance)
                return (
                  <td key={c.label} className={`py-1.5 pr-3 text-right ${worst[col] === row ? 'text-rose-300' : 'text-gray-300'}`}>
                    {v == null ? '–' : c.format(v)}
                  </td>
                )
              })}
              <td className="py-1.5 pr-3 text-gray-400 break-all">{instance.worstEndpoint ?? '–'}</td>
              <td className="py-1.5 pr-3 text-gray-400">{instance.uptime ?? '–'}</td>
              <td className="py-1.5 text-gray-500">{instance.version ?? '–'}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>the worst value of each column is highlighted · open an instance for its own dashboard</p>
    </div>
  )
}
