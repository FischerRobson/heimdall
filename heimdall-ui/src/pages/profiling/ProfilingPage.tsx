import { useCallback, useEffect, useState } from 'react'
import { FlameNode, PinnedEvent, ProfilingStatus } from '../../types/profiling'
import { apiUrl } from '../../utils/api'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { FlameGraph } from './FlameGraph'

const REFRESH_MS = 3000

async function call<T>(path: string, method = 'GET'): Promise<T> {
  const res = await fetch(apiUrl(path), { method })
  if (!res.ok) {
    const body = await res.json().catch(() => null)
    throw new Error(body?.message ?? `HTTP ${res.status}`)
  }
  return res.status === 204 ? (undefined as T) : res.json()
}

/** CPU sampling (flame graph), virtual thread pinning and JFR recordings. */
export function ProfilingPage() {
  const [status, setStatus] = useState<ProfilingStatus | null>(null)
  const [tree, setTree] = useState<FlameNode | null>(null)
  const [pinned, setPinned] = useState<PinnedEvent[]>([])
  const [error, setError] = useState<string | null>(null)
  const [search, setSearch] = useState('')
  const [seconds, setSeconds] = useState(60)
  const [openPinned, setOpenPinned] = useState<number | null>(null)

  const load = useCallback(() => {
    Promise.all([
      call<ProfilingStatus>('api/profiling/status'),
      call<FlameNode>('api/profiling/flamegraph'),
      call<PinnedEvent[]>('api/profiling/pinned'),
    ])
      .then(([s, t, p]) => {
        setStatus(s)
        setTree(t)
        setPinned(p)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  const act = (path: string, method = 'POST') => call(path, method).then(load).catch(err => setError(err.message))

  if (error && !status) return <div className="p-6"><ErrorState text="could not load profiling" detail={error} onRetry={load} /></div>
  if (!status) return <div className="p-6"><LoadingState /></div>
  if (!status.sampling.available) {
    return <div className="p-6"><EmptyState text="JFR is not available in this JVM" hint="a native image built without JFR support, for instance" /></div>
  }

  const sampling = status.sampling.sampling
  const recording = status.recording.state
  const button = 'font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all'

  return (
    <div className="p-6 max-w-full space-y-6">
      <section>
        <div className="flex flex-wrap items-center gap-2 mb-3">
          <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mr-3">CPU flame graph</h2>
          {sampling
            ? <button onClick={() => act('api/profiling/sampling/stop')} className={`${button} border-rose-400 text-rose-400`}>stop sampling</button>
            : <button onClick={() => act('api/profiling/sampling/start')} className={`${button} border-green-400 text-green-400 hover:bg-green-400/10`}>start sampling</button>}
          <button onClick={() => act('api/profiling/sampling', 'DELETE')} className={`${button} border-gray-700 text-gray-500 hover:text-gray-300`}>clear</button>
          <span className="font-mono text-xs text-gray-500">
            {status.sampling.samples} samples{sampling && <span className="text-green-400"> · ● sampling every 20 ms</span>}
          </span>
          <input
            type="text"
            placeholder="highlight frames..."
            aria-label="search frames"
            value={search}
            onChange={e => setSearch(e.target.value)}
            className="ml-auto bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-56"
          />
        </div>
        {tree && tree.value > 0
          ? <FlameGraph root={tree} search={search} />
          : <EmptyState text="no samples yet" hint={sampling ? 'samples are taken from threads running on a CPU — put some load on the app' : 'start sampling to see where CPU time goes'} />}
        <p className="mt-2 font-mono text-gray-600" style={{ fontSize: '10px' }}>
          width = share of samples · calls grow downward · click to zoom · sampling stops by itself after 5 minutes without this page open
        </p>
      </section>

      <section>
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-3">
          Virtual thread pinning <span className="text-gray-600 normal-case tracking-normal">(≥ 20 ms, while sampling)</span>
        </h2>
        {pinned.length === 0
          ? <EmptyState text="no pinning recorded" hint="a virtual thread blocked while holding its carrier (synchronized before JDK 24, native frames) shows up here" />
          : (
            <table className="w-full font-mono text-xs">
              <tbody>
                {pinned.map((p, i) => (
                  <tr key={`${p.timestamp}-${i}`} className="border-t border-gray-800/70 align-top">
                    <td className="py-1 pr-3 text-gray-500 whitespace-nowrap">{new Date(p.timestamp).toLocaleTimeString()}</td>
                    <td className="py-1 pr-3 text-amber-400 whitespace-nowrap">{p.durationMs} ms</td>
                    <td className="py-1 pr-3 text-gray-400">{p.thread}</td>
                    <td className="py-1">
                      <button onClick={() => setOpenPinned(openPinned === i ? null : i)} className="text-left text-gray-200 hover:text-white" aria-expanded={openPinned === i}>
                        {p.stackTrace.find(f => !/^(java|jdk|sun)\./.test(f)) ?? p.stackTrace[0] ?? '?'}
                      </button>
                      {openPinned === i && <pre className="mt-1 text-gray-500 whitespace-pre-wrap">{p.stackTrace.join('\n')}</pre>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
      </section>

      <section>
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-3">JFR recording</h2>
        <div className="flex flex-wrap items-center gap-2">
          {recording === 'RUNNING'
            ? <button onClick={() => act('api/profiling/recording/stop')} className={`${button} border-rose-400 text-rose-400`}>stop</button>
            : (
              <>
                <select
                  value={seconds}
                  aria-label="recording length"
                  onChange={e => setSeconds(Number(e.target.value))}
                  className="bg-gray-900 border border-gray-700 rounded px-2 py-1.5 font-mono text-xs text-gray-200"
                >
                  {[30, 60, 120, 300, 600].map(s => <option key={s} value={s}>{s < 60 ? `${s} s` : `${s / 60} min`}</option>)}
                </select>
                <button onClick={() => act(`api/profiling/recording/start?seconds=${seconds}`)} className={`${button} border-green-400 text-green-400 hover:bg-green-400/10`}>
                  record
                </button>
              </>
            )}
          {recording !== 'NONE' && (
            <a href={apiUrl('api/profiling/recording/download')} onClick={() => setTimeout(load, 1000)} className={`${button} border-sky-400 text-sky-400 hover:bg-sky-400/10`}>
              download .jfr
            </a>
          )}
          <span className="font-mono text-xs text-gray-500">
            {recording === 'NONE' ? 'no recording' : `${recording.toLowerCase()}${status.recording.startedAt ? ` · started ${new Date(status.recording.startedAt).toLocaleTimeString()}` : ''}`}
          </span>
        </div>
        <p className="mt-2 font-mono text-gray-600" style={{ fontSize: '10px' }}>
          JDK &quot;profile&quot; settings · open the file in JDK Mission Control · downloading stops the recording and discards it from the server
        </p>
      </section>
    </div>
  )
}
