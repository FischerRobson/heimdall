import { CpuInfo } from "../../components/CpuInfo";
import { GarbageCollectorInfo } from "../../components/GarbageCollectorInfo";
import { MemoryInfo } from "../../components/MemoryInfo";
import { NativeMemoryInfo } from "../../components/NativeMemoryInfo";
import { MetricsChart, SnapshotEntry } from "../../components/MetricsChart";
import { ThreadInfo } from "../../components/ThreadInfo";
import { Metrics } from "../../types/metrics";

interface Props {
  metrics: Metrics
  history: SnapshotEntry[]
}

// live data comes from useLiveMetrics in App — the same stream feeds the header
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
