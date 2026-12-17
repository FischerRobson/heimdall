export interface MemoryInfo {
  initialMemory: number
  inUsage: number
  committed: number
  maxAllowed: number
  percentage: number
}

export interface GcResult {
  before: MemoryInfo
  after: MemoryInfo
  freedMb: number
  durationMs: number
}

export interface GarbageCollector {
  name: string
  collectionCount: number
  collectionTime: number
}

export interface GarbageCollectorInfo {
  garbageCollectorList: GarbageCollector[]
}

export interface ThreadInfo {
  threadCount: number
  threadBlocked: number
  threadWaiting: number
  threadTimedWaiting: number
  threadPeak: number
}

export interface CpuInfo {
  processCpuLoad: number
  systemCpuLoad: number
  availableProcessors: number
  totalMemorySize: number
}

export interface JvmInfo {
  uptime: string
  pid: number
  jvmName: string
  javaVersion: string
}

export interface MemoryPool {
  name: string
  type: 'HEAP' | 'NON_HEAP'
  usedMb: number
  committedMb: number
  maxMb: number | null
}

export interface BufferPool {
  name: string
  count: number
  usedMb: number
  capacityMb: number
}

export interface MemoryPoolsInfo {
  nonHeapUsedMb: number
  nonHeapCommittedMb: number
  metaspaceUsedMb: number
  metaspaceMaxMb: number | null
  directUsedMb: number
  directCapacityMb: number
  pools: MemoryPool[]
  buffers: BufferPool[]
}

export interface ProcessInfo {
  classesLoaded: number
  classesUnloaded: number
  classesLoadedTotal: number
  openFileDescriptors: number | null
  maxFileDescriptors: number | null
}

export interface ContainerLimits {
  source: string | null
  memoryLimitMb: number | null
  memoryUsedMb: number | null
  cpuLimit: number | null
}

export interface ThreadCpu {
  id: number
  name: string
  state: string
  cpuPercent: number
}

export interface GcActivity {
  collectionsLastMinute: number
  maxDurationMsLastMinute: number
  totalDurationMsLastMinute: number
  allocationRateMbPerSec: number | null
}

export interface GcEvent {
  timestamp: number
  collector: string
  action: string
  cause: string
  durationMs: number
  heapBeforeMb: number
  heapAfterMb: number
  freedMb: number
}

export interface Metrics {
  memoryInfo: MemoryInfo
  garbageCollectorInfo: GarbageCollectorInfo
  threadInfo: ThreadInfo
  cpuInfo: CpuInfo
  jvmInfo: JvmInfo
  memoryPools?: MemoryPoolsInfo
  processInfo?: ProcessInfo
  containerLimits?: ContainerLimits
  topThreads?: ThreadCpu[] | null
  gcActivity?: GcActivity | null
}

export interface SnapshotEntry {
  timestamp: string
  metrics: Metrics
}

export interface MinuteEntry {
  timestamp: string
  samples: number
  series: Record<string, { avg: number, max: number }>
}
