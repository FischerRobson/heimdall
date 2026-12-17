import { CpuInfo } from '../../components/CpuInfo'
import { GarbageCollectorInfo } from '../../components/GarbageCollectorInfo'
import { MemoryInfo } from '../../components/MemoryInfo'
import { MetricsChart } from '../../components/metrics/MetricsChart'
import { NativeMemoryInfo } from '../../components/NativeMemoryInfo'
import { ThreadInfo } from '../../components/ThreadInfo'
import { Metrics, SnapshotEntry } from '../../types/metrics'

interface Props {
  metrics: Metrics
  history: SnapshotEntry[]
}

export function DashboardPage({ metrics, history }: Props) {
  return (
    <div className="grid grid-cols-2 gap-4">
      <MetricsChart history={history} />
      <MemoryInfo data={metrics.memoryInfo} />
      <CpuInfo data={metrics.cpuInfo} />
      <ThreadInfo data={metrics.threadInfo} />
      <GarbageCollectorInfo data={metrics.garbageCollectorInfo} />
      <NativeMemoryInfo data={metrics} />
    </div>
  )
}
