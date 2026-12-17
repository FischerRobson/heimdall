import { useLiveChannel } from '../../hooks/useLive'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { ErrorGroup } from '../../types/errors'
import { apiUrl } from '../../utils/api'
import { formatCount } from '../../utils/format'
import { openPage } from '../../hooks/useHashPage'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { ago } from './ago'

const SOURCE_TITLE: Record<string, string> = {
  trace: 'an HTTP request answered 5xx',
  method: 'thrown out of a monitored bean method',
  log: 'logged at ERROR with the exception',
}

/** Exceptions grouped by type and the application frame that threw them. */
export function ErrorsPage() {
  // a read-only session (heimdall.auth.read-token) gets no action buttons
  const admin = useFeature('admin')
  const [groups, setGroups] = useState<ErrorGroup[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [open, setOpen] = useState<string | null>(null)
  const [filter, setFilter] = useState('')
  const [now, setNow] = useState(() => Date.now())

  const load = useCallback(() => {
    fetch(apiUrl('api/errors'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: ErrorGroup[]) => {
        setGroups(data)
        setError(null)
        setNow(Date.now())
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(load, [load])

  // pushed when the errors change
  useLiveChannel<ErrorGroup[]>('errors', ({ data }) => {
    setGroups(data)
    setError(null)
    setNow(Date.now())
  })

  const clear = () => {
    fetch(apiUrl('api/errors'), { method: 'DELETE' }).then(load).catch(() => {})
  }

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    if (!groups || !needle) return groups ?? []
    return groups.filter(g => `${g.type} ${g.location} ${g.message ?? ''}`.toLowerCase().includes(needle))
  }, [groups, filter])

  if (error && !groups) return <div className="p-6"><ErrorState text="could not load errors" detail={error} onRetry={load} /></div>
  if (!groups) return <div className="p-6"><LoadingState /></div>

  const total = groups.reduce((sum, g) => sum + g.count, 0)

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5 flex-wrap">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Errors</h2>
        <span className="font-mono text-xs text-gray-600">{groups.length} kinds · {formatCount(total)} occurrences</span>
        <input
          type="text"
          placeholder="filter..."
          aria-label="filter errors"
          value={filter}
          onChange={e => setFilter(e.target.value)}
          className="ml-auto bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-56"
        />
        {admin && (
          <button
            onClick={clear}
            disabled={groups.length === 0}
            className="font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-700 text-gray-500 hover:text-gray-200 disabled:opacity-40"
          >
            clear
          </button>
        )}
      </div>

      {groups.length === 0
        ? <EmptyState text="no errors" hint="5xx responses, exceptions out of monitored beans and ERROR logs with an exception show up here, grouped" />
        : (
          <table className="w-full font-mono text-xs">
            <thead>
              <tr className="text-gray-600 text-left">
                <th className="font-normal py-1">error</th>
                <th className="font-normal py-1 text-right">count</th>
                <th className="font-normal py-1 text-right" title="occurrences in the last 60 seconds">last min</th>
                <th className="font-normal py-1 text-right">last seen</th>
                <th className="font-normal py-1 text-right">first seen</th>
              </tr>
            </thead>
            <tbody>
              {shown.map(g => {
                const isOpen = open === g.id
                return (
                  <tr key={g.id} className="border-t border-gray-800/70 align-top">
                    <td className="py-1.5 pr-3">
                      <button onClick={() => setOpen(isOpen ? null : g.id)} aria-expanded={isOpen} className="text-left w-full hover:bg-white/5 rounded px-1">
                        {g.kind === 'warning' && <span className="text-amber-400 mr-2">warning</span>}
                        <span className={g.kind === 'warning' ? 'text-amber-300' : 'text-rose-400'} title={g.type}>{simpleName(g.type)}</span>
                        <span className="text-gray-500"> at </span>
                        <span className="text-gray-200 break-all">{g.location}</span>
                        {g.message && <div className="text-gray-500 truncate max-w-3xl">{g.message}</div>}
                      </button>
                      {isOpen && (
                        <div className="mt-2 ml-1">
                          <div className="flex gap-2 mb-2 items-center flex-wrap">
                            {g.sources.map(s => (
                              <span key={s} title={SOURCE_TITLE[s]} className="px-1.5 py-0.5 rounded border border-gray-700 text-gray-400">{s}</span>
                            ))}
                            {g.traceIds.length > 0 && (
                              <button
                                onClick={() => openPage('trace', { ids: g.traceIds.join(',') })}
                                className="px-2 py-0.5 rounded border border-sky-500 text-sky-400 hover:bg-sky-400/10"
                              >
                                open {g.traceIds.length} traces →
                              </button>
                            )}
                          </div>
                          {g.message && <div className="text-gray-300 whitespace-pre-wrap break-all mb-2">{g.message}</div>}
                          <pre className="text-gray-500 whitespace-pre-wrap break-all">{g.stack.length ? g.stack.join('\n') : '(no stack: the response was a 5xx without an exception)'}</pre>
                        </div>
                      )}
                    </td>
                    <td className="py-1.5 pr-3 text-right text-gray-200">{formatCount(g.count)}</td>
                    <td className={`py-1.5 pr-3 text-right ${g.lastMinute > 0 ? 'text-amber-400' : 'text-gray-600'}`}>{formatCount(g.lastMinute)}</td>
                    <td className="py-1.5 pr-3 text-right text-gray-400" title={new Date(g.lastSeen).toLocaleString()}>{ago(g.lastSeen, now)}</td>
                    <td className="py-1.5 text-right text-gray-600" title={new Date(g.firstSeen).toLocaleString()}>{ago(g.firstSeen, now)}</td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        grouped by exception type and the first application frame · one exception seen by a bean, its trace and a log line counts once · messages masked · up to 200 kinds kept
      </p>
    </div>
  )
}

function simpleName(type: string) {
  return type.slice(type.lastIndexOf('.') + 1)
}
