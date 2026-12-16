export interface HistogramEntry {
  className: string
  module: string | null
  instances: number
  bytes: number
}

export interface ClassHistogram {
  live: boolean
  tookMs: number
  classes: number
  totalInstances: number
  totalBytes: number
  top: HistogramEntry[]
}

export interface VmInfo {
  vmName: string
  vmVersion: string
  flags: { name: string, value: string }[]
  garbageCollectors: string[]
  availableProcessors: number
  maxHeapBytes: number
  inputArguments: string[] | null
}

export interface NativeMemory {
  enabled: boolean
  reservedBytes: number
  committedBytes: number
  categories: { name: string, reservedBytes: number, committedBytes: number }[]
}

export interface VirtualThreadsDump {
  time: string | null
  totalThreads: number
  virtualThreads: number
  containers: { name: string, threads: number, virtualThreads: number }[]
  stacks: { count: number, virtual: boolean, sampleNames: string[], stack: string[] }[]
}
