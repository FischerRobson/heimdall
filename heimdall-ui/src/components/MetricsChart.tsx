import { useEffect, useState } from 'react'
import { ComposedChart, Area, Line, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts'
import { Metrics } from '../types/metrics'
import { downloadCsv, downloadJson, timestampedName } from '../utils/download'
import { apiUrl } from '../utils/api'

type Range = '3m' | '1h'

// GET /heimdall/api/metrics/history?range=1h — one entry per minute, avg and max per
// series; series keys are the tab keys below (gc = GC time within the minute, ms)
interface MinuteEntry {
  timestamp: string
  samples: number
  series: Record<string, { avg: number, max: number }>
}

const LONG_REFRESH_MS = 15_000

function useMinuteHistory(enabled: boolean): MinuteEntry[] | null {
  const [minutes, setMinutes] = useState<MinuteEntry[] | null>(null)
  useEffect(() => {
    if (!enabled) return
    let stopped = false
    const load = () => {
      fetch(apiUrl('api/metrics/history?range=1h'))
        .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
        .then(data => { if (!stopped) setMinutes(data) })
        .catch(() => { if (!stopped) setMinutes(prev => prev ?? []) })
    }
    load()
    const interval = setInterval(load, LONG_REFRESH_MS)
    return () => {
      stopped = true
      clearInterval(interval)
    }
  }, [enabled])
  return minutes
}

export interface SnapshotEntry {
  timestamp: string
  metrics: Metrics
}

const CSV_HEADERS = [
  'timestamp', 'heap_used_mb', 'heap_committed_mb', 'heap_max_mb', 'heap_percent',
  'non_heap_used_mb', 'metaspace_used_mb', 'direct_used_mb', 'allocation_mb_per_s', 'gc_longest_ms_last_min',
  'process_cpu_percent', 'system_cpu_percent',
  'threads', 'threads_blocked', 'threads_waiting', 'threads_timed_waiting', 'threads_peak',
  'gc_collections', 'gc_time_ms',
]

function exportCsv(history: SnapshotEntry[]) {
  const rows = history.map(({ timestamp, metrics: m }) => {
    const gcs = m.garbageCollectorInfo?.garbageCollectorList ?? []
    return [
      timestamp,
      m.memoryInfo.inUsage, m.memoryInfo.committed, m.memoryInfo.maxAllowed, m.memoryInfo.percentage,
      m.memoryPools?.nonHeapUsedMb, m.memoryPools?.metaspaceUsedMb, m.memoryPools?.directUsedMb,
      m.gcActivity?.allocationRateMbPerSec, m.gcActivity?.maxDurationMsLastMinute,
      m.cpuInfo.processCpuLoad, m.cpuInfo.systemCpuLoad,
      m.threadInfo.threadCount, m.threadInfo.threadBlocked, m.threadInfo.threadWaiting,
      m.threadInfo.threadTimedWaiting, m.threadInfo.threadPeak,
      gcs.reduce((acc, gc) => acc + gc.collectionCount, 0),
      gcs.reduce((acc, gc) => acc + gc.collectionTime, 0),
    ]
  })
  downloadCsv(`${timestampedName('heimdall-metrics')}.csv`, CSV_HEADERS, rows)
}

interface Props {
  history: SnapshotEntry[]
}


type MetricKey = 'memory' | 'nonheap' | 'cpu' | 'threads' | 'gc' | 'alloc' | 'pause'

interface TabConfig {
  label: string
  color: string
  activeClass: string
  getValue: (m: Metrics) => number
  getUnit: () => string
  getSub: (m: Metrics) => string
  getDataKey: () => string
  getSubStats: (m: Metrics) => { label: string; value: string }[]
}

const tabs: Record<MetricKey, TabConfig> = {
  memory: {
    label: 'Heap Memory',
    color: '#00e5a0',
    activeClass: 'border-[#00e5a0] text-[#00e5a0] bg-[#00e5a0]/5',
    getValue: (m) => m.memoryInfo.inUsage,
    getUnit: () => 'MB',
    getSub: (m) => `${m.memoryInfo.percentage}% of max`,
    getDataKey: () => 'memory',
    getSubStats: (m) => [
      { label: 'IN USAGE', value: `${m.memoryInfo.inUsage} MB` },
      { label: 'COMMITTED', value: `${m.memoryInfo.committed} MB` },
      { label: 'MAX', value: `${m.memoryInfo.maxAllowed} MB` },
      { label: 'INITIAL', value: `${m.memoryInfo.initialMemory} MB` },
    ]
  },
  nonheap: {
    label: 'Off-heap',
    color: '#2dd4bf',
    activeClass: 'border-[#2dd4bf] text-[#2dd4bf] bg-[#2dd4bf]/5',
    getValue: (m) => round1((m.memoryPools?.nonHeapUsedMb ?? 0) + (m.memoryPools?.directUsedMb ?? 0)),
    getUnit: () => 'MB',
    getSub: () => 'non-heap + direct buffers',
    getDataKey: () => 'nonheap',
    getSubStats: (m) => [
      { label: 'NON-HEAP', value: `${m.memoryPools?.nonHeapUsedMb ?? '–'} MB` },
      { label: 'METASPACE', value: `${m.memoryPools?.metaspaceUsedMb ?? '–'} MB` },
      { label: 'DIRECT', value: `${m.memoryPools?.directUsedMb ?? '–'} MB` },
      { label: 'CLASSES', value: `${m.processInfo?.classesLoaded ?? '–'}` },
    ]
  },
  cpu: {
    label: 'CPU',
    color: '#3b82f6',
    activeClass: 'border-[#3b82f6] text-[#3b82f6] bg-[#3b82f6]/5',
    getValue: (m) => m.cpuInfo.systemCpuLoad,
    getUnit: () => '%',
    getSub: (m) => `${m.cpuInfo.availableProcessors} cores`,
    getDataKey: () => 'cpu',
    getSubStats: (m) => [
      { label: 'PROCESS', value: `${m.cpuInfo.processCpuLoad}%` },
      { label: 'SYSTEM', value: `${m.cpuInfo.systemCpuLoad}%` },
      { label: 'CORES', value: `${m.cpuInfo.availableProcessors}` },
      { label: 'TOTAL RAM', value: `${m.cpuInfo.totalMemorySize} MB` },
    ]
  },
  threads: {
    label: 'Threads',
    color: '#a78bfa',
    activeClass: 'border-[#a78bfa] text-[#a78bfa] bg-[#a78bfa]/5',
    getValue: (m) => m.threadInfo.threadCount,
    getUnit: () => 'threads',
    getSub: (m) => `peak ${m.threadInfo.threadPeak}`,
    getDataKey: () => 'threads',
    getSubStats: (m) => [
      { label: 'ACTIVE', value: `${m.threadInfo.threadCount}` },
      { label: 'BLOCKED', value: `${m.threadInfo.threadBlocked}` },
      { label: 'WAITING', value: `${m.threadInfo.threadWaiting}` },
      { label: 'TIMED WAIT', value: `${m.threadInfo.threadTimedWaiting}` },
    ]
  },
  gc: {
    label: 'GC',
    color: '#f59e0b',
    activeClass: 'border-[#f59e0b] text-[#f59e0b] bg-[#f59e0b]/5',
    getValue: (m) => m.garbageCollectorInfo.garbageCollectorList.reduce((acc, gc) => acc + gc.collectionCount, 0),
    getUnit: () => 'collections',
    getSub: (m) => `${m.garbageCollectorInfo.garbageCollectorList.reduce((acc, gc) => acc + gc.collectionTime, 0)}ms total`,
    getDataKey: () => 'gc',
    getSubStats: (m) => m.garbageCollectorInfo.garbageCollectorList.map(gc => ({
      label: gc.name.replace('G1 ', '').toUpperCase(),
      value: `${gc.collectionCount} · ${gc.collectionTime}ms`
    }))
  },
  alloc: {
    label: 'Allocation',
    color: '#f472b6',
    activeClass: 'border-[#f472b6] text-[#f472b6] bg-[#f472b6]/5',
    getValue: (m) => m.gcActivity?.allocationRateMbPerSec ?? 0,
    getUnit: () => 'MB/s',
    getSub: () => 'allocated since the previous snapshot',
    getDataKey: () => 'alloc',
    getSubStats: (m) => [
      { label: 'RATE', value: `${m.gcActivity?.allocationRateMbPerSec ?? '–'} MB/s` },
      { label: 'GCS / MIN', value: `${m.gcActivity?.collectionsLastMinute ?? '–'}` },
      { label: 'HEAP USED', value: `${m.memoryInfo.inUsage} MB` },
      { label: 'HEAP %', value: `${m.memoryInfo.percentage}%` },
    ]
  },
  pause: {
    label: 'GC time',
    color: '#fb923c',
    activeClass: 'border-[#fb923c] text-[#fb923c] bg-[#fb923c]/5',
    getValue: (m) => m.gcActivity?.maxDurationMsLastMinute ?? 0,
    getUnit: () => 'ms',
    getSub: () => 'longest collection, last minute',
    getDataKey: () => 'pause',
    getSubStats: (m) => [
      { label: 'LONGEST', value: `${m.gcActivity?.maxDurationMsLastMinute ?? '–'} ms` },
      { label: 'TOTAL', value: `${m.gcActivity?.totalDurationMsLastMinute ?? '–'} ms` },
      { label: 'COLLECTIONS', value: `${m.gcActivity?.collectionsLastMinute ?? '–'}` },
      { label: 'ALLOCATION', value: `${m.gcActivity?.allocationRateMbPerSec ?? '–'} MB/s` },
    ]
  }
}

function round1(value: number) {
  return Math.round(value * 10) / 10
}

export function MetricsChart({ history }: Props) {
  const [selected, setSelected] = useState<MetricKey>('memory')
  const [range, setRange] = useState<Range>('3m')
  const minutes = useMinuteHistory(range === '1h')

  const tab = tabs[selected]

  // 3m: every live snapshot; 1h: per-minute average, with the minute's max as a dashed line
  const chartData = range === '3m'
    ? history.map((snapshot) => ({
      time: new Date(snapshot.timestamp).toLocaleTimeString(),
      value: tab.getValue(snapshot.metrics),
      max: undefined as number | undefined,
    }))
    : (minutes ?? []).map(minute => ({
      time: new Date(minute.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      value: minute.series[selected]?.avg,
      max: minute.series[selected]?.max,
    }))

  const firstLabel = range === '3m'
    ? (history.length > 0 ? new Date(history[0].timestamp).toLocaleTimeString() : '')
    : (minutes && minutes.length > 0 ? new Date(minutes[0].timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '')

  const latest = history[history.length - 1]?.metrics

  return (
    <div className="bg-gray-900 border border-gray-700 rounded-xl p-5 col-span-2">

      <div className="flex gap-2 flex-wrap mb-5">
        {(Object.keys(tabs) as MetricKey[]).map((key) => (
          <button
            key={key}
            onClick={() => setSelected(key)}
            className={`border rounded-md px-3 py-1.5 font-mono text-xs tracking-widest uppercase transition-all
              ${selected === key ? tabs[key].activeClass : 'border-gray-700 text-gray-500 hover:border-gray-500 hover:text-gray-300 hover:bg-white/5'}`}
          >
            {tabs[key].label}
          </button>
        ))}
        <div className="ml-auto flex gap-2">
          <div className="flex rounded-md border border-gray-700 overflow-hidden" role="group" aria-label="time range">
            {(['3m', '1h'] as const).map(r => (
              <button
                key={r}
                onClick={() => setRange(r)}
                aria-pressed={range === r}
                title={r === '3m' ? 'every snapshot of the last minutes' : 'one point per minute (average, dashed = max)'}
                className={`px-2.5 py-1.5 font-mono text-xs tracking-widest uppercase transition-all ${
                  range === r ? 'bg-white/10 text-gray-200' : 'text-gray-500 hover:text-gray-300 hover:bg-white/5'
                }`}
              >
                {r}
              </button>
            ))}
          </div>
          {(['csv', 'json'] as const).map(format => (
            <button
              key={format}
              disabled={history.length === 0}
              onClick={() => format === 'csv'
                ? exportCsv(history)
                : downloadJson(`${timestampedName('heimdall-metrics')}.json`, history)}
              title={`export the last ${history.length} snapshots as ${format.toUpperCase()}`}
              className="border border-gray-700 rounded-md px-2.5 py-1.5 font-mono text-xs tracking-widest uppercase text-gray-500 hover:border-gray-500 hover:text-gray-300 hover:bg-white/5 transition-all disabled:opacity-40 disabled:cursor-not-allowed"
            >
              {format}
            </button>
          ))}
        </div>
      </div>

      {latest && (
        <div className="flex items-baseline gap-3 mb-4">
          <span className="text-white font-mono text-4xl">{tab.getValue(latest)}</span>
          <span className="text-gray-500 font-mono text-sm">{tab.getUnit()}</span>
          <span className="font-mono text-xs ml-auto" style={{ color: tab.color }}>
            {tab.getSub(latest)}
          </span>
        </div>
      )}

      <ResponsiveContainer width="100%" height={120}>
        <ComposedChart data={chartData} margin={{ top: 5, right: 0, left: 0, bottom: 0 }}>
          <defs>
            <linearGradient id={`grad-${selected}`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={tab.color} stopOpacity={0.2} />
              <stop offset="100%" stopColor={tab.color} stopOpacity={0} />
            </linearGradient>
          </defs>
          <XAxis dataKey="time" hide />
          <YAxis hide domain={['auto', 'auto']} />
          <Tooltip
            contentStyle={{
              background: '#13161e',
              border: '1px solid #1e2433',
              borderRadius: '8px',
              fontFamily: 'monospace',
              fontSize: '11px',
              color: '#e2e8f0'
            }}
            itemStyle={{ color: tab.color }}
          />
          <Area
            type="monotone"
            dataKey="value"
            stroke={tab.color}
            strokeWidth={1.5}
            fill={`url(#grad-${selected})`}
            dot={false}
            activeDot={{ r: 4, fill: tab.color }}
            isAnimationActive={false}
            name={range === '1h' ? 'avg' : tab.label}
          />
          {range === '1h' && (
            <Line
              type="monotone"
              dataKey="max"
              stroke={tab.color}
              strokeWidth={1}
              strokeDasharray="4 3"
              dot={false}
              isAnimationActive={false}
              name="max"
            />
          )}
        </ComposedChart>
      </ResponsiveContainer>

      <div className="flex justify-between mt-1 mb-4">
        <span className="text-gray-600 font-mono text-xs">{firstLabel}</span>
        {range === '1h' && selected === 'gc' && (
          <span className="text-gray-600 font-mono text-xs">GC time per minute, ms</span>
        )}
        {range === '1h' && minutes && minutes.length < 2 && (
          <span className="text-gray-600 font-mono text-xs">one point per minute — more appear as the minutes go by</span>
        )}
        <span className="text-gray-600 font-mono text-xs">now</span>
      </div>

      {latest && (
        <div className="grid grid-cols-4 gap-2">
          {tab.getSubStats(latest).map((s) => (
            <div key={s.label} className="bg-gray-800 rounded-lg p-3">
              <div className="text-gray-500 font-mono text-xs mb-1">{s.label}</div>
              <div className="text-white font-mono text-sm">{s.value}</div>
            </div>
          ))}
        </div>
      )}

    </div>
  )
}