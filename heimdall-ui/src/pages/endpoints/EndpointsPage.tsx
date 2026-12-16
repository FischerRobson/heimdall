import { useLiveChannel } from '../../hooks/useLive'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { EndpointStats } from '../../types/endpoints'
import { apiUrl } from '../../utils/api'
import { openPage } from '../../hooks/useHashPage'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'


type SortKey = 'calls' | 'requestsPerSecond' | 'errorRatePct' | 'clientErrors' | 'avgMs' | 'p50Ms' | 'p95Ms' | 'p99Ms' | 'maxMs' | 'route'

const COLUMNS: { key: SortKey, label: string, title: string }[] = [
  { key: 'requestsPerSecond', label: 'req/s', title: 'requests per second, last minute' },
  { key: 'calls', label: 'calls', title: 'since startup or the last reset' },
  { key: 'errorRatePct', label: 'err %', title: '5xx answers, last minute' },
  { key: 'clientErrors', label: '4xx', title: '4xx answers since startup — the caller\'s mistakes, not errors' },
  { key: 'avgMs', label: 'avg', title: 'mean time, ms' },
  { key: 'p50Ms', label: 'p50', title: 'median, ms' },
  { key: 'p95Ms', label: 'p95', title: '95% of requests are faster, ms' },
  { key: 'p99Ms', label: 'p99', title: '99% of requests are faster, ms' },
  { key: 'maxMs', label: 'max', title: 'slowest request, ms' },
]

const METHOD_COLORS: Record<string, string> = {
  GET: 'text-sky-400', POST: 'text-green-400', PUT: 'text-amber-400', PATCH: 'text-amber-400', DELETE: 'text-rose-400',
}

function ms(value: number) {
  if (value >= 1000) return `${(value / 1000).toFixed(2)}s`
  return value >= 10 ? `${value.toFixed(0)}` : value.toFixed(1)
}

// p95 as a share of the slowest p95 on the page, for the inline bar
function latencyColor(value: number) {
  if (value >= 1000) return 'bg-rose-500'
  if (value >= 300) return 'bg-amber-400'
  return 'bg-green-400'
}

export function EndpointsPage() {
  // a read-only session (heimdall.auth.read-token) gets no action buttons
  const admin = useFeature('admin')
  const [endpoints, setEndpoints] = useState<EndpointStats[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [sort, setSort] = useState<{ key: SortKey, desc: boolean }>({ key: 'calls', desc: true })

  const load = useCallback(() => {
    fetch(apiUrl('api/endpoints/stats'))
      .then(res => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`)
        return res.json()
      })
      .then((data: { endpoints: EndpointStats[] }) => {
        setEndpoints(data.endpoints)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(load, [load])

  // after the first load, every collection pushes the stats
  useLiveChannel<{ endpoints: EndpointStats[] }>('endpoints', ({ data }) => {
    setEndpoints(data.endpoints)
    setError(null)
  })

  const reset = () => {
    fetch(apiUrl('api/endpoints/stats'), { method: 'DELETE' }).then(load).catch(() => {})
  }

  const sorted = useMemo(() => {
    if (!endpoints) return []
    const factor = sort.desc ? -1 : 1
    return [...endpoints].sort((a, b) => {
      const av = a[sort.key]
      const bv = b[sort.key]
      return (typeof av === 'string' ? av.localeCompare(bv as string) : (av as number) - (bv as number)) * factor
    })
  }, [endpoints, sort])

  const slowestP95 = Math.max(1, ...sorted.map(e => e.p95Ms))

  const sortBy = (key: SortKey) =>
    setSort(prev => ({ key, desc: prev.key === key ? !prev.desc : key !== 'route' }))

  if (error && !endpoints) return <ErrorState text="could not load endpoint stats" detail={error} onRetry={load} />
  if (!endpoints) return <LoadingState />

  const arrow = (key: SortKey) => (sort.key === key ? (sort.desc ? ' ↓' : ' ↑') : '')

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center justify-between mb-5">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Endpoints</h2>
        {admin && (
          <button
            onClick={reset}
            disabled={endpoints.length === 0}
            className="font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-700 text-gray-400 hover:border-gray-500 hover:text-gray-200 hover:bg-white/5 transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
          >
            clear stats
          </button>
        )}
      </div>

      {endpoints.length === 0
        ? <EmptyState text="no requests yet" hint="every endpoint of the application shows up here once it is called" />
        : (
          <div className="overflow-x-auto">
            <table className="w-full font-mono text-xs">
              <thead>
                <tr className="text-gray-600 text-left">
                  <th className="py-2 pr-4 font-normal">
                    <button onClick={() => sortBy('route')} className="uppercase tracking-widest hover:text-gray-300">
                      endpoint{arrow('route')}
                    </button>
                  </th>
                  {COLUMNS.map(c => (
                    <th key={c.key} className="py-2 px-2 font-normal text-right" title={c.title}>
                      <button onClick={() => sortBy(c.key)} className="uppercase tracking-widest hover:text-gray-300">
                        {c.label}{arrow(c.key)}
                      </button>
                    </th>
                  ))}
                  <th className="py-2 pl-3 font-normal w-32" />
                </tr>
              </thead>
              <tbody>
                {sorted.map(e => (
                  <tr
                    key={`${e.httpMethod} ${e.route}`}
                    onClick={() => openPage('trace', { endpoint: `${e.httpMethod} ${e.route}` })}
                    title="show this endpoint's recent traces"
                    className="border-t border-gray-800/70 hover:bg-white/5 cursor-pointer"
                  >
                    <td className="py-2 pr-4 whitespace-nowrap">
                      <span className={`${METHOD_COLORS[e.httpMethod] ?? 'text-gray-400'} mr-2`}>{e.httpMethod}</span>
                      <span className="text-gray-200">{e.route}</span>
                    </td>
                    <td className="py-2 px-2 text-right text-gray-300">{e.requestsPerSecond.toFixed(2)}</td>
                    <td className="py-2 px-2 text-right text-gray-400">{e.calls}</td>
                    <td className={`py-2 px-2 text-right ${e.errorRatePct > 0 ? 'text-rose-400' : 'text-gray-600'}`}>
                      {e.errorRatePct.toFixed(1)}
                    </td>
                    <td className={`py-2 px-2 text-right ${e.clientErrors > 0 ? 'text-amber-400' : 'text-gray-600'}`}>{e.clientErrors}</td>
                    <td className="py-2 px-2 text-right text-gray-400">{ms(e.avgMs)}</td>
                    <td className="py-2 px-2 text-right text-gray-300">{ms(e.p50Ms)}</td>
                    <td className="py-2 px-2 text-right text-gray-200">{ms(e.p95Ms)}</td>
                    <td className="py-2 px-2 text-right text-gray-300">{ms(e.p99Ms)}</td>
                    <td className="py-2 px-2 text-right text-gray-500">{ms(e.maxMs)}</td>
                    <td className="py-2 pl-3">
                      <div className="h-1.5 rounded bg-gray-800" title={`p95 ${ms(e.p95Ms)} ms`}>
                        <div className={`h-1.5 rounded ${latencyColor(e.p95Ms)}`} style={{ width: `${(e.p95Ms / slowestP95) * 100}%` }} />
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            <p className="mt-3 font-mono text-gray-700" style={{ fontSize: '10px' }}>
              percentiles are estimated within 15% · req/s and err % cover the last minute · click a row for its traces
            </p>
          </div>
        )}
    </div>
  )
}
