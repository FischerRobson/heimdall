import { Metrics } from '../../types/metrics'

export type MetricKey = 'memory' | 'nonheap' | 'cpu' | 'threads' | 'gc' | 'alloc' | 'pause'

export interface SubStat {
  label: string
  value: string
}

export interface MetricTab {
  label: string
  color: string
  activeClass: string
  unit: string
  value: (m: Metrics) => number
  sub: (m: Metrics) => string
  stats: (m: Metrics) => SubStat[]
}

function round1(value: number) {
  return Math.round(value * 10) / 10
}

function collectorTotals(m: Metrics) {
  const collectors = m.garbageCollectorInfo.garbageCollectorList
  return {
    count: collectors.reduce((acc, gc) => acc + gc.collectionCount, 0),
    time: collectors.reduce((acc, gc) => acc + gc.collectionTime, 0),
  }
}

export const METRIC_TABS: Record<MetricKey, MetricTab> = {
  memory: {
    label: 'Heap Memory',
    color: '#00e5a0',
    activeClass: 'border-[#00e5a0] text-[#00e5a0] bg-[#00e5a0]/5',
    unit: 'MB',
    value: m => m.memoryInfo.inUsage,
    sub: m => `${m.memoryInfo.percentage}% of max`,
    stats: m => [
      { label: 'IN USAGE', value: `${m.memoryInfo.inUsage} MB` },
      { label: 'COMMITTED', value: `${m.memoryInfo.committed} MB` },
      { label: 'MAX', value: `${m.memoryInfo.maxAllowed} MB` },
      { label: 'INITIAL', value: `${m.memoryInfo.initialMemory} MB` },
    ],
  },
  nonheap: {
    label: 'Off-heap',
    color: '#2dd4bf',
    activeClass: 'border-[#2dd4bf] text-[#2dd4bf] bg-[#2dd4bf]/5',
    unit: 'MB',
    value: m => round1((m.memoryPools?.nonHeapUsedMb ?? 0) + (m.memoryPools?.directUsedMb ?? 0)),
    sub: () => 'non-heap + direct buffers',
    stats: m => [
      { label: 'NON-HEAP', value: `${m.memoryPools?.nonHeapUsedMb ?? '–'} MB` },
      { label: 'METASPACE', value: `${m.memoryPools?.metaspaceUsedMb ?? '–'} MB` },
      { label: 'DIRECT', value: `${m.memoryPools?.directUsedMb ?? '–'} MB` },
      { label: 'CLASSES', value: `${m.processInfo?.classesLoaded ?? '–'}` },
    ],
  },
  cpu: {
    label: 'CPU',
    color: '#3b82f6',
    activeClass: 'border-[#3b82f6] text-[#3b82f6] bg-[#3b82f6]/5',
    unit: '%',
    value: m => m.cpuInfo.systemCpuLoad,
    sub: m => `${m.cpuInfo.availableProcessors} cores`,
    stats: m => [
      { label: 'PROCESS', value: `${m.cpuInfo.processCpuLoad}%` },
      { label: 'SYSTEM', value: `${m.cpuInfo.systemCpuLoad}%` },
      { label: 'CORES', value: `${m.cpuInfo.availableProcessors}` },
      { label: 'TOTAL RAM', value: `${m.cpuInfo.totalMemorySize} MB` },
    ],
  },
  threads: {
    label: 'Threads',
    color: '#a78bfa',
    activeClass: 'border-[#a78bfa] text-[#a78bfa] bg-[#a78bfa]/5',
    unit: 'threads',
    value: m => m.threadInfo.threadCount,
    sub: m => `peak ${m.threadInfo.threadPeak}`,
    stats: m => [
      { label: 'ACTIVE', value: `${m.threadInfo.threadCount}` },
      { label: 'BLOCKED', value: `${m.threadInfo.threadBlocked}` },
      { label: 'WAITING', value: `${m.threadInfo.threadWaiting}` },
      { label: 'TIMED WAIT', value: `${m.threadInfo.threadTimedWaiting}` },
    ],
  },
  gc: {
    label: 'GC',
    color: '#f59e0b',
    activeClass: 'border-[#f59e0b] text-[#f59e0b] bg-[#f59e0b]/5',
    unit: 'collections',
    value: m => collectorTotals(m).count,
    sub: m => `${collectorTotals(m).time}ms total`,
    stats: m => m.garbageCollectorInfo.garbageCollectorList.map(gc => ({
      label: gc.name.replace('G1 ', '').toUpperCase(),
      value: `${gc.collectionCount} · ${gc.collectionTime}ms`,
    })),
  },
  alloc: {
    label: 'Allocation',
    color: '#f472b6',
    activeClass: 'border-[#f472b6] text-[#f472b6] bg-[#f472b6]/5',
    unit: 'MB/s',
    value: m => m.gcActivity?.allocationRateMbPerSec ?? 0,
    sub: () => 'allocated since the previous snapshot',
    stats: m => [
      { label: 'RATE', value: `${m.gcActivity?.allocationRateMbPerSec ?? '–'} MB/s` },
      { label: 'GCS / MIN', value: `${m.gcActivity?.collectionsLastMinute ?? '–'}` },
      { label: 'HEAP USED', value: `${m.memoryInfo.inUsage} MB` },
      { label: 'HEAP %', value: `${m.memoryInfo.percentage}%` },
    ],
  },
  pause: {
    label: 'GC time',
    color: '#fb923c',
    activeClass: 'border-[#fb923c] text-[#fb923c] bg-[#fb923c]/5',
    unit: 'ms',
    value: m => m.gcActivity?.maxDurationMsLastMinute ?? 0,
    sub: () => 'longest collection, last minute',
    stats: m => [
      { label: 'LONGEST', value: `${m.gcActivity?.maxDurationMsLastMinute ?? '–'} ms` },
      { label: 'TOTAL', value: `${m.gcActivity?.totalDurationMsLastMinute ?? '–'} ms` },
      { label: 'COLLECTIONS', value: `${m.gcActivity?.collectionsLastMinute ?? '–'}` },
      { label: 'ALLOCATION', value: `${m.gcActivity?.allocationRateMbPerSec ?? '–'} MB/s` },
    ],
  },
}

export const METRIC_KEYS = Object.keys(METRIC_TABS) as MetricKey[]
