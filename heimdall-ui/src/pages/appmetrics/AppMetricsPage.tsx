import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { MeterInfo, MeterValue } from '../../types/appmetrics'
import { apiUrl } from '../../utils/api'
import { SeriesChart, SeriesPoint } from '../../components/SeriesChart'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Mode, Reading, derive, formatNumber, meterKey, modeLabel, modesFor } from './series'

const POLL_MS = 3000
const MAX_READINGS = 100          // 5 minutes at 3 s
const MAX_WATCHED = 8
const STORAGE_KEY = 'heimdall.appMetrics.watched'
// the JVM pages already show these better
const JVM_PREFIX = /^(jvm|process|system|executor|netty)\./
const COLORS = ['#4ade80', '#38bdf8', '#f59e0b', '#a78bfa', '#f472b6', '#2dd4bf', '#fb7185', '#facc15']

interface Watched {
  meter: MeterInfo
  mode: Mode
}

function loadWatched(): Watched[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as Watched[]).slice(0, MAX_WATCHED) : []
  } catch {
    return []
  }
}

/** Any Micrometer meter of the application, picked from a list and charted live. */
export function AppMetricsPage() {
  const [meters, setMeters] = useState<MeterInfo[] | null>(null)
  const [available, setAvailable] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [filter, setFilter] = useState('')
  const [showJvm, setShowJvm] = useState(false)
  const [watched, setWatched] = useState<Watched[]>(loadWatched)
  const [readings, setReadings] = useState<Record<string, Reading[]>>({})
  const watchedRef = useRef(watched)

  watchedRef.current = watched

  const loadList = useCallback(() => {
    fetch(apiUrl('api/app-metrics'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: { available: boolean, meters: MeterInfo[] }) => {
        setAvailable(data.available)
        setMeters(data.meters)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(loadList, [loadList])

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(watched))
  }, [watched])

  // one read per watched meter every 3 s; the series is built here, not on the server
  useEffect(() => {
    const poll = () => {
      for (const { meter } of watchedRef.current) {
        const params = new URLSearchParams({ name: meter.name })
        Object.entries(meter.tags).forEach(([k, v]) => params.append('tag', `${k}:${v}`))
        fetch(apiUrl(`api/app-metrics/value?${params}`))
          .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
          .then((values: MeterValue[]) => {
            const key = meterKey(meter)
            const exact = values.find(v => meterKey(v) === key) ?? values[0]
            if (!exact) return
            setReadings(prev => ({
              ...prev,
              [key]: [...(prev[key] ?? []), { t: Date.now(), values: exact.values }].slice(-MAX_READINGS),
            }))
          })
          .catch(() => { /* the meter may be gone; keep what we have */ })
      }
    }
    poll()
    const interval = setInterval(poll, POLL_MS)
    return () => clearInterval(interval)
  }, [watched.length])

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    return (meters ?? []).filter(m => (showJvm || !JVM_PREFIX.test(m.name))
      && (!needle || meterKey(m).toLowerCase().includes(needle) || m.description?.toLowerCase().includes(needle)))
  }, [meters, filter, showJvm])

  const watchedKeys = new Set(watched.map(w => meterKey(w.meter)))

  const toggle = (meter: MeterInfo) => {
    const key = meterKey(meter)
    setWatched(prev => (prev.some(w => meterKey(w.meter) === key)
      ? prev.filter(w => meterKey(w.meter) !== key)
      : prev.length >= MAX_WATCHED ? prev : [...prev, { meter, mode: modesFor(meter.type)[0] }]))
  }

  const setMode = (key: string, mode: Mode) =>
    setWatched(prev => prev.map(w => (meterKey(w.meter) === key ? { ...w, mode } : w)))

  if (error && !meters) return <div className="p-6"><ErrorState text="could not load the meters" detail={error} onRetry={loadList} /></div>
  if (!meters) return <div className="p-6"><LoadingState /></div>
  if (!available) {
    return <div className="p-6"><EmptyState text="no Micrometer registry" hint="add a registry (e.g. quarkus-micrometer-registry-prometheus) to the application" /></div>
  }

  return (
    <div className="p-6 max-w-full grid grid-cols-5 gap-5">
      <div className="col-span-2">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-3">Meters</h2>
        <input
          type="text"
          placeholder="filter name, tag or description..."
          aria-label="filter meters"
          value={filter}
          onChange={e => setFilter(e.target.value)}
          className="w-full bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 mb-2"
        />
        <label className="flex items-center gap-1.5 font-mono text-xs text-gray-500 mb-2">
          <input type="checkbox" checked={showJvm} onChange={e => setShowJvm(e.target.checked)} />
          include jvm.*, process.*, system.*
          <button onClick={loadList} className="ml-auto text-gray-500 hover:text-gray-200">refresh</button>
        </label>
        <ul className="max-h-[34rem] overflow-y-auto font-mono text-xs">
          {shown.length === 0 && <li className="text-gray-600 py-2">no meters match</li>}
          {shown.map(m => {
            const key = meterKey(m)
            const on = watchedKeys.has(key)
            return (
              <li key={key}>
                <button
                  onClick={() => toggle(m)}
                  aria-pressed={on}
                  disabled={!on && watched.length >= MAX_WATCHED}
                  title={m.description ?? undefined}
                  className={`w-full text-left px-2 py-1 rounded border-t border-gray-800/70 hover:bg-white/5 disabled:opacity-40 ${on ? 'text-green-400' : 'text-gray-300'}`}
                >
                  <span>{m.name}</span>
                  <span className="text-gray-600"> {m.type}</span>
                  {Object.keys(m.tags).length > 0 && (
                    <div className="text-gray-600 truncate">{Object.entries(m.tags).map(([k, v]) => `${k}=${v}`).join(' ')}</div>
                  )}
                </button>
              </li>
            )
          })}
        </ul>
      </div>

      <div className="col-span-3">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-3">
          Watching <span className="text-gray-600">{watched.length}/{MAX_WATCHED}</span>
        </h2>
        {watched.length === 0 && <EmptyState text="pick meters on the left to chart them" hint="counters are shown per second, timers as the mean time of the calls in each 3 s interval" />}
        <div className="space-y-4">
          {watched.map(({ meter, mode }, i) => {
            const key = meterKey(meter)
            const series = readings[key] ?? []
            const data: SeriesPoint[] = series.map((r, j) => ({
              time: new Date(r.t).toLocaleTimeString(),
              value: derive(meter.type, mode, r, series[j - 1]),
            }))
            const last = [...data].reverse().find(p => p.value != null)?.value
            const color = COLORS[i % COLORS.length]
            return (
              <div key={key} className="border border-gray-800 rounded-lg p-3">
                <div className="flex items-center gap-2 font-mono text-xs mb-1">
                  <span className="text-gray-200 truncate" title={key}>{key}</span>
                  <span className="ml-auto text-lg" style={{ color }}>{last != null ? formatNumber(last) : '–'}</span>
                </div>
                <div className="flex items-center gap-2 font-mono text-xs text-gray-500 mb-1">
                  {modesFor(meter.type).length > 1
                    ? (
                      <select
                        value={mode}
                        aria-label={`what to plot of ${key}`}
                        onChange={e => setMode(key, e.target.value as Mode)}
                        className="bg-gray-900 border border-gray-700 rounded px-1 py-0.5 text-gray-300"
                      >
                        {modesFor(meter.type).map(m => <option key={m} value={m}>{modeLabel(m, meter)}</option>)}
                      </select>
                    )
                    : <span>{modeLabel(mode, meter)}</span>}
                  <button onClick={() => toggle(meter)} className="ml-auto hover:text-gray-200">remove</button>
                </div>
                {data.filter(p => p.value != null).length < 2
                  ? <div className="h-[90px] flex items-center justify-center text-gray-600 font-mono text-xs">collecting…</div>
                  : <SeriesChart data={data} color={color} id={`am-${i}`} name={modeLabel(mode, meter)} height={90} format={formatNumber} />}
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}
