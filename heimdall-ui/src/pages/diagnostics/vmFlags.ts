import { formatBytes } from '../../utils/format'

const KEY_FLAGS = /^(MaxHeapSize|InitialHeapSize|MaxRAMPercentage|InitialRAMPercentage|MaxRAM|Use\w+GC|MaxGCPauseMillis|ParallelGCThreads|ConcGCThreads|MaxMetaspaceSize|ReservedCodeCacheSize|MaxDirectMemorySize|ActiveProcessorCount|UseContainerSupport|ThreadStackSize|CICompilerCount)$/

export function isKeyFlag(name: string): boolean {
  return KEY_FLAGS.test(name)
}

export function flagValue(name: string, value: string): string {
  if (/Size$|^MaxRAM$/.test(name) && /^\d+$/.test(value) && Number(value) >= 1024) {
    return `${formatBytes(Number(value))} (${value})`
  }
  return value
}
