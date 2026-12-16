import { useMemo, useState } from 'react'
import { ClassHistogram } from '../../types/diagnostics'
import { apiUrl } from '../../utils/api'
import { formatBytes, formatCount } from '../../utils/format'
import { downloadCsv, timestampedName } from '../../utils/download'
import { EmptyState, ErrorState } from '../../components/PageState'
import { compareHistograms, growing } from './histogram'

const button = 'font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all disabled:opacity-50'

/** Objects per class, captured on demand; two captures in a row show what grew. */
export function HistogramTab() {
  const [current, setCurrent] = useState<ClassHistogram | null>(null)
  const [previous, setPrevious] = useState<ClassHistogram | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [filter, setFilter] = useState('')
  const [onlyGrowing, setOnlyGrowing] = useState(false)

  const capture = (live: boolean) => {
    setRunning(true)
    setError(null)
    fetch(apiUrl(`api/diagnostics/histogram?live=${live}&top=500`), { method: 'POST' })
      .then(async res => {
        if (!res.ok) throw new Error((await res.json().catch(() => null))?.message ?? `HTTP ${res.status}`)
        return res.json()
      })
      .then((h: ClassHistogram) => {
        setPrevious(current)
        setCurrent(h)
      })
      .catch(err => setError(err.message))
      .finally(() => setRunning(false))
  }

  const rows = useMemo(() => {
    if (!current) return []
    const all = compareHistograms(current, previous)
    const base = onlyGrowing ? growing(all) : all
    const needle = filter.trim().toLowerCase()
    return needle ? base.filter(r => r.className.toLowerCase().includes(needle)) : base
  }, [current, previous, filter, onlyGrowing])

  const exportCsv = () => current && downloadCsv(`${timestampedName('heimdall-histogram')}.csv`,
    ['class', 'module', 'instances', 'bytes', 'delta_instances', 'delta_bytes'],
    rows.map(r => [r.className, r.module, r.instances, r.bytes, r.deltaInstances, r.deltaBytes]))

  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <button onClick={() => capture(false)} disabled={running} className={`${button} border-green-400 text-green-400 hover:bg-green-400/10`}
          title="Counts every object in the heap, garbage included. No GC.">
          {running ? 'capturing…' : 'capture'}
        </button>
        <button onClick={() => capture(true)} disabled={running} className={`${button} border-gray-700 text-gray-400 hover:border-amber-400 hover:text-amber-400`}
          title="Runs a full GC first and counts only reachable objects: slower, but garbage doesn't hide a leak">
          capture live (full gc)
        </button>
        {current && (
          <>
            <input
              type="text"
              placeholder="filter class..."
              aria-label="filter classes"
              value={filter}
              onChange={e => setFilter(e.target.value)}
              className="bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-56"
            />
            {previous && (
              <label className="flex items-center gap-1.5 font-mono text-xs text-gray-500">
                <input type="checkbox" checked={onlyGrowing} onChange={e => setOnlyGrowing(e.target.checked)} />
                only what grew
              </label>
            )}
            <button onClick={exportCsv} className="ml-auto font-mono text-xs text-gray-500 hover:text-gray-200">csv</button>
          </>
        )}
      </div>

      {error && <ErrorState text="could not take the histogram" detail={error} />}
      {!current && !error && (
        <EmptyState
          text="no capture yet"
          hint="capture once, use the app for a while, capture again: classes that keep growing are where memory goes"
        />
      )}
      {current && (
        <>
          <p className="font-mono text-xs text-gray-500 mb-2">
            {formatCount(current.classes)} classes · {formatCount(current.totalInstances)} objects · {formatBytes(current.totalBytes)}
            {' '}· {current.live ? 'live objects (after full GC)' : 'all objects (garbage included)'} · took {current.tookMs} ms
            {previous && <span className="text-sky-400"> · Δ vs previous capture</span>}
          </p>
          <div className="max-h-[32rem] overflow-y-auto">
            <table className="w-full font-mono text-xs">
              <thead className="sticky top-0 bg-gray-950">
                <tr className="text-gray-600 text-left">
                  <th className="font-normal py-1">class</th>
                  <th className="font-normal py-1 text-right">instances</th>
                  <th className="font-normal py-1 text-right">size</th>
                  <th className="font-normal py-1 text-right">%</th>
                  {previous && <th className="font-normal py-1 text-right">Δ size</th>}
                  {previous && <th className="font-normal py-1 text-right">Δ instances</th>}
                </tr>
              </thead>
              <tbody>
                {rows.map(r => (
                  <tr key={r.className} className="border-t border-gray-800/70">
                    <td className="py-1 pr-3 text-gray-200 break-all" title={r.module ?? undefined}>{r.className}</td>
                    <td className="py-1 pr-3 text-right text-gray-400">{formatCount(r.instances)}</td>
                    <td className="py-1 pr-3 text-right text-gray-300">{formatBytes(r.bytes)}</td>
                    <td className="py-1 pr-3 text-right text-gray-500">{current.totalBytes ? ((r.bytes / current.totalBytes) * 100).toFixed(1) : '–'}</td>
                    {previous && <td className={`py-1 pr-3 text-right ${delta(r.deltaBytes)}`}>{r.deltaBytes == null ? '–' : signed(formatBytes(r.deltaBytes), r.deltaBytes)}</td>}
                    {previous && <td className={`py-1 text-right ${delta(r.deltaInstances)}`}>{r.deltaInstances == null ? '–' : signed(formatCount(r.deltaInstances), r.deltaInstances)}</td>}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
      <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        the JVM stops at a safepoint while the heap is walked (longer on big heaps) · top 500 classes by size
      </p>
    </div>
  )
}

function delta(value: number | null) {
  if (value == null || value === 0) return 'text-gray-600'
  return value > 0 ? 'text-amber-400' : 'text-green-400'
}

function signed(text: string, value: number) {
  return value > 0 ? `+${text}` : text
}

export function HistogramOff() {
  return <EmptyState text="class histogram is turned off" hint="heimdall.features.heap-histogram=true (off in prod unless set: it pauses the JVM briefly)" />
}
