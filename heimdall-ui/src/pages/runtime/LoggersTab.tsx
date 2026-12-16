import { useCallback, useEffect, useMemo, useState } from 'react'
import { LoggerView } from '../../types/runtime'
import { apiUrl } from '../../utils/api'
import { ErrorState, LoadingState } from '../../components/PageState'

const LEVELS = ['TRACE', 'DEBUG', 'INFO', 'WARN', 'ERROR', 'OFF']

export function LoggersTab() {
  const [loggers, setLoggers] = useState<LoggerView[] | null>(null)
  const [canChange, setCanChange] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [filter, setFilter] = useState('')
  const [onlyChanged, setOnlyChanged] = useState(false)

  const load = useCallback(() => {
    fetch(apiUrl('api/logs/loggers'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: { canChange: boolean, loggers: LoggerView[] }) => {
        setLoggers(data.loggers)
        setCanChange(data.canChange)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(load, [load])

  const update = (name: string, level: string | null) => {
    const url = apiUrl(`api/logs/loggers/${encodeURIComponent(name)}`)
    const request = level
      ? fetch(url, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ level }) })
      : fetch(url, { method: 'DELETE' })
    request
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((view: LoggerView) => setLoggers(prev => {
        if (!prev) return prev
        // a new name (typed by hand) goes on top
        return prev.some(l => l.name === view.name) ? prev.map(l => (l.name === view.name ? view : l)) : [view, ...prev]
      }))
      .catch(err => setError(err.message))
  }

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    return (loggers ?? []).filter(l => (!onlyChanged || l.changed) && (!needle || l.name.toLowerCase().includes(needle)))
  }, [loggers, filter, onlyChanged])

  if (error && !loggers) return <ErrorState text="could not load loggers" detail={error} onRetry={load} />
  if (!loggers) return <LoadingState />

  const typed = filter.trim()
  const canAdd = canChange && typed.length > 0 && !loggers.some(l => l.name === typed)

  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <input
          type="text"
          placeholder="logger name, e.g. com.example"
          aria-label="filter loggers"
          value={filter}
          onChange={e => setFilter(e.target.value)}
          className="bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-72"
        />
        {canAdd && (
          <button
            onClick={() => update(typed, 'DEBUG')}
            className="font-mono text-xs px-3 py-1.5 rounded border border-sky-500 text-sky-400 hover:bg-sky-400/10"
          >
            set {typed} to DEBUG
          </button>
        )}
        <label className="flex items-center gap-1.5 font-mono text-xs text-gray-500">
          <input type="checkbox" checked={onlyChanged} onChange={e => setOnlyChanged(e.target.checked)} />
          changed only
        </label>
        {!canChange && <span className="font-mono text-xs text-gray-600">read-only (heimdall.features.log-levels)</span>}
      </div>
      <div className="max-h-[28rem] overflow-y-auto">
        <table className="w-full font-mono text-xs">
          <thead className="sticky top-0 bg-gray-950">
            <tr className="text-gray-600 text-left">
              <th className="font-normal py-1">logger</th>
              <th className="font-normal py-1">level</th>
              <th className="font-normal py-1">effective</th>
              <th className="font-normal py-1" />
            </tr>
          </thead>
          <tbody>
            {shown.slice(0, 500).map(l => (
              <tr key={l.name} className="border-t border-gray-800/70">
                <td className={`py-1 pr-3 break-all ${l.changed ? 'text-sky-300' : 'text-gray-300'}`}>{l.name}</td>
                <td className="py-1 pr-3">
                  <select
                    disabled={!canChange}
                    value={l.level ?? ''}
                    aria-label={`level of ${l.name}`}
                    onChange={e => update(l.name, e.target.value || null)}
                    className="bg-gray-900 border border-gray-700 rounded px-1 py-0.5 text-gray-200 disabled:opacity-50"
                  >
                    <option value="">(as configured)</option>
                    {LEVELS.map(level => <option key={level} value={level}>{level}</option>)}
                  </select>
                </td>
                <td className="py-1 pr-3 text-gray-500">{l.effectiveLevel}</td>
                <td className="py-1 text-right">
                  {l.changed && canChange && (
                    <button onClick={() => update(l.name, null)} className="text-gray-500 hover:text-gray-200" title="back to the level it had before">
                      reset
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {shown.length > 500 && <p className="mt-2 font-mono text-xs text-gray-600">showing 500 of {shown.length} — narrow the filter</p>}
      </div>
      <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        changes last until restart · levels below quarkus.log.min-level (DEBUG by default) are removed at build time
      </p>
    </div>
  )
}
