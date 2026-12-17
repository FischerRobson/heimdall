import { SnapshotEntry } from '../../types/metrics'
import { downloadCsv, downloadJson, timestampedName } from '../../utils/download'

const CSV_HEADERS = [
  'timestamp', 'heap_used_mb', 'heap_committed_mb', 'heap_max_mb', 'heap_percent',
  'non_heap_used_mb', 'metaspace_used_mb', 'direct_used_mb', 'allocation_mb_per_s', 'gc_longest_ms_last_min',
  'process_cpu_percent', 'system_cpu_percent',
  'threads', 'threads_blocked', 'threads_waiting', 'threads_timed_waiting', 'threads_peak',
  'gc_collections', 'gc_time_ms',
]

export type ExportFormat = 'csv' | 'json'

function csvRows(history: SnapshotEntry[]) {
  return history.map(({ timestamp, metrics: m }) => {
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
}

export function exportHistory(format: ExportFormat, history: SnapshotEntry[]) {
  const name = timestampedName('heimdall-metrics')
  if (format === 'csv') downloadCsv(`${name}.csv`, CSV_HEADERS, csvRows(history))
  else downloadJson(`${name}.json`, history)
}
