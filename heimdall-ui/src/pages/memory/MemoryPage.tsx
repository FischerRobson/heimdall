import { useCallback, useEffect, useState } from 'react'
import { GcEvent, MemoryPool, Metrics } from '../../types/metrics'
import { apiUrl } from '../../utils/api'
import { EmptyState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 3000

function Card({ title, children, className = '' }: { title: string, children: React.ReactNode, className?: string }) {
  return (
    <div className={`bg-gray-900 border border-gray-700 rounded-xl p-5 ${className}`}>
      <h2 className="text-gray-400 font-mono text-xs tracking-widest uppercase mb-4">{title}</h2>
      {children}
    </div>
  )
}

function UsageBar({ used, committed, max }: { used: number, committed: number, max: number | null }) {
  const scale = Math.max(max ?? 0, committed, used, 1)
  return (
    <div className="relative h-2 rounded bg-gray-800" title={`${used} MB used · ${committed} MB committed${max != null ? ` · max ${max} MB` : ''}`}>
      <div className="absolute h-2 rounded bg-gray-600/60" style={{ width: `${(committed / scale) * 100}%` }} />
      <div className="absolute h-2 rounded bg-green-400" style={{ width: `${(used / scale) * 100}%` }} />
    </div>
  )
}

function PoolRows({ pools }: { pools: MemoryPool[] }) {
  return (
    <>
      {pools.map(p => (
        <tr key={p.name} className="border-t border-gray-800/70">
          <td className="py-1.5 pr-3 text-gray-200 whitespace-nowrap">{p.name}</td>
          <td className="py-1.5 pr-3 text-right text-gray-300">{p.usedMb}</td>
          <td className="py-1.5 pr-3 text-right text-gray-500">{p.committedMb}</td>
          <td className="py-1.5 pr-3 text-right text-gray-500">{p.maxMb ?? '∞'}</td>
          <td className="py-1.5 w-1/3"><UsageBar used={p.usedMb} committed={p.committedMb} max={p.maxMb} /></td>
        </tr>
      ))}
    </>
  )
}

function GcTimeline({ events }: { events: GcEvent[] }) {
  if (events.length === 0) return <EmptyState text="no collection seen yet" hint="collections show up here as the JVM announces them" />
  // oldest left, newest right; bar height by duration
  const shown = [...events].reverse().slice(-80)
  const longest = Math.max(1, ...shown.map(e => e.durationMs))
  const latest = events.slice(0, 12)
  return (
    <div>
      <div className="flex items-end gap-0.5 h-24 border-b border-gray-800">
        {shown.map((e, i) => (
          <div
            key={`${e.timestamp}-${i}`}
            className={`flex-1 min-w-[3px] rounded-t ${e.action.includes('major') ? 'bg-rose-400' : 'bg-orange-400'}`}
            style={{ height: `${Math.max(3, (e.durationMs / longest) * 100)}%` }}
            title={`${new Date(e.timestamp).toLocaleTimeString()} · ${e.collector} · ${e.durationMs} ms · ${e.cause} · freed ${e.freedMb} MB`}
          />
        ))}
      </div>
      <p className="mt-1 mb-4 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        last {shown.length} collections · longest {longest} ms · red = major
      </p>
      <table className="w-full font-mono text-xs">
        <thead>
          <tr className="text-gray-600 text-left">
            <th className="font-normal pb-1">time</th>
            <th className="font-normal pb-1">collector</th>
            <th className="font-normal pb-1">cause</th>
            <th className="font-normal pb-1 text-right">ms</th>
            <th className="font-normal pb-1 text-right">heap before → after</th>
          </tr>
        </thead>
        <tbody>
          {latest.map((e, i) => (
            <tr key={`${e.timestamp}-${i}`} className="border-t border-gray-800/70">
              <td className="py-1 pr-3 text-gray-500">{new Date(e.timestamp).toLocaleTimeString()}</td>
              <td className="py-1 pr-3 text-gray-200">{e.collector}</td>
              <td className="py-1 pr-3 text-gray-400">{e.cause}</td>
              <td className="py-1 pr-3 text-right text-orange-300">{e.durationMs}</td>
              <td className="py-1 text-right text-gray-400">{e.heapBeforeMb} → {e.heapAfterMb} MB</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

export function MemoryPage({ metrics }: { metrics: Metrics | null }) {
  const [events, setEvents] = useState<GcEvent[] | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/metrics/gc/events'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then(setEvents)
      .catch(() => setEvents(prev => prev ?? []))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  if (!metrics) return <LoadingState text="waiting for the first metrics…" />
  const pools = metrics.memoryPools
  if (!pools) return <EmptyState text="this backend doesn't report memory pools" />

  const heap = pools.pools.filter(p => p.type === 'HEAP')
  const nonHeap = pools.pools.filter(p => p.type === 'NON_HEAP')
  const container = metrics.containerLimits

  return (
    <div className="grid grid-cols-2 gap-4">
      <Card title="Memory pools (MB)" className="col-span-2">
        <table className="w-full font-mono text-xs">
          <thead>
            <tr className="text-gray-600 text-left">
              <th className="font-normal pb-1">pool</th>
              <th className="font-normal pb-1 text-right pr-3">used</th>
              <th className="font-normal pb-1 text-right pr-3">committed</th>
              <th className="font-normal pb-1 text-right pr-3">max</th>
              <th className="font-normal pb-1" />
            </tr>
          </thead>
          <tbody>
            <tr><td colSpan={5} className="pt-2 pb-1 text-green-400 tracking-widest uppercase" style={{ fontSize: '10px' }}>heap</td></tr>
            <PoolRows pools={heap} />
            <tr><td colSpan={5} className="pt-3 pb-1 text-teal-400 tracking-widest uppercase" style={{ fontSize: '10px' }}>non-heap</td></tr>
            <PoolRows pools={nonHeap} />
          </tbody>
        </table>
      </Card>

      <Card title="Buffers (NIO)">
        <table className="w-full font-mono text-xs">
          <thead>
            <tr className="text-gray-600 text-left">
              <th className="font-normal pb-1">pool</th>
              <th className="font-normal pb-1 text-right">count</th>
              <th className="font-normal pb-1 text-right">used MB</th>
              <th className="font-normal pb-1 text-right">capacity MB</th>
            </tr>
          </thead>
          <tbody>
            {pools.buffers.map(b => (
              <tr key={b.name} className="border-t border-gray-800/70">
                <td className="py-1.5 text-gray-200">{b.name}</td>
                <td className="py-1.5 text-right text-gray-400">{b.count}</td>
                <td className="py-1.5 text-right text-gray-300">{b.usedMb}</td>
                <td className="py-1.5 text-right text-gray-500">{b.capacityMb}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
          direct buffers live outside the heap — Netty and Vert.x use them for I/O
        </p>
      </Card>

      <Card title="Container limits">
        {container?.source
          ? (
            <div className="grid grid-cols-2 gap-3 font-mono text-xs">
              <div className="bg-gray-800 rounded-lg p-3">
                <p className="text-gray-400 mb-1">memory limit</p>
                <p className="text-white text-lg">{container.memoryLimitMb != null ? `${container.memoryLimitMb} MB` : 'none'}</p>
                {container.memoryUsedMb != null && <p className="text-gray-600 mt-0.5">{container.memoryUsedMb} MB used (incl. page cache)</p>}
              </div>
              <div className="bg-gray-800 rounded-lg p-3">
                <p className="text-gray-400 mb-1">cpu limit</p>
                <p className="text-white text-lg">{container.cpuLimit != null ? `${container.cpuLimit} cores` : 'none'}</p>
                <p className="text-gray-600 mt-0.5">JVM sees {metrics.cpuInfo.availableProcessors} processors</p>
              </div>
              <p className="col-span-2 text-gray-600" style={{ fontSize: '10px' }}>from {container.source}</p>
            </div>
          )
          : <EmptyState text="no cgroup limits" hint="not in a container, or the container has no memory/cpu limit" />}
      </Card>

      <Card title="Garbage collections" className="col-span-2">
        {events === null ? <LoadingState /> : <GcTimeline events={events} />}
      </Card>
    </div>
  )
}
