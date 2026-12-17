import { useCallback, useEffect, useState } from 'react'
import { ChecksInfo } from '../../types/checks'
import { apiUrl } from '../../utils/api'
import { ago } from '../errors/ago'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 5000

function StatusPill({ status }: { status: string }) {
  const up = status === 'UP'
  return (
    <span className={`font-mono text-xs px-2 py-0.5 rounded ${up ? 'bg-green-950 text-green-400' : 'bg-red-950 text-red-400'}`}>
      {status}
    </span>
  )
}

/** The application's SmallRye Health checks (heimdall-health). */
export function ChecksPage() {
  const [info, setInfo] = useState<ChecksInfo | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback((refresh = false) => {
    fetch(apiUrl(`api/checks${refresh ? '?refresh=true' : ''}`))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: ChecksInfo) => {
        setInfo(data)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(() => load(), REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  if (error && !info) return <div className="p-6"><ErrorState text="could not load the health checks" detail={error} onRetry={() => load()} /></div>
  if (!info) return <div className="p-6"><LoadingState /></div>

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Health checks</h2>
        <StatusPill status={info.status} />
        <span className="font-mono text-xs text-gray-600">read {ago(info.readAt)}</span>
        <button
          onClick={() => load(true)}
          className="ml-auto font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-700 text-gray-500 hover:text-gray-200"
        >
          check now
        </button>
      </div>

      {info.checks.length === 0
        ? <EmptyState text="no health checks" hint="checks the application registers with SmallRye Health (@Liveness, @Readiness, @Startup) show up here" />
        : (
          <div className="grid gap-3 mb-8" style={{ gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))' }}>
            {info.checks.map(c => (
              <div key={c.name} className={`bg-gray-900 border rounded-lg p-3 ${c.status === 'UP' ? 'border-gray-800' : 'border-red-900'}`}>
                <div className="flex items-center gap-2 mb-2">
                  <span className="font-mono text-sm text-gray-200 truncate" title={c.name}>{c.name}</span>
                  <span className="ml-auto"><StatusPill status={c.status} /></span>
                </div>
                <div className="font-mono text-gray-600 mb-2" style={{ fontSize: '10px' }}>
                  {c.kinds.join(' · ')} · {c.status.toLowerCase()} for {ago(c.since).replace(' ago', '')}
                </div>
                {Object.keys(c.data).length > 0 && (
                  <dl className="font-mono text-xs grid gap-x-3" style={{ gridTemplateColumns: 'auto 1fr' }}>
                    {Object.entries(c.data).map(([k, v]) => (
                      <div key={k} className="contents">
                        <dt className="text-gray-500">{k}</dt>
                        <dd className="text-gray-300 break-all">{String(v)}</dd>
                      </div>
                    ))}
                  </dl>
                )}
              </div>
            ))}
          </div>
        )}

      <h3 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-2">Changes</h3>
      {info.history.length === 0
        ? <p className="font-mono text-xs text-gray-600">no status changes since start</p>
        : (
          <table className="font-mono text-xs">
            <tbody>
              {info.history.map(h => (
                <tr key={`${h.timestamp}-${h.check}-${h.to}`}>
                  <td className="pr-4 py-0.5 text-gray-600">{new Date(h.timestamp).toLocaleTimeString()}</td>
                  <td className="pr-4 py-0.5 text-gray-300">{h.check}</td>
                  <td className="py-0.5">
                    {h.from && <span className="text-gray-500">{h.from} → </span>}
                    <span className={h.to === 'UP' ? 'text-green-400' : 'text-red-400'}>{h.to}</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
    </div>
  )
}
