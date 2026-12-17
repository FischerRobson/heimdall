import { useCallback, useEffect, useState } from 'react'
import { DatabaseInfo, SqlStats } from '../../types/database'
import { apiUrl } from '../../utils/api'
import { formatCount } from '../../utils/format'
import { useFeature } from '../../hooks/useFeatures'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 5000
type View = 'mostTime' | 'slowest' | 'mostFrequent'
const VIEWS: { key: View, label: string }[] = [
  { key: 'mostTime', label: 'most time' },
  { key: 'slowest', label: 'slowest' },
  { key: 'mostFrequent', label: 'most frequent' },
]

const HIBERNATE_CARDS: { key: string, label: string }[] = [
  { key: 'queries', label: 'queries' },
  { key: 'statementsPrepared', label: 'statements' },
  { key: 'transactions', label: 'transactions' },
  { key: 'entitiesLoaded', label: 'entities loaded' },
  { key: 'entitiesFetched', label: 'entities fetched' },
  { key: 'collectionsFetched', label: 'collections fetched' },
  { key: 'secondLevelCacheHits', label: '2nd-level cache hits' },
  { key: 'secondLevelCacheMisses', label: '2nd-level cache misses' },
  { key: 'optimisticFailures', label: 'optimistic failures' },
]

/** Hibernate ORM (heimdall-hibernate): statistics and the statements Heimdall saw. */
export function DatabasePage() {
  const [info, setInfo] = useState<DatabaseInfo | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [view, setView] = useState<View>('mostTime')
  const admin = useFeature('admin')

  const load = useCallback(() => {
    fetch(apiUrl('api/database'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: DatabaseInfo) => {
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

  if (error && !info) return <div className="p-6"><ErrorState text="could not load database statistics" detail={error} onRetry={load} /></div>
  if (!info) return <div className="p-6"><LoadingState /></div>

  const rows: SqlStats[] = info[view]

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5 flex-wrap">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Database</h2>
        <span className="font-mono text-xs text-gray-400">{info.statementsPerSecond} statements/s · {formatCount(info.statementsLastMinute)} last minute</span>
        {admin && (
          <button
            onClick={() => fetch(apiUrl('api/database'), { method: 'DELETE' }).then(load).catch(() => {})}
            className="ml-auto font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-700 text-gray-500 hover:text-gray-200"
          >
            clear stats
          </button>
        )}
      </div>

      {info.hibernate
        ? (
          <div className="grid grid-cols-3 gap-3 mb-6">
            {HIBERNATE_CARDS.map(c => (
              <div key={c.key} className="bg-gray-900 border border-gray-800 rounded-lg px-3 py-2">
                <div className="font-mono text-gray-600 uppercase tracking-widest" style={{ fontSize: '9px' }}>{c.label}</div>
                <div className="font-mono text-lg text-gray-200">{formatCount(Number(info.hibernate?.[c.key] ?? 0))}</div>
              </div>
            ))}
          </div>
        )
        : <p className="font-mono text-xs text-amber-400 mb-4">Hibernate statistics are off (quarkus.hibernate-orm.statistics=false)</p>}

      <div className="flex gap-2 mb-3" role="tablist">
        {VIEWS.map(v => (
          <button
            key={v.key}
            role="tab"
            aria-selected={view === v.key}
            onClick={() => setView(v.key)}
            className={`font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border ${
              view === v.key ? 'border-green-400 text-green-400 bg-green-400/5' : 'border-gray-700 text-gray-500 hover:text-gray-300'
            }`}
          >
            {v.label}
          </button>
        ))}
      </div>

      {rows.length === 0
        ? <EmptyState text="no statements yet" hint="SQL that Hibernate runs shows up here, normalized: values never appear" />
        : (
          <table className="w-full font-mono text-xs">
            <thead>
              <tr className="text-gray-600 text-left">
                <th className="font-normal py-1">statement</th>
                <th className="font-normal py-1 text-right">count</th>
                <th className="font-normal py-1 text-right">avg</th>
                <th className="font-normal py-1 text-right">max</th>
                <th className="font-normal py-1 text-right">total</th>
              </tr>
            </thead>
            <tbody>
              {rows.map(r => (
                <tr key={r.sql} className="border-t border-gray-800/70 align-top">
                  <td className="py-1 pr-3 text-gray-300 break-all">{r.sql}</td>
                  <td className="py-1 pr-3 text-right text-gray-200">{formatCount(r.count)}</td>
                  <td className="py-1 pr-3 text-right text-gray-400">{r.timed ? `${r.avgMs} ms` : '–'}</td>
                  <td className="py-1 pr-3 text-right text-gray-400">{r.timed ? `${r.maxMs} ms` : '–'}</td>
                  <td className="py-1 text-right text-gray-400">{r.timed ? `${r.totalMs} ms` : '–'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        {info.timed ? 'times measured per JDBC execution' : 'no timing yet (hibernate.session.events.auto is not SqlTimingListener)'}
        {' '}· N+1 queries show as warnings on the errors page
      </p>
    </div>
  )
}
